package com.HimalayanAuto.CFMoto.dto.dashboard;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Dashboard payload — the exact contract of the admin frontend's
 * GET /api/dashboard call (DashPayload in DashboardView.tsx).
 *
 * Field names here are NOT idiomatic-backend names on purpose: they match
 * the frontend interface verbatim (number, date, stock, bike, ...).
 * Every field is rendered by one of the three role views (ADMIN / SERVICE /
 * SALES), so nothing is nullable-by-accident: collections are always
 * non-null (empty list instead), numbers are never null.
 *
 * Display shims (documented in the README of this deliverable):
 *  - MovementRow.type: backend StockMovementType.RECEIVE is emitted as
 *    "PURCHASE_IN" because the Service dashboard filters on that string.
 *  - JobCardsStat.waitingParts and PendingApprovals are always 0/zero —
 *    no such workflow exists in the MVP domain model.
 *  - AppointmentRow.serviceType / bikeReg are "" — ServiceAppointment has
 *    neither field.
 *  - JobCardsStat.overdue is an aging proxy (open card created > 72h ago),
 *    because JobCard has no promised-delivery date column.
 */
public record DashboardDtos() {

    // ---- the whole payload ----

    public record DashboardPayload(
            BigDecimal salesToday,
            BigDecimal salesMonth,
            BigDecimal pendingPayments,
            PendingApprovals pendingApprovals,
            long customersTotal,
            long customersNewMonth,
            long suppliersActive,
            List<LowStockItem> lowStockItems,
            long lowStockCount,
            long outOfStockCount,
            MotorcyclesStat motorcycles,
            ProductsCount productsCount,
            JobCardsStat jobCards,
            List<SaleRow> recentSales,
            List<MovementRow> recentMovements,
            List<JobRow> recentJobCards,
            List<AppointmentRow> todayAppointments,
            List<JobRow> activeJobCards,
            List<PurchaseRow> recentPurchases,
            List<CategoryTotal> salesByCategory30d,
            List<MonthTotal> monthlySales,
            List<MonthCount> serviceJobsMonthly,
            List<InventorySlice> inventoryDistribution,
            List<SaleRow> recentTransactions,
            MySalesToday mySalesToday,
            List<TopProduct> topProducts,
            List<TopProduct> topSellingProducts,
            long motorcyclesAvailable,
            List<OutstandingRow> pendingPaymentsList
    ) {}

    // ---- stat blocks ----

    /** "awaiting discount approval" — no approval workflow exists; count=0, total=0. */
    public record PendingApprovals(long count, BigDecimal total) {}

    public record MotorcyclesStat(long inStock, long reserved, long sold, long inTransit, long total) {}

    public record JobCardsStat(
            long today,
            long pending,
            long completedToday,
            long overdue,
            long open,
            long inProgress,
            long waitingParts,
            long ready
    ) {}

    public record ProductsCount(long parts, long accessories) {}

    public record MySalesToday(long count, BigDecimal total) {}

    // ---- list rows ----

    /** Frontend: DashSale. number = Sale.invoiceNo. */
    public record SaleRow(
            UUID id,
            String number,
            Instant date,
            BigDecimal total,
            String paymentStatus,
            String status,
            String customerName,
            String userName
    ) {}

    /** Frontend: DashMovement. quantity is the SIGNED delta. type shimmed (see class doc). */
    public record MovementRow(
            UUID id,
            int quantity,
            String type,
            String reference,
            String userName,
            Instant createdAt,
            ProductRef product
    ) {}

    public record ProductRef(UUID id, String name, String sku) {}

    /** Frontend: DashJob. bike = snapshot "brand model (reg)". */
    public record JobRow(
            UUID id,
            String number,
            Instant date,
            String status,
            String serviceType,
            BigDecimal total,
            String customerName,
            String bike,
            String technicianName
    ) {}

    /** Frontend: todayAppointments. serviceType/bikeReg are "" (entity lacks them). */
    public record AppointmentRow(
            UUID id,
            String number,
            String timeSlot,
            String serviceType,
            String status,
            UUID jobCardId,
            String customerName,
            String bikeReg
    ) {}

    /** Frontend: recentPurchases. number = PO.poNo. */
    public record PurchaseRow(
            UUID id,
            String number,
            Instant date,
            String status,
            String paymentStatus,
            BigDecimal total,
            String supplierName
    ) {}

    /** Frontend: pendingPaymentsList. balance = grandTotal - paidAmount. */
    public record OutstandingRow(
            UUID id,
            String number,
            String customerName,
            BigDecimal balance,
            Instant date
    ) {}

    // ---- chart series ----

    /** category ∈ MOTORCYCLE | PARTS | ACCESSORIES | MIXED (frontend color map keys). */
    public record CategoryTotal(String category, BigDecimal total) {}

    /** month = "YYYY-MM" in dealership time; frontend monthLabel() parses it. */
    public record MonthTotal(String month, BigDecimal total) {}

    public record MonthCount(String month, long count) {}

    public record InventorySlice(String category, long count, BigDecimal stockValue) {}

    public record TopProduct(String name, long qty, BigDecimal revenue) {}

    // ---- low stock ----

    public record LowStockItem(UUID id, String name, String sku, int stock, int minStock, String category) {}
}
