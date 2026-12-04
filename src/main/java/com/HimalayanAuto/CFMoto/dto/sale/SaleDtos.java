package com.HimalayanAuto.CFMoto.dto.sale;

import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SaleDtos() {

    public record SaleResponse(
            UUID id,
            String invoiceNo,
            UUID customerId,
            String customerName,
            UUID salespersonId,
            String salespersonName,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal taxableAmount,
            BigDecimal vatAmount,
            BigDecimal grandTotal,
            SaleStatus status,
            BigDecimal paidAmount,
            BigDecimal outstanding,
            Instant invoicedAt,
            Instant paidAt,
            List<SaleItemResponse> items,
            List<PaymentResponse> payments,
            Instant createdAt
    ) {}

    public record SaleItemResponse(
            UUID id,
            UUID motorcycleId,
            UUID inventoryItemId,
            String itemSku,
            String description,
            Integer qty,
            BigDecimal unitPrice,
            BigDecimal lineDiscount,
            BigDecimal lineTotal
    ) {}

    public record PaymentResponse(
            UUID id,
            PaymentMethod method,
            BigDecimal amount,
            PaymentStatus status,
            String reference,
            String bankOrPayer,
            LocalDate instrumentDate,
            Instant clearedAt,
            UUID recordedBy,
            Instant createdAt
    ) {}

    public record CreateSaleRequest(
            UUID customerId,
            String customerName,
            UUID salespersonId,
            BigDecimal discount,
            String notes,
            List<CreateSaleItemRequest> items
    ) {}

    public record PosCheckoutRequest(
            UUID customerId,
            String customerName,
            @NotNull List<@jakarta.validation.Valid CreateSaleItemRequest> items,
            @NotNull PaymentMethod paymentMethod,
            @NotNull @jakarta.validation.constraints.PositiveOrZero BigDecimal amountPaid
    ) {}

    public record PosCheckoutResponse(
            SaleResponse sale,
            PaymentResponse payment
    ) {}

    public record CreateSaleItemRequest(
            UUID motorcycleId,
            UUID inventoryItemId,
            @NotBlank String description,
            String itemSku,
            @NotNull @Positive Integer qty,
            @NotNull @Positive BigDecimal unitPrice,
            BigDecimal lineDiscount
    ) {}

    public record AddSaleItemRequest(
            UUID motorcycleId,
            UUID inventoryItemId,
            @NotBlank String description,
            String itemSku,
            @NotNull @Positive Integer qty,
            @NotNull @Positive BigDecimal unitPrice,
            BigDecimal lineDiscount
    ) {}

    public record RecordPaymentRequest(
            @NotNull PaymentMethod method,
            @NotNull @Positive BigDecimal amount,
            String reference,
            String bankOrPayer,
            LocalDate instrumentDate
    ) {}

    public record ChangeSaleStatusRequest(
            @NotNull SaleStatus status,
            @Size(max = 200)
            String reason
    ) {}

    public record ChangePaymentStatusRequest(
            @NotNull PaymentStatus status,
            @Size(max = 500)
            String reason
    ) {}

    public record RefundRequest(
            @NotNull @Positive BigDecimal amount,
            @NotBlank String reason
    ) {}

    public record SaleSummary(
            UUID id,
            String invoiceNo,
            String customerName,
            String salespersonName,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            BigDecimal outstanding,
            SaleStatus status,
            Instant invoicedAt,
            Instant createdAt
    ) {}

    public record PaymentListItem(
            UUID id,
            UUID saleId,
            String invoiceNo,
            String customerName,
            PaymentMethod method,
            BigDecimal amount,
            PaymentStatus status,
            String reference,
            String bankOrPayer,
            LocalDate instrumentDate,
            Instant clearedAt,
            UUID recordedBy,
            Instant createdAt
    ) {}

    public record StatisticsResponse(
            long totalSales,
            long pendingSales,
            long completedSales,
            BigDecimal totalRevenue,
            BigDecimal pendingPayments
    ) {}
}
