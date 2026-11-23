package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.PurchasingMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderItemRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.HimalayanAuto.CFMoto.service.PurchaseOrderService;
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
    private final InventoryItemRepository inventoryItemRepo;
    private final SupplierRepository supplierRepo;
    private final PurchasingMapper mapper;
    private final InventoryService inventoryService;

    @Override
    @Transactional
    public PurchasingDtos.PurchaseOrderResponse create(
            PurchasingDtos.CreatePurchaseOrderRequest req,
            UserPrincipal actor
    ) {
        PurchaseOrder po = new PurchaseOrder();
        po.setPoNo(generatePoNo());

        po.setSupplier(supplierRepo.findById(req.supplierId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Supplier", req.supplierId())));

        po.setCreatedBy(actor.getId());
        po.setPoDate(Instant.now());
        po.setInvoiceNo(req.invoiceNo());
        po.setExpectedDelivery(req.expectedDelivery());
        po.setNotes(req.notes());
        po.setStatus("DRAFT");

        po = poRepo.save(po);

        BigDecimal subtotal = BigDecimal.ZERO;

        for (PurchasingDtos.CreatePurchaseOrderItemRequest itemReq : req.items()) {
            PurchaseOrderItem item = new PurchaseOrderItem();

            item.setPurchaseOrder(po);
            item.setIsMotorcycle(
                    itemReq.isMotorcycle() != null ? itemReq.isMotorcycle() : false
            );

            if (itemReq.inventoryItemId() != null) {
                InventoryItem inventoryItem = inventoryItemRepo.findById(itemReq.inventoryItemId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException("InventoryItem", itemReq.inventoryItemId()));

                item.setInventoryItem(inventoryItem);
                item.setDescription(inventoryItem.getName());
            }

            item.setVariantId(itemReq.variantId());
            item.setQty(itemReq.qty());
            item.setQtyReceived(0);
            item.setUnitCost(itemReq.unitCost());

            item.setLineTotal(
                    itemReq.unitCost().multiply(BigDecimal.valueOf(itemReq.qty()))
            );

            item.setSupplierPartNo(itemReq.supplierPartNo());

            poItemRepo.save(item);
            subtotal = subtotal.add(item.getLineTotal());
        }

        po.setSubtotal(subtotal);
        po.setTaxAmount(subtotal.multiply(new BigDecimal("0.13")));
        po.setShippingCost(BigDecimal.ZERO);
        po.setGrandTotal(subtotal.add(po.getTaxAmount()));

        po = poRepo.save(po);

        log.info("PO created: {} by {}", po.getPoNo(), actor.getUsername());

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
        po.setStatus("ORDERED");
        po.setOrderedAt(Instant.now());
        po = poRepo.save(po);
        return toResponse(po);
    }

    @Override
    public PurchasingDtos.PurchaseOrderResponse receiveGoods(UUID id, PurchasingDtos.ReceiveGoodsRequest req, UserPrincipal actor) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
        PurchaseOrderItem item = poItemRepo.findById(req.poItemId())
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderItem", req.poItemId()));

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
                        .map(mapper::toListPoResponse)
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
        List<PurchasingDtos.PurchaseOrderItemResponse> items = poItemRepo.findByPurchaseOrderId(po.getId()).stream()
                .map(mapper::toPoItemResponse)
                .toList();
        return new PurchasingDtos.PurchaseOrderResponse(
                response.id(),
                response.poNo(),
                response.supplierId(),
                response.supplierName(),
                response.createdBy(),
                response.createdByName(),
                response.approvedBy(),
                response.poDate(),
                response.expectedDelivery(),
                response.status(),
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
