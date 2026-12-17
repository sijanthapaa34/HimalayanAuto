package com.HimalayanAuto.CFMoto.dto.purchasing;

import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
            Boolean isActive,
            String notes,
            Instant createdAt
    ) {}

    public record SupplierListResponse(
            UUID id,
            String name,
            String phone,
            String email,
            String contactPerson,
            Boolean isActive,
            long purchaseCount,
            Instant createdAt
    ) {}

    public record CreateSupplierRequest(
            @NotBlank String name,
            String pan,
            @NotBlank String phone,
            @Email String email,
            String address,
            String contactPerson,
            String contactPhone,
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
            String paymentStatus,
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
    public record PurchaseOrderListResponse(
            UUID id,
            String poNo,
            String supplierName,
            Instant poDate,
            String invoiceNo,
            int itemCount,
            BigDecimal grandTotal,
            String paymentStatus,
            String status
    ) {}

    public record StatisticsResponse(
            long totalOrders,
            long pendingOrders,
            long receivedOrders,
            long unpaidOrders
    ) {}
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
            Integer registeredCount,
            BigDecimal unitCost,
            BigDecimal lineTotal,
            String supplierPartNo
    ) {}

    public record CreatePurchaseOrderRequest(
            @NotNull UUID supplierId,
            String invoiceNo,
            Instant expectedDelivery,
            String notes,
            List<CreatePurchaseOrderItemRequest> items
    ) {}

    public record CreatePurchaseOrderItemRequest(
            UUID inventoryItemId,
            UUID motorcycleVariantId,
            String description,
            @NotNull @Positive Integer qty,
            @NotNull @Positive BigDecimal unitCost,
            String supplierPartNo
    ) {}

    public record RegisterBikeRequest(

            @NotBlank @Size(max = 40) String vin,          // chassis no
            @NotBlank @Size(max = 40) String engineNo,
            @NotNull @Min(2000) @Max(2100) Integer modelYear,
            LocalDate receivedDate,                         // optional, defaults to today
            String notes
    ) {}

    public record ReceiveGoodsRequest(
            @NotNull UUID poItemId,
            @NotNull @Positive Integer qtyReceived
    ) {}

    public record ApprovePurchaseOrderRequest(
            String notes
    ) {}

    public record UpdatePaymentStatusRequest(
            @NotNull(message = "Payment status is required")
            PaymentStatus paymentStatus,

            @DecimalMin(
                    value = "0.01",
                    message = "Partial payment must be greater than zero"
            )
            BigDecimal paidAmount

    ) {}
}
