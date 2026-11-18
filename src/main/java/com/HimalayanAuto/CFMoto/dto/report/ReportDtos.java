package com.HimalayanAuto.CFMoto.dto.report;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReportDtos() {

    public record DashboardResponse(
            InventorySummary inventory,
            SalesSummary sales,
            CrmSummary crm,
            ServiceSummary service,
            FinancialSummary financial,
            List<AlertItem> alerts
    ) {}

    public record InventorySummary(
            long motorcyclesAvailable,
            long motorcyclesReserved,
            long motorcyclesSoldThisMonth,
            long totalInventoryItems,
            long lowStockItems,
            BigDecimal totalStockValue
    ) {}

    public record SalesSummary(
            long salesToday,
            long salesThisMonth,
            BigDecimal revenueToday,
            BigDecimal revenueThisMonth,
            BigDecimal grossProfitThisMonth
    ) {}

    public record CrmSummary(
            long newInquiriesToday,
            long pendingFollowUps,
            long testRidesToday,
            long testRidesCompletedToday
    ) {}

    public record ServiceSummary(
            long appointmentsToday,
            long activeJobCards,
            long jobCardsCompletedToday
    ) {}

    public record FinancialSummary(
            BigDecimal outstandingPayments,
            long pendingCheques,
            BigDecimal supplierPayables
    ) {}

    public record AlertItem(
            String type,
            String severity,
            String message,
            UUID entityId
    ) {}

    public record SalesReport(
            Instant periodStart,
            Instant periodEnd,
            long totalSales,
            BigDecimal totalRevenue,
            BigDecimal totalGrossProfit,
            List<SalesByBrandRow> byBrand,
            List<SalesByModelRow> byModel,
            List<SalesBySalespersonRow> bySalesperson,
            List<DailyRevenueRow> dailyRevenue
    ) {}

    public record SalesByBrandRow(String brand, long units, BigDecimal revenue, BigDecimal grossProfit) {}
    public record SalesByModelRow(String model, long units, BigDecimal revenue, BigDecimal grossProfit) {}
    public record SalesBySalespersonRow(UUID salespersonId, String salespersonName, long units, BigDecimal revenue) {}
    public record DailyRevenueRow(String date, long units, BigDecimal revenue) {}

    public record InventoryValuationReport(
            BigDecimal totalStockValue,
            long totalUnits,
            List<InventoryValuationRow> byCategory,
            List<InventoryAgingRow> aging
    ) {}

    public record InventoryValuationRow(String category, long itemCount, long totalUnits, BigDecimal stockValue) {}
    public record InventoryAgingRow(String agingBucket, long itemCount, BigDecimal stockValue) {}

    public record OutstandingPaymentsReport(
            BigDecimal totalOutstanding,
            List<OutstandingPaymentRow> customers
    ) {}

    public record OutstandingPaymentRow(
            UUID saleId,
            String invoiceNo,
            String customerName,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            BigDecimal outstanding,
            Instant invoicedAt,
            String status
    ) {}

    public record ServicePerformanceReport(
            long totalJobCards,
            long completedJobCards,
            long cancelledJobCards,
            BigDecimal totalServiceRevenue,
            List<ServiceByAdvisorRow> byAdvisor,
            List<ServiceByTechnicianRow> byTechnician
    ) {}

    public record ServiceByAdvisorRow(UUID advisorId, String advisorName, long jobCards, BigDecimal revenue) {}
    public record ServiceByTechnicianRow(UUID technicianId, String technicianName, long jobCards, BigDecimal labourRevenue) {}

    public record CustomerAcquisitionReport(
            long newCustomersThisMonth,
            long totalCustomers,
            List<CustomerAcquisitionRow> bySource
    ) {}

    public record CustomerAcquisitionRow(String source, long count, double percentage) {}

    public record StatisticsResponse(
            long totalSpareParts,
            BigDecimal stockValue,
            long lowStock,
            long outOfStock
    ) {}
}
