package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.PurchasingMapper;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.PurchaseStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderItemRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository poRepo;
    private final PurchaseOrderItemRepository poItemRepo;
    private final InventoryService inventoryService;
    private final MotorcycleService motorcycleService;
    private final SupplierRepository supplierRepo;
    private final PurchasingMapper mapper;
    private final UserManagementService userService;
    private final VariantRepository variantRepository;
    private final MotorcycleRepository motorcycleRepository;

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse create(
            PurchasingDtos.CreatePurchaseOrderRequest req,
            UserPrincipal actor
    ) {
        PurchaseOrder po = new PurchaseOrder();

        po.setPoNo(generatePoNo());

        po.setSupplier(
                supplierRepo.findById(req.supplierId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Supplier",
                                        req.supplierId()
                                )
                        )
        );

        po.setCreatedBy(actor.getId());
        po.setPoDate(Instant.now());
        po.setInvoiceNo(req.invoiceNo());
        log.info("Invoice received: {}", req.invoiceNo());
        log.info("Invoice assigned: {}", po.getInvoiceNo());
        po.setExpectedDelivery(req.expectedDelivery());
        po.setNotes(req.notes());
        po.setStatus(PurchaseStatus.DRAFT);

        po = poRepo.save(po);

        BigDecimal subtotal = BigDecimal.ZERO;

        for (PurchasingDtos.CreatePurchaseOrderItemRequest itemReq : req.items()) {

            PurchaseOrderItem item = new PurchaseOrderItem();

            item.setPurchaseOrder(po);

            boolean hasVariant = itemReq.motorcycleVariantId() != null;
            boolean hasInventory = itemReq.inventoryItemId() != null;

            if (hasVariant == hasInventory) {   // both set or neither set
                throw new BusinessException("INVALID_PURCHASE_ITEM",
                        "Provide exactly one of motorcycleVariantId or inventoryItemId");
            }

            if (hasVariant) {
                Variant variant = variantRepository
                        .findByIdAndDeletedAtIsNull(itemReq.motorcycleVariantId())
                        .orElseThrow(() -> new BusinessException("MOTORCYCLE_VARIANT_NOT_FOUND",
                                "Motorcycle variant not found with id " + itemReq.motorcycleVariantId()));

                item.setVariant(variant);
                item.setDescription(variant.getModel().getName() + " " + variant.getName());
            } else {
                InventoryItem inventoryItem = inventoryService.findById(itemReq.inventoryItemId());
                item.setInventoryItem(inventoryItem);
                item.setDescription(inventoryItem.getName());
            }

            item.setQty(itemReq.qty());
            item.setQtyReceived(0);
            item.setUnitCost(itemReq.unitCost());

            item.setLineTotal(
                    itemReq.unitCost().multiply(
                            BigDecimal.valueOf(itemReq.qty())
                    )
            );

            item.setSupplierPartNo(itemReq.supplierPartNo());

            poItemRepo.save(item);

            subtotal = subtotal.add(item.getLineTotal());
        }

        BigDecimal taxAmount = subtotal.multiply(new BigDecimal("0.13"));

        po.setSubtotal(subtotal);
        po.setTaxAmount(taxAmount);
        po.setShippingCost(BigDecimal.ZERO);
        po.setGrandTotal(subtotal.add(taxAmount));

        po = poRepo.save(po);

        log.info(
                "PO created: {} by {}",
                po.getPoNo(),
                actor.getUsername()
        );

        return toResponse(po);
    }

    @Override
    public PurchasingDtos.PurchaseOrderResponse getById(UUID id) {
        return toResponse(findPo(id));
    }

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse approve(UUID id, PurchasingDtos.ApprovePurchaseOrderRequest req, UserPrincipal actor) {
        PurchaseOrder po = findPo(id);
        if (po.getStatus() != PurchaseStatus.DRAFT && po.getStatus() != PurchaseStatus.SUBMITTED) {
            throw new BusinessException("INVALID_STATUS", "Only DRAFT/SUBMITTED POs can be approved");
        }
        po.setApprovedBy(actor.getId());
        po.setStatus(PurchaseStatus.APPROVED);
        if (req.notes() != null) po.setNotes(req.notes());
        return toResponse(poRepo.save(po));
    }

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse order(UUID id, UserPrincipal actor) {
        PurchaseOrder po = findPo(id);
        if (po.getStatus() != PurchaseStatus.APPROVED) {
            throw new BusinessException("INVALID_STATUS", "Only approved purchase orders can be ordered");
        }
        po.setStatus(PurchaseStatus.ORDERED);
        po.setOrderedAt(Instant.now());
        return toResponse(poRepo.save(po));
    }

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse receiveGoods(UUID id, PurchasingDtos.ReceiveGoodsRequest req, UserPrincipal actor) {
        PurchaseOrder po = findPo(id);
        assertReceivable(po);

        PurchaseOrderItem item = findItemOfPo(req.poItemId(), po);

        int newReceived = item.getQtyReceived() + req.qtyReceived();
        if (newReceived > item.getQty()) {
            throw new BusinessException("OVER_RECEIVED", "Received qty exceeds ordered qty");
        }
        item.setQtyReceived(newReceived);
        poItemRepo.save(item);

        if (item.getInventoryItem()!=null) {
            UUID inventoryItemId = item.getInventoryItem().getId();
            inventoryService.recordMovement(new InventoryDtos.StockMovementRequest(
                    inventoryItemId, StockMovementType.RECEIVE, req.qtyReceived(),
                    "Purchase receipt", null, po.getId(), "PURCHASE_ORDER", po.getPoNo()), actor);
            inventoryService.updateCostPrice(inventoryItemId,
                    new InventoryDtos.UpdateCostPriceRequest(item.getUnitCost(),
                            "Updated from purchase order " + po.getPoNo()), actor);
        }

        recalcReceiveStatus(po);
        log.info("Goods received: {} {} for PO {} by {}", req.qtyReceived(), item.getDescription(), po.getPoNo(), actor.getUsername());
        return toResponse(poRepo.save(po));
    }

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse registerBike(UUID poId, UUID poItemId,
                                                             PurchasingDtos.RegisterBikeRequest req, UserPrincipal actor) {

        PurchaseOrder po = findPo(poId);

        // bikes can still be registered after the PO hits RECEIVED, just not once it's closed/cancelled
        if (po.getStatus() != PurchaseStatus.ORDERED
                && po.getStatus() != PurchaseStatus.PARTIAL_RECEIVED
                && po.getStatus() != PurchaseStatus.RECEIVED) {
            throw new BusinessException("INVALID_STATUS", "Cannot register bikes for a PO in status " + po.getStatus());
        }

        PurchaseOrderItem item = findItemOfPo(poItemId, po);
        if (item.getVariant() == null) {
            throw new BusinessException("NOT_A_MOTORCYCLE_LINE", "This line is not a motorcycle line");
        }

        long registered = motorcycleRepository.countByPurchaseOrderItemId(item.getId());
        if (registered >= item.getQtyReceived()) {
            throw new BusinessException("NO_UNREGISTERED_UNITS",
                    "All received units are already registered. Record the goods receipt first.");
        }

        motorcycleService.registerFromPurchase(item, req, actor);
        return toResponse(po);
    }

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse close(UUID id, UserPrincipal actor) {
        PurchaseOrder po = findPo(id);
        for (PurchaseOrderItem i : poItemRepo.findByPurchaseOrderId(po.getId())) {
            if (i.getVariant() != null
                    && motorcycleRepository.countByPurchaseOrderItemId(i.getId()) < i.getQtyReceived()) {
                throw new BusinessException("UNREGISTERED_BIKES", "Register all received bikes before closing");
            }
        }
        if (po.getStatus() != PurchaseStatus.RECEIVED && po.getStatus() != PurchaseStatus.PARTIAL_RECEIVED) {
            throw new BusinessException("INVALID_STATUS", "Only received or partially received POs can be closed");
        }
        po.setStatus(PurchaseStatus.CLOSED);
        po.setClosedAt(Instant.now());
        return toResponse(poRepo.save(po));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PurchasingDtos.PurchaseOrderListResponse> list(
            UUID supplierId,
            String status,
            String search,
            int page,
            int size
    ) {
        Page<PurchaseOrder> result = poRepo.findByFilters(
                supplierId,
                status,
                search,
                PageRequest.of(page, size)
        );

        List<PurchasingDtos.PurchaseOrderListResponse> content =
                result.getContent()
                        .stream()
                        .map(po -> {
                            var dto = mapper.toListPoResponse(po);

                            return new PurchasingDtos.PurchaseOrderListResponse(
                                    dto.id(),
                                    dto.poNo(),
                                    dto.supplierName(),
                                    dto.poDate(),
                                    dto.invoiceNo(),
                                    (int) poItemRepo.countByPurchaseOrder_Id(po.getId()),
                                    dto.grandTotal(),
                                    dto.paymentStatus(),
                                    dto.status()
                            );
                        })
                        .toList();

        return PagedResponse.of(
                content,
                page,
                size,
                result.getTotalElements()
        );
    }
    @Override
    public PurchasingDtos.PurchaseOrderResponse updatePaymentStatus(
            UUID id,
            PurchasingDtos.@Valid UpdatePaymentStatusRequest request,
            UserPrincipal actor
    ) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase order not found: " + id
                ));

        PaymentStatus currentStatus = po.getPaymentStatus() != null
                ? po.getPaymentStatus()
                : PaymentStatus.UNPAID;

        PaymentStatus newStatus = request.paymentStatus();

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Payment status is required"
            );
        }

        // Validate allowed status transitions.
        boolean allowed = switch (currentStatus) {
            case UNPAID ->
                    newStatus == PaymentStatus.PENDING
                            || newStatus == PaymentStatus.PARTIAL
                            || newStatus == PaymentStatus.CLEARED;

            case PENDING ->
                    newStatus == PaymentStatus.PARTIAL
                            || newStatus == PaymentStatus.CLEARED
                            || newStatus == PaymentStatus.BOUNCED;

            case PARTIAL ->
                    newStatus == PaymentStatus.PARTIAL
                            || newStatus == PaymentStatus.CLEARED
                            || newStatus == PaymentStatus.BOUNCED;

            case CLEARED ->
                    newStatus == PaymentStatus.REFUNDED;

            case BOUNCED ->
                    newStatus == PaymentStatus.PENDING
                            || newStatus == PaymentStatus.UNPAID;

            case REFUNDED -> false;
        };

        if (!allowed) {
            throw new IllegalArgumentException(
                    "Invalid payment status transition: "
                            + currentStatus + " -> " + newStatus
            );
        }

        BigDecimal grandTotal = po.getGrandTotal() != null
                ? po.getGrandTotal()
                : BigDecimal.ZERO;

        BigDecimal currentPaidAmount = po.getPaidAmount() != null
                ? po.getPaidAmount()
                : BigDecimal.ZERO;

        // Apply payment amount according to selected status.
        switch (newStatus) {

            case PARTIAL -> {
                BigDecimal newPaidAmount = request.paidAmount();

                if (newPaidAmount == null) {
                    throw new IllegalArgumentException(
                            "Paid amount is required for partial payment"
                    );
                }

                if (newPaidAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException(
                            "Partial payment must be greater than zero"
                    );
                }

                if (newPaidAmount.compareTo(currentPaidAmount) < 0) {
                    throw new IllegalArgumentException(
                            "Paid amount cannot be less than the previously recorded amount"
                    );
                }

                if (newPaidAmount.compareTo(grandTotal) >= 0) {
                    throw new IllegalArgumentException(
                            "For a fully paid purchase, select CLEARED instead"
                    );
                }

                po.setPaidAmount(newPaidAmount);
            }

            case CLEARED -> {
                // Fully settle the purchase order.
                po.setPaidAmount(grandTotal);
            }

            case UNPAID -> {
                // Reset the recorded paid amount.
                po.setPaidAmount(BigDecimal.ZERO);
            }

            case PENDING, BOUNCED, REFUNDED -> {
                // Keep the previously recorded amount unchanged.
            }
        }

        po.setPaymentStatus(newStatus);

        PurchaseOrder updated = poRepo.save(po);

        return toResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchasingDtos.StatisticsResponse getStatistics() {return new PurchasingDtos.StatisticsResponse(
            poRepo.countActivePurchaseOrders(),
            poRepo.countPendingPurchaseOrders(),
            poRepo.countReceivedPurchaseOrders(),
            poRepo.countUnpaidPurchaseOrders()
    );
    }
    private PurchasingDtos.PurchaseOrderResponse toResponse(PurchaseOrder po) {
        PurchasingDtos.PurchaseOrderResponse response = mapper.toPoResponse(po);

        List<PurchasingDtos.PurchaseOrderItemResponse> items =
                poItemRepo.findByPurchaseOrderId(po.getId())
                        .stream()
                        .map(item -> {
                            var itemResponse = mapper.toPoItemResponse(item, (int) motorcycleRepository.countByPurchaseOrderItemId(item.getId()));

                            return new PurchasingDtos.PurchaseOrderItemResponse(
                                    itemResponse.id(),
                                    itemResponse.inventoryItemId(),
                                    itemResponse.itemSku(),
                                    itemResponse.itemName(),
                                    itemResponse.isMotorcycle(),
                                    item.getVariant() != null
                                            ? item.getVariant().getId()
                                            : null,
                                    itemResponse.description(),
                                    itemResponse.qty(),
                                    itemResponse.qtyReceived(),
                                    itemResponse.registeredCount(),
                                    itemResponse.unitCost(),
                                    itemResponse.lineTotal(),
                                    itemResponse.supplierPartNo()
                            );
                        })
                        .toList();

        String createdByName = po.getCreatedBy() != null
                ? userService.findById(po.getCreatedBy()).getFullName()
                : null;

        return new PurchasingDtos.PurchaseOrderResponse(
                response.id(),
                response.poNo(),
                po.getSupplier() != null ? po.getSupplier().getId() : null,
                po.getSupplier() != null ? po.getSupplier().getName() : null,
                po.getCreatedBy(),
                createdByName,
                po.getApprovedBy(),
                response.poDate(),
                response.expectedDelivery(),
                response.status(),
                po.getPaymentStatus() != null
                        ? po.getPaymentStatus().name()
                        : PaymentStatus.UNPAID.name(),
                response.subtotal(),
                response.taxAmount(),
                response.shippingCost(),
                response.grandTotal(),
                response.paidAmount(),
                response.orderedAt(),
                response.receivedAt(),
                response.closedAt(),
                response.notes(),
                items,
                response.createdAt()
        );
    }
    private String generatePoNo() {
        return "PO-" + LocalDate.now().getYear() + "-" + System.currentTimeMillis() % 100000;
    }

    private PurchaseOrder findPo(UUID id) {
        return poRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
    }

    private void assertReceivable(PurchaseOrder po) {
        if (po.getStatus() != PurchaseStatus.ORDERED && po.getStatus() != PurchaseStatus.PARTIAL_RECEIVED) {
            throw new BusinessException("INVALID_STATUS",
                    "Goods can only be received for an ordered or partially received purchase order");
        }
    }

    private PurchaseOrderItem findItemOfPo(UUID itemId, PurchaseOrder po) {
        PurchaseOrderItem item = poItemRepo.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderItem", itemId));
        if (!item.getPurchaseOrder().getId().equals(po.getId())) {
            throw new BusinessException("PURCHASE_ITEM_MISMATCH", "The purchase item does not belong to this purchase order");
        }
        return item;
    }

    private void recalcReceiveStatus(PurchaseOrder po) {
        List<PurchaseOrderItem> items = poItemRepo.findByPurchaseOrderId(po.getId());
        boolean all = items.stream().allMatch(i -> i.getQtyReceived() >= i.getQty());
        if (all) {
            po.setStatus(PurchaseStatus.RECEIVED);
            if (po.getReceivedAt() == null) po.setReceivedAt(Instant.now());
        } else {
            po.setStatus(PurchaseStatus.PARTIAL_RECEIVED);
        }
    }
}