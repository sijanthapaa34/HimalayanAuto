package com.HimalayanAuto.CFMoto.dto.purchasing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PurchasingDtos() {

    public record SupplierResponse(
            UUID id,
            String name,
            String pan,
            String phone,
            String email,
            String address,
            String contactPerson,
            String contactPhone,
            BigDecimal balanceNpr,
            String paymentTerms,
            Boolean isActive,
            String notes,
            Instant createdAt
    ) {}

    public record CreateSupplierRequest(
            @NotBlank String name,
            String pan,
            String phone,
            String email,
            String address,
            String contactPerson,
            String contactPhone,
            String paymentTerms,
            String notes
    ) {}

    public record UpdateSupplierRequest(
            String name,
            String pan,
            String phone,
            String email,
            String address,
            String contactPerson,
            String contactPhone,
            String paymentTerms,
            Boolean isActive,
            String notes
    ) {}

    public record PurchaseOrderResponse(
            UUID id,
            String poNo,
            UUID supplierId,
            String supplierName,
            UUID createdBy,
            String createdByName,
            UUID approvedBy,
            Instant poDate,
            Instant expectedDelivery,
            String status,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal shippingCost,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            Instant orderedAt,
            Instant receivedAt,
            Instant closedAt,
            String notes,
            List<PurchaseOrderItemResponse> items,
            Instant createdAt
    ) {}

    public record PurchaseOrderStatistics(long total, long pending, long received, long unpaid) {}

    public record PurchaseOrderItemResponse(
            UUID id,
            UUID inventoryItemId,
            String itemSku,
            String itemName,
            Boolean isMotorcycle,
            UUID variantId,
            String description,
            Integer qty,
            Integer qtyReceived,
            BigDecimal unitCost,
            BigDecimal lineTotal,
            String supplierPartNo
    ) {}

    public record CreatePurchaseOrderRequest(
            @NotNull UUID supplierId,
            Instant expectedDelivery,
            String notes,
            List<CreatePurchaseOrderItemRequest> items
    ) {}

    public record CreatePurchaseOrderItemRequest(
            UUID inventoryItemId,
            Boolean isMotorcycle,
            UUID variantId,
            @NotBlank String description,
            @NotNull @Positive Integer qty,
            @NotNull @Positive BigDecimal unitCost,
            String supplierPartNo
    ) {}

    public record ReceiveGoodsRequest(
            @NotNull UUID poItemId,
            @NotNull @Positive Integer qtyReceived
    ) {}

    public record ApprovePurchaseOrderRequest(
            String notes
    ) {}
}
