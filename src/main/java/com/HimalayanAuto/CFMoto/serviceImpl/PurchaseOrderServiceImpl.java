package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.PurchasingMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderItemRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.HimalayanAuto.CFMoto.service.MotorcycleService;
import com.HimalayanAuto.CFMoto.service.PurchaseOrderService;
import com.HimalayanAuto.CFMoto.service.UserManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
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
        po.setStatus("DRAFT");

        po = poRepo.save(po);

        BigDecimal subtotal = BigDecimal.ZERO;

        for (PurchasingDtos.CreatePurchaseOrderItemRequest itemReq : req.items()) {

            PurchaseOrderItem item = new PurchaseOrderItem();

            item.setPurchaseOrder(po);

            boolean isMotorcycle =
                    Boolean.TRUE.equals(itemReq.isMotorcycle());

            item.setIsMotorcycle(isMotorcycle);

            if (isMotorcycle) {

                if (itemReq.motorcycleId() == null) {
                    throw new BusinessException("MOTORCYCLE_REQUIRED",
                            "Motorcycle ID is required for motorcycle purchase items");
                }

                if (itemReq.inventoryItemId() != null) {
                    throw new BusinessException("INVALID_PURCHASE_ITEM",
                            "A purchase item cannot be both a motorcycle and an inventory item");
                }
                if (itemReq.qty() != 1) {
                    throw new BusinessException("INVALID_MOTORCYCLE_QUANTITY",
                            "Each motorcycle purchase line must reference exactly one unit");
                }

                Motorcycle motorcycle =
                        motorcycleService.findById(itemReq.motorcycleId());
                if (motorcycle.getStatus() != com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus.ORDERED
                        && motorcycle.getStatus() != com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus.IN_TRANSIT) {
                    throw new BusinessException("MOTORCYCLE_NOT_ORDERABLE",
                            "Only motorcycles in ORDERED or IN_TRANSIT status can be added to a purchase order");
                }

                item.setMotorcycle(motorcycle);
                item.setDescription(
                        motorcycle.getVariant().getName()
                );

            } else {

                if (itemReq.motorcycleId() != null) {
                    throw new BusinessException("INVALID_PURCHASE_ITEM",
                            "Motorcycle ID cannot be provided for an inventory item");
                }

                if (itemReq.inventoryItemId() == null) {

                    // TODO: Create a new inventory item here.
                    // Keep its stock at zero / unavailable until goods receipt.
                    throw new BusinessException("INVENTORY_ITEM_REQUIRED",
                            "Select an existing inventory item for a purchase line");

                } else {

                    InventoryItem inventoryItem =
                            inventoryService.findById(itemReq.inventoryItemId());

                    item.setInventoryItem(inventoryItem);
                    item.setDescription(inventoryItem.getName());
                }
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
    @Transactional(readOnly = true)
    public PurchasingDtos.PurchaseOrderResponse getById(UUID id) {
        return toResponse(poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id)));
    }

    @Override
    public PurchasingDtos.PurchaseOrderResponse approve(UUID id, PurchasingDtos.ApprovePurchaseOrderRequest req, UserPrincipal actor) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
        if (!"DRAFT".equals(po.getStatus()) && !"SUBMITTED".equals(po.getStatus())) {
            throw new BusinessException("INVALID_STATUS", "Only DRAFT/SUBMITTED POs can be approved");
        }
        po.setApprovedBy(actor.getId());
        po.setStatus("APPROVED");
        if (req.notes() != null) po.setNotes(req.notes());
        po = poRepo.save(po);
        return toResponse(po);
    }

    @Override
    public PurchasingDtos.PurchaseOrderResponse order(UUID id, UserPrincipal actor) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
        if (!"APPROVED".equals(po.getStatus())) {
            throw new BusinessException("INVALID_STATUS", "Only approved purchase orders can be ordered");
        }
        for (PurchaseOrderItem item : poItemRepo.findByPurchaseOrderId(po.getId())) {
            if (Boolean.TRUE.equals(item.getIsMotorcycle()) && item.getMotorcycle() != null
                    && item.getMotorcycle().getStatus()
                    == com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus.ORDERED) {
                motorcycleService.updateStatus(item.getMotorcycle().getId(),
                        new com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos.MotorcycleStatusUpdateRequest(
                                com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus.IN_TRANSIT,
                                "Purchase order " + po.getPoNo() + " ordered"),
                        actor);
            }
        }
        po.setStatus("ORDERED");
        po.setOrderedAt(Instant.now());
        po = poRepo.save(po);
        return toResponse(po);
    }

    @Override
    public PurchasingDtos.PurchaseOrderResponse receiveGoods(UUID id, PurchasingDtos.ReceiveGoodsRequest req, UserPrincipal actor) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
        if (!"ORDERED".equals(po.getStatus()) && !"PARTIAL_RECEIVED".equals(po.getStatus())) {
            throw new BusinessException("INVALID_STATUS",
                    "Goods can only be received for an ordered or partially received purchase order");
        }
        PurchaseOrderItem item = poItemRepo.findById(req.poItemId())
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderItem", req.poItemId()));
        if (!item.getPurchaseOrder().getId().equals(po.getId())) {
            throw new BusinessException("PURCHASE_ITEM_MISMATCH",
                    "The purchase item does not belong to this purchase order");
        }

        int newReceived = item.getQtyReceived() + req.qtyReceived();
        if (newReceived > item.getQty()) {
            throw new BusinessException("OVER_RECEIVED", "Received qty exceeds ordered qty");
        }
        item.setQtyReceived(newReceived);
        poItemRepo.save(item);

        if (item.getInventoryItem() != null) {
            UUID inventoryItemId = item.getInventoryItem().getId();
            inventoryService.recordMovement(new com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos.StockMovementRequest(
                    inventoryItemId,
                    StockMovementType.RECEIVE,
                    req.qtyReceived(),
                    "Purchase receipt",
                    null,
                    po.getId(),
                    "PURCHASE_ORDER",
                    po.getPoNo()
            ), actor);
            inventoryService.updateCostPrice(inventoryItemId,
                    new com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos.UpdateCostPriceRequest(
                            item.getUnitCost(), "Updated from purchase order " + po.getPoNo()),
                    actor);
        } else if (Boolean.TRUE.equals(item.getIsMotorcycle())) {
            if (newReceived != item.getQty()) {
                throw new BusinessException("PARTIAL_MOTORCYCLE_RECEIPT_UNSUPPORTED",
                        "A motorcycle unit must be received as a whole unit");
            }
            if (item.getMotorcycle() == null) {
                throw new BusinessException("MOTORCYCLE_REQUIRED",
                        "The purchase item is not linked to a motorcycle unit");
            }
            Motorcycle motorcycle = motorcycleService.findById(item.getMotorcycle().getId());
            if (motorcycle.getStatus() == MotorcycleStatus.ORDERED) {
                motorcycleService.updateStatus(motorcycle.getId(),
                        new com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos.MotorcycleStatusUpdateRequest(
                                MotorcycleStatus.IN_TRANSIT,
                                "Supplier dispatch recorded during receipt for PO " + po.getPoNo()),
                        actor);
            } else if (motorcycle.getStatus() != MotorcycleStatus.IN_TRANSIT) {
                throw new BusinessException("MOTORCYCLE_NOT_IN_TRANSIT",
                        "A motorcycle must be ORDERED or IN_TRANSIT before it can be received (current status: "
                                + motorcycle.getStatus() + ")");
            }
            motorcycleService.updateStatus(item.getMotorcycle().getId(),
                    new com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos.MotorcycleStatusUpdateRequest(
                            MotorcycleStatus.RECEIVED,
                            "Received against purchase order " + po.getPoNo()),
                    actor);
        }

        // Check if all items fully received
        List<PurchaseOrderItem> items = poItemRepo.findByPurchaseOrderId(po.getId());
        boolean allReceived = items.stream().allMatch(i -> i.getQtyReceived().equals(i.getQty()));
        if (allReceived) {
            po.setStatus("RECEIVED");
            po.setReceivedAt(Instant.now());
        } else {
            po.setStatus("PARTIAL_RECEIVED");
        }
        po = poRepo.save(po);
        log.info("Goods received: {} {} for PO {} by {}", req.qtyReceived(), item.getDescription(), po.getPoNo(), actor.getUsername());
        return toResponse(po);
    }

    @Override
    public PurchasingDtos.PurchaseOrderResponse close(UUID id, UserPrincipal actor) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
        if (!"RECEIVED".equals(po.getStatus())) {
            throw new BusinessException("INVALID_STATUS", "Only fully received purchase orders can be closed");
        }
        po.setStatus("CLOSED");
        po.setClosedAt(Instant.now());
        po = poRepo.save(po);
        return toResponse(po);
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
                            var itemResponse = mapper.toPoItemResponse(item);

                            return new PurchasingDtos.PurchaseOrderItemResponse(
                                    itemResponse.id(),
                                    itemResponse.inventoryItemId(),
                                    itemResponse.itemSku(),
                                    itemResponse.itemName(),
                                    itemResponse.isMotorcycle(),
                                    item.getMotorcycle() != null
                                            ? item.getMotorcycle().getId()
                                            : null,
                                    itemResponse.description(),
                                    itemResponse.qty(),
                                    itemResponse.qtyReceived(),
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
        return "PO-" + java.time.LocalDate.now().getYear() + "-" + System.currentTimeMillis() % 100000;
    }
}
