package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.dashboard.DashboardDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import com.HimalayanAuto.CFMoto.model.service.ServiceAppointment;
import com.HimalayanAuto.CFMoto.service.DashboardService;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Dashboard aggregation for the admin frontend (see DashboardDtos for the
 * exact contract). All queries go through the EntityManager with fully
 * typed parameters — the "(:x IS NULL OR ...)" optional-filter pattern that
 * breaks Hibernate 7 bootstrap validation is deliberately not used here.
 *
 * Every "today"/"this month"/"YYYY-MM" boundary is computed in dealership
 * time (app.business-timezone, default Asia/Kathmandu). A sale's effective
 * date is COALESCE(invoicedAt, createdAt) so DRAFT-turned-INVOICED records
 * never fall out of the charts even if one code path forgets invoicedAt.
 *
 * Display shims (why, and how to remove them — see this deliverable's README):
 *  - RECEIVE movements are emitted as type "PURCHASE_IN" so the Service
 *    dashboard's receipts filter works unchanged; everything else keeps the
 *    StockMovementType name.
 *  - jobCards.waitingParts and pendingApprovals are structurally zero.
 *  - jobCards.overdue = open cards created more than 72h ago (no promised
 *    delivery date exists on JobCard).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final EntityManager em;

    @Value("${app.business-timezone:Asia/Kathmandu}")
    private String businessTimezone;

    @PostConstruct
    void checkTimezoneConfig() {
        ZoneId.of(businessTimezone); // fail fast on a bad app.business-timezone value
    }

    // ---- status sets (mirror the entity javadocs) ----

    /** Sales that count as revenue: invoiced, fully or partially paid. */
    private static final Set<SaleStatus> COUNTED_SALE_STATUSES =
            EnumSet.of(SaleStatus.INVOICED, SaleStatus.PAID, SaleStatus.PARTIAL);

    /** Sales that can still collect money. */
    private static final Set<SaleStatus> OUTSTANDING_SALE_STATUSES =
            EnumSet.of(SaleStatus.INVOICED, SaleStatus.PARTIAL);

    /** Job cards not yet terminal. */
    private static final Set<JobCardStatus> OPEN_JOB_STATUSES = EnumSet.of(
            JobCardStatus.CREATED, JobCardStatus.DIAGNOSING, JobCardStatus.AWAITING_APPROVAL,
            JobCardStatus.APPROVED, JobCardStatus.IN_PROGRESS, JobCardStatus.QUALITY_CHECK,
            JobCardStatus.READY_FOR_DELIVERY);

    /** Waiting for pickup / estimate approval — not yet on a lift. */
    private static final Set<JobCardStatus> PENDING_JOB_STATUSES = EnumSet.of(
            JobCardStatus.CREATED, JobCardStatus.DIAGNOSING,
            JobCardStatus.AWAITING_APPROVAL, JobCardStatus.APPROVED);

    private static final Set<ServiceAppointmentStatus> HIDDEN_APPOINTMENT_STATUSES = EnumSet.of(
            ServiceAppointmentStatus.CANCELLED_BY_CUSTOMER,
            ServiceAppointmentStatus.CANCELLED_BY_SHOWROOM,
            ServiceAppointmentStatus.NO_SHOW);

    /** Units physically present and not sold/damaged. */
    private static final Set<MotorcycleStatus> IN_STOCK_MOTORCYCLE_STATUSES = EnumSet.of(
            MotorcycleStatus.RECEIVED, MotorcycleStatus.INSPECTED,
            MotorcycleStatus.AVAILABLE, MotorcycleStatus.RETURNED);

    /** Sellable today (public listing or PDI done). */
    private static final Set<MotorcycleStatus> AVAILABLE_MOTORCYCLE_STATUSES = EnumSet.of(
            MotorcycleStatus.AVAILABLE, MotorcycleStatus.INSPECTED);

    private static final Set<MotorcycleStatus> SOLD_MOTORCYCLE_STATUSES = EnumSet.of(
            MotorcycleStatus.SOLD, MotorcycleStatus.DELIVERED);

    /** Open card created before this instant counts as overdue (72h aging proxy). */
    private static final long OVERDUE_AFTER_HOURS = 72;

    @Override
    public DashboardDtos.DashboardPayload get(UserPrincipal actor) {
        ZoneId tz = ZoneId.of(businessTimezone);
        Instant dayStart = LocalDate.now(tz).atStartOfDay(tz).toInstant();
        Instant dayEnd = LocalDate.now(tz).plusDays(1).atStartOfDay(tz).toInstant();
        Instant monthStart = LocalDate.now(tz).withDayOfMonth(1).atStartOfDay(tz).toInstant();
        Instant thirtyDaysAgo = dayStart.minusSeconds(30L * 24 * 3600);
        Instant twelveMonthsAgo = YearMonth.now(tz).minusMonths(11).atDay(1).atStartOfDay(tz).toInstant();
        Instant sixMonthsAgo = YearMonth.now(tz).minusMonths(5).atDay(1).atStartOfDay(tz).toInstant();
        Instant overdueCutoff = Instant.now().minusSeconds(OVERDUE_AFTER_HOURS * 3600);

        // ---- money ----
        BigDecimal salesToday = sumSales(dayStart, dayEnd);
        BigDecimal salesMonth = sumSales(monthStart, dayEnd);
        BigDecimal pendingPayments = sumOutstanding();

        // ---- customers / suppliers ----
        long customersTotal = countSimple("SELECT COUNT(c) FROM Customer c WHERE c.deletedAt IS NULL");
        long customersNewMonth = em.createQuery(
                "SELECT COUNT(c) FROM Customer c WHERE c.deletedAt IS NULL AND c.createdAt >= :from", Long.class)
                .setParameter("from", monthStart)
                .getSingleResult();
        long suppliersActive = em.createQuery(
                "SELECT COUNT(s) FROM Supplier s WHERE s.deletedAt IS NULL AND s.isActive = true", Long.class)
                .getSingleResult();

        // ---- low stock ----
        List<InventoryItem> lowStock = em.createQuery(
                "SELECT i FROM InventoryItem i WHERE i.deletedAt IS NULL AND i.qtyOnHand <= i.minStock "
                        + "ORDER BY i.qtyOnHand ASC", InventoryItem.class)
                .setMaxResults(12)
                .getResultList();
        long lowStockCount = countSimple(
                "SELECT COUNT(i) FROM InventoryItem i WHERE i.deletedAt IS NULL AND i.qtyOnHand <= i.minStock");
        long outOfStockCount = countSimple(
                "SELECT COUNT(i) FROM InventoryItem i WHERE i.deletedAt IS NULL AND i.qtyOnHand = 0");

        // ---- inventory distribution + product counts (one GROUP BY) ----
        List<Object[]> invRows = em.createQuery(
                "SELECT i.itemType, COUNT(i), SUM(i.qtyOnHand * i.costPrice) FROM InventoryItem i "
                        + "WHERE i.deletedAt IS NULL GROUP BY i.itemType", Object[].class)
                .getResultList();
        List<DashboardDtos.InventorySlice> distribution = new ArrayList<>();
        long partsCount = 0;
        long accessoriesCount = 0;
        for (Object[] row : invRows) {
            InventoryItemType type = (InventoryItemType) row[0];
            long count = toLong(row[1]);
            String category = categoryOf(type);
            distribution.add(new DashboardDtos.InventorySlice(category, count, toMoney(row[2])));
            if (type == InventoryItemType.SPARE_PART) {
                partsCount = count;
            } else if (type == InventoryItemType.ACCESSORY) {
                accessoriesCount = count;
            }
        }

        // ---- motorcycles (one GROUP BY) ----
        List<Object[]> mcRows = em.createQuery(
                "SELECT m.status, COUNT(m) FROM Motorcycle m WHERE m.deletedAt IS NULL GROUP BY m.status",
                Object[].class)
                .getResultList();
        long mcInStock = 0;
        long mcReserved = 0;
        long mcSold = 0;
        long mcInTransit = 0;
        long mcTotal = 0;
        for (Object[] row : mcRows) {
            MotorcycleStatus status = (MotorcycleStatus) row[0];
            long count = toLong(row[1]);
            mcTotal += count;
            if (IN_STOCK_MOTORCYCLE_STATUSES.contains(status)) mcInStock += count;
            if (status == MotorcycleStatus.RESERVED) mcReserved += count;
            if (SOLD_MOTORCYCLE_STATUSES.contains(status)) mcSold += count;
            if (status == MotorcycleStatus.PURCHASED) mcInTransit += count;
        }
        long mcAvailable = 0;
        for (Object[] row : mcRows) {
            if (AVAILABLE_MOTORCYCLE_STATUSES.contains((MotorcycleStatus) row[0])) {
                mcAvailable += toLong(row[1]);
            }
        }

        // ---- job cards (one GROUP BY + three date-filtered counts) ----
        List<Object[]> jcRows = em.createQuery(
                "SELECT j.status, COUNT(j) FROM JobCard j WHERE j.deletedAt IS NULL GROUP BY j.status",
                Object[].class)
                .getResultList();
        Map<JobCardStatus, Long> byStatus = new HashMap<JobCardStatus, Long>();
        for (Object[] row : jcRows) {
            byStatus.put((JobCardStatus) row[0], toLong(row[1]));
        }
        long jcOpen = sumByStatus(byStatus, OPEN_JOB_STATUSES);
        long jcPending = sumByStatus(byStatus, PENDING_JOB_STATUSES);
        long jobsToday = em.createQuery(
                "SELECT COUNT(j) FROM JobCard j WHERE j.deletedAt IS NULL AND j.createdAt >= :from AND j.createdAt < :to",
                Long.class)
                .setParameter("from", dayStart).setParameter("to", dayEnd)
                .getSingleResult();
        long completedToday = em.createQuery(
                "SELECT COUNT(j) FROM JobCard j WHERE j.deletedAt IS NULL AND "
                        + "((j.completedAt >= :from AND j.completedAt < :to) "
                        + "OR (j.deliveredAt >= :from AND j.deliveredAt < :to))", Long.class)
                .setParameter("from", dayStart).setParameter("to", dayEnd)
                .getSingleResult();
        long jobsOverdue = em.createQuery(
                "SELECT COUNT(j) FROM JobCard j WHERE j.deletedAt IS NULL AND j.status IN :open AND j.createdAt < :cutoff",
                Long.class)
                .setParameter("open", OPEN_JOB_STATUSES).setParameter("cutoff", overdueCutoff)
                .getSingleResult();

        // ---- recent sales + outstanding list (needs customer names) ----
        List<Sale> recentSaleEntities = em.createQuery(
                "SELECT s FROM Sale s WHERE s.deletedAt IS NULL AND s.status IN :counted "
                        + "ORDER BY COALESCE(s.invoicedAt, s.createdAt) DESC", Sale.class)
                .setParameter("counted", COUNTED_SALE_STATUSES)
                .setMaxResults(8)
                .getResultList();
        List<Sale> outstandingEntities = em.createQuery(
                "SELECT s FROM Sale s WHERE s.deletedAt IS NULL AND s.status IN :outstanding "
                        + "AND s.grandTotal > s.paidAmount ORDER BY COALESCE(s.invoicedAt, s.createdAt) ASC", Sale.class)
                .setParameter("outstanding", OUTSTANDING_SALE_STATUSES)
                .setMaxResults(10)
                .getResultList();
        Map<UUID, String> customerNames = loadCustomerNames(recentSaleEntities, outstandingEntities);

        // ---- movements ----
        List<StockMovement> movements = em.createQuery(
                "SELECT m FROM StockMovement m ORDER BY m.createdAt DESC", StockMovement.class)
                .setMaxResults(10)
                .getResultList();

        // ---- job card lists ----
        List<JobCard> recentJobs = em.createQuery(
                "SELECT j FROM JobCard j WHERE j.deletedAt IS NULL ORDER BY j.createdAt DESC", JobCard.class)
                .setMaxResults(8)
                .getResultList();
        List<JobCard> activeJobs = em.createQuery(
                "SELECT j FROM JobCard j WHERE j.deletedAt IS NULL AND j.status IN :open "
                        + "ORDER BY j.createdAt DESC", JobCard.class)
                .setParameter("open", OPEN_JOB_STATUSES)
                .setMaxResults(10)
                .getResultList();

        // ---- appointments today ----
        List<ServiceAppointment> appointments = em.createQuery(
                "SELECT a FROM ServiceAppointment a WHERE a.deletedAt IS NULL AND "
                        + "a.scheduledAt >= :from AND a.scheduledAt < :to AND a.status NOT IN :hidden "
                        + "ORDER BY a.scheduledAt ASC", ServiceAppointment.class)
                .setParameter("from", dayStart).setParameter("to", dayEnd)
                .setParameter("hidden", HIDDEN_APPOINTMENT_STATUSES)
                .setMaxResults(12)
                .getResultList();

        // ---- recent purchases ----
        List<PurchaseOrder> purchases = em.createQuery(
                "SELECT p FROM PurchaseOrder p WHERE p.deletedAt IS NULL ORDER BY p.poDate DESC", PurchaseOrder.class)
                .setMaxResults(6)
                .getResultList();

        // ---- charts from fetched rows (grouped in Java: dialect-free) ----
        List<Object[]> saleMoneyRows = em.createQuery(
                "SELECT s.invoicedAt, s.createdAt, s.grandTotal FROM Sale s WHERE s.deletedAt IS NULL "
                        + "AND s.status IN :counted AND COALESCE(s.invoicedAt, s.createdAt) >= :from", Object[].class)
                .setParameter("counted", COUNTED_SALE_STATUSES)
                .setParameter("from", twelveMonthsAgo)
                .getResultList();
        List<DashboardDtos.MonthTotal> monthlySales = groupMoneyByMonth(saleMoneyRows, 12, tz);

        List<Object[]> jobDateRows = em.createQuery(
                "SELECT j.createdAt, j.status FROM JobCard j WHERE j.deletedAt IS NULL AND j.createdAt >= :from",
                Object[].class)
                .setParameter("from", sixMonthsAgo)
                .getResultList();
        List<DashboardDtos.MonthCount> serviceJobsMonthly = groupJobCountsByMonth(jobDateRows, 6, tz);

        List<Object[]> itemRows = em.createQuery(
                "SELECT si.motorcycleId, i.itemType, si.description, si.qty, si.lineTotal FROM SaleItem si "
                        + "JOIN si.sale s LEFT JOIN si.inventoryItem i WHERE s.deletedAt IS NULL "
                        + "AND s.status IN :counted AND COALESCE(s.invoicedAt, s.createdAt) >= :from", Object[].class)
                .setParameter("counted", COUNTED_SALE_STATUSES)
                .setParameter("from", thirtyDaysAgo)
                .getResultList();
        List<DashboardDtos.CategoryTotal> salesByCategory = groupSalesByCategory(itemRows);
        List<DashboardDtos.TopProduct> topProducts = groupTopProducts(itemRows, 5);

        // ---- my sales today (salesperson view) ----
        DashboardDtos.MySalesToday mySalesToday;
        if (actor == null) {
            mySalesToday = new DashboardDtos.MySalesToday(0, BigDecimal.ZERO);
        } else {
            Object[] mine = em.createQuery(
                    "SELECT COUNT(s), COALESCE(SUM(s.grandTotal), 0) FROM Sale s WHERE s.salespersonId = :uid "
                            + "AND s.deletedAt IS NULL AND s.status IN :counted "
                            + "AND COALESCE(s.invoicedAt, s.createdAt) >= :from AND COALESCE(s.invoicedAt, s.createdAt) < :to",
                    Object[].class)
                    .setParameter("uid", actor.getId())
                    .setParameter("counted", COUNTED_SALE_STATUSES)
                    .setParameter("from", dayStart).setParameter("to", dayEnd)
                    .getSingleResult();
            mySalesToday = new DashboardDtos.MySalesToday(toLong(mine[0]), toMoney(mine[1]));
        }

        // ---- assemble ----
        return new DashboardDtos.DashboardPayload(
                salesToday,
                salesMonth,
                pendingPayments,
                new DashboardDtos.PendingApprovals(0, BigDecimal.ZERO), // no approval workflow yet
                customersTotal,
                customersNewMonth,
                suppliersActive,
                toLowStockItems(lowStock),
                lowStockCount,
                outOfStockCount,
                new DashboardDtos.MotorcyclesStat(mcInStock, mcReserved, mcSold, mcInTransit, mcTotal),
                new DashboardDtos.ProductsCount(partsCount, accessoriesCount),
                new DashboardDtos.JobCardsStat(jobsToday, jcPending, completedToday, jobsOverdue,
                        jcOpen, byStatus.getOrDefault(JobCardStatus.IN_PROGRESS, 0L),
                        0L, // no "waiting for parts" concept in the MVP model
                        byStatus.getOrDefault(JobCardStatus.READY_FOR_DELIVERY, 0L)),
                toSaleRows(recentSaleEntities, customerNames),
                toMovementRows(movements),
                toJobRows(recentJobs),
                toAppointmentRows(appointments),
                toJobRows(activeJobs),
                toPurchaseRows(purchases),
                salesByCategory,
                monthlySales,
                serviceJobsMonthly,
                distribution,
                toSaleRows(recentSaleEntities, customerNames), // recentTransactions = same list
                mySalesToday,
                topProducts,
                topProducts, // topSellingProducts = same data, sales view
                mcAvailable,
                toOutstandingRows(outstandingEntities, customerNames));
    }

    // ------------------------------------------------------------- helpers

    private BigDecimal sumSales(Instant from, Instant to) {
        return toMoney(em.createQuery(
                "SELECT COALESCE(SUM(s.grandTotal), 0) FROM Sale s WHERE s.deletedAt IS NULL "
                        + "AND s.status IN :counted AND COALESCE(s.invoicedAt, s.createdAt) >= :from "
                        + "AND COALESCE(s.invoicedAt, s.createdAt) < :to", Object.class)
                .setParameter("counted", COUNTED_SALE_STATUSES)
                .setParameter("from", from).setParameter("to", to)
                .getSingleResult());
    }

    private BigDecimal sumOutstanding() {
        return toMoney(em.createQuery(
                "SELECT COALESCE(SUM(s.grandTotal - s.paidAmount), 0) FROM Sale s WHERE s.deletedAt IS NULL "
                        + "AND s.status IN :outstanding AND s.grandTotal > s.paidAmount", Object.class)
                .setParameter("outstanding", OUTSTANDING_SALE_STATUSES)
                .getSingleResult());
    }

    private long countSimple(String ql) {
        return em.createQuery(ql, Long.class).getSingleResult();
    }

    private long sumByStatus(Map<JobCardStatus, Long> byStatus, Set<JobCardStatus> statuses) {
        long total = 0;
        for (JobCardStatus s : statuses) {
            total += byStatus.getOrDefault(s, 0L);
        }
        return total;
    }

    /** Customer names for sale rows, in ONE query (Sales carry only customerId). */
    private Map<UUID, String> loadCustomerNames(List<Sale> recent, List<Sale> outstanding) {
        Set<UUID> ids = new HashSet<UUID>();
        for (Sale s : recent) ids.add(s.getCustomerId());
        for (Sale s : outstanding) ids.add(s.getCustomerId());
        Map<UUID, String> names = new HashMap<UUID, String>();
        if (ids.isEmpty()) return names;
        List<Object[]> rows = em.createQuery(
                "SELECT c.id, c.name FROM Customer c WHERE c.id IN :ids", Object[].class)
                .setParameter("ids", ids)
                .getResultList();
        for (Object[] row : rows) {
            names.put((UUID) row[0], (String) row[1]);
        }
        return names;
    }

    private List<DashboardDtos.LowStockItem> toLowStockItems(List<InventoryItem> items) {
        List<DashboardDtos.LowStockItem> list = new ArrayList<>();
        for (InventoryItem i : items) {
            int qty = i.getQtyOnHand() == null ? 0 : i.getQtyOnHand();
            int min = i.getMinStock() == null ? 0 : i.getMinStock();
            list.add(new DashboardDtos.LowStockItem(i.getId(), i.getName(), i.getSku(),
                    qty, min, i.getItemType() == null ? "" : i.getItemType().name()));
        }
        return list;
    }

    private List<DashboardDtos.SaleRow> toSaleRows(List<Sale> sales, Map<UUID, String> customerNames) {
        List<DashboardDtos.SaleRow> list = new ArrayList<>();
        for (Sale s : sales) {
            list.add(new DashboardDtos.SaleRow(
                    s.getId(),
                    s.getInvoiceNo(),
                    effectiveDate(s),
                    s.getGrandTotal() == null ? BigDecimal.ZERO : s.getGrandTotal(),
                    paymentStatusOf(s),
                    s.getStatus() == null ? "" : s.getStatus().name(),
                    customerNames.getOrDefault(s.getCustomerId(), ""),
                    null));
        }
        return list;
    }

    private List<DashboardDtos.MovementRow> toMovementRows(List<StockMovement> movements) {
        List<DashboardDtos.MovementRow> list = new ArrayList<>();
        for (StockMovement m : movements) {
            DashboardDtos.ProductRef product = null;
            if (m.getItem() != null) {
                product = new DashboardDtos.ProductRef(m.getItem().getId(),
                        m.getItem().getName(), m.getItem().getSku());
            }
            list.add(new DashboardDtos.MovementRow(
                    m.getId(),
                    m.getQtyDelta() == null ? 0 : m.getQtyDelta(),
                    displayMovementType(m.getMovementType()),
                    m.getRefDisplay(),
                    null,
                    m.getCreatedAt(),
                    product));
        }
        return list;
    }

    private List<DashboardDtos.JobRow> toJobRows(List<JobCard> jobs) {
        List<DashboardDtos.JobRow> list = new ArrayList<>();
        for (JobCard j : jobs) {
            list.add(new DashboardDtos.JobRow(
                    j.getId(),
                    j.getJobCardNo(),
                    j.getCreatedAt(),
                    j.getStatus() == null ? "" : j.getStatus().name(),
                    j.getServiceType() == null ? "" : j.getServiceType().name(),
                    j.getTotal() == null ? BigDecimal.ZERO : j.getTotal(),
                    j.getCustomer() == null ? "" : j.getCustomer().getName(),
                    bikeLabel(j),
                    j.getTechnicianId().getFullName()));
        }
        return list;
    }

    private List<DashboardDtos.AppointmentRow> toAppointmentRows(List<ServiceAppointment> appts) {
        List<DashboardDtos.AppointmentRow> list = new ArrayList<>();
        for (ServiceAppointment a : appts) {
            list.add(new DashboardDtos.AppointmentRow(
                    a.getId(),
                    a.getAppointmentNo(),
                    a.getTimeSlot(),
                    "", // ServiceAppointment has no serviceType column
                    a.getStatus() == null ? "" : a.getStatus().name(),
                    a.getJobCardId(),
                    a.getCustomerName() == null ? "" : a.getCustomerName(),
                    "")); // ServiceAppointment has no bike reference in the MVP model
        }
        return list;
    }

    private List<DashboardDtos.PurchaseRow> toPurchaseRows(List<PurchaseOrder> purchases) {
        List<DashboardDtos.PurchaseRow> list = new ArrayList<>();
        for (PurchaseOrder p : purchases) {
            String supplierName = p.getSupplier() == null ? "" : p.getSupplier().getName();
            list.add(new DashboardDtos.PurchaseRow(
                    p.getId(),
                    p.getPoNo(),
                    p.getPoDate(),
                    p.getStatus(),
                    purchasePaymentStatus(p),
                    p.getGrandTotal() == null ? BigDecimal.ZERO : p.getGrandTotal(),
                    supplierName));
        }
        return list;
    }

    private List<DashboardDtos.OutstandingRow> toOutstandingRows(List<Sale> sales, Map<UUID, String> names) {
        List<DashboardDtos.OutstandingRow> list = new ArrayList<>();
        for (Sale s : sales) {
            BigDecimal balance = nz(s.getGrandTotal()).subtract(nz(s.getPaidAmount()));
            list.add(new DashboardDtos.OutstandingRow(
                    s.getId(), s.getInvoiceNo(),
                    names.getOrDefault(s.getCustomerId(), ""),
                    balance, effectiveDate(s)));
        }
        return list;
    }

    private List<DashboardDtos.MonthTotal> groupMoneyByMonth(List<Object[]> rows, int months, ZoneId tz) {
        LinkedHashMap<String, BigDecimal> buckets = new LinkedHashMap<String, BigDecimal>();
        YearMonth start = YearMonth.now(tz).minusMonths(months - 1);
        for (int i = 0; i < months; i++) {
            buckets.put(monthKey(start.plusMonths(i)), BigDecimal.ZERO);
        }
        for (Object[] row : rows) {
            Instant effective = row[0] != null ? (Instant) row[0] : (Instant) row[1];
            if (effective == null) continue;
            String key = monthKey(YearMonth.from(LocalDate.ofInstant(effective, tz)));
            buckets.put(key, buckets.getOrDefault(key, BigDecimal.ZERO).add(toMoney(row[2])));
        }
        List<DashboardDtos.MonthTotal> list = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : buckets.entrySet()) {
            list.add(new DashboardDtos.MonthTotal(e.getKey(), e.getValue()));
        }
        return list;
    }

    private List<DashboardDtos.MonthCount> groupJobCountsByMonth(List<Object[]> rows, int months, ZoneId tz) {
        LinkedHashMap<String, Long> buckets = new LinkedHashMap<String, Long>();
        YearMonth start = YearMonth.now(tz).minusMonths(months - 1);
        for (int i = 0; i < months; i++) {
            buckets.put(monthKey(start.plusMonths(i)), 0L);
        }
        for (Object[] row : rows) {
            Instant createdAt = (Instant) row[0];
            if (createdAt == null) continue;
            String key = monthKey(YearMonth.from(LocalDate.ofInstant(createdAt, tz)));
            buckets.put(key, buckets.getOrDefault(key, 0L) + 1L);
        }
        List<DashboardDtos.MonthCount> list = new ArrayList<>();
        for (Map.Entry<String, Long> e : buckets.entrySet()) {
            list.add(new DashboardDtos.MonthCount(e.getKey(), e.getValue()));
        }
        return list;
    }

    private List<DashboardDtos.CategoryTotal> groupSalesByCategory(List<Object[]> itemRows) {
        LinkedHashMap<String, BigDecimal> totals = new LinkedHashMap<String, BigDecimal>();
        for (Object[] row : itemRows) {
            String category;
            if (row[0] != null) {
                category = "MOTORCYCLE";
            } else if (row[1] != null) {
                category = categoryOf((InventoryItemType) row[1]);
            } else {
                category = "MIXED";
            }
            totals.put(category, totals.getOrDefault(category, BigDecimal.ZERO).add(toMoney(row[4])));
        }
        List<DashboardDtos.CategoryTotal> list = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> e : totals.entrySet()) {
            list.add(new DashboardDtos.CategoryTotal(e.getKey(), e.getValue()));
        }
        return list;
    }

    private List<DashboardDtos.TopProduct> groupTopProducts(List<Object[]> itemRows, int limit) {
        LinkedHashMap<String, long[]> qtyByName = new LinkedHashMap<String, long[]>();
        Map<String, BigDecimal> revenueByName = new HashMap<String, BigDecimal>();
        for (Object[] row : itemRows) {
            String name = row[2] == null ? "Unknown item" : (String) row[2];
            long qty = row[3] == null ? 0 : ((Number) row[3]).longValue();
            long[] agg = qtyByName.get(name);
            if (agg == null) {
                qtyByName.put(name, new long[]{qty});
                revenueByName.put(name, toMoney(row[4]));
            } else {
                agg[0] += qty;
                revenueByName.put(name, revenueByName.get(name).add(toMoney(row[4])));
            }
        }
        List<DashboardDtos.TopProduct> list = new ArrayList<>();
        for (Map.Entry<String, long[]> e : qtyByName.entrySet()) {
            list.add(new DashboardDtos.TopProduct(e.getKey(), e.getValue()[0], revenueByName.get(e.getKey())));
        }
        list.sort((a, b) -> b.revenue().compareTo(a.revenue()));
        return list.size() > limit ? new ArrayList<>(list.subList(0, limit)) : list;
    }

    // ------------------------------------------------------------- scalars

    private String categoryOf(InventoryItemType type) {
        if (type == InventoryItemType.SPARE_PART) return "PARTS";
        if (type == InventoryItemType.ACCESSORY) return "ACCESSORIES";
        return "MIXED";
    }

    /** Frontend shim: Service dashboard filters receipts on "PURCHASE_IN". */
    private String displayMovementType(StockMovementType type) {
        if (type == StockMovementType.RECEIVE) return "PURCHASE_IN";
        return type == null ? "" : type.name();
    }

    private Instant effectiveDate(Sale s) {
        return s.getInvoicedAt() != null ? s.getInvoicedAt() : s.getCreatedAt();
    }

    private String paymentStatusOf(Sale s) {
        if (s.getStatus() == SaleStatus.PAID) return "PAID";
        if (s.getStatus() == SaleStatus.PARTIAL) return "PARTIAL";
        BigDecimal paid = nz(s.getPaidAmount());
        BigDecimal total = nz(s.getGrandTotal());
        if (paid.compareTo(total) >= 0 && total.signum() > 0) return "PAID";
        if (paid.signum() > 0) return "PARTIAL";
        return "UNPAID";
    }

    private String purchasePaymentStatus(PurchaseOrder p) {
        BigDecimal paid = nz(p.getPaidAmount());
        BigDecimal total = nz(p.getGrandTotal());
        if (total.signum() > 0 && paid.compareTo(total) >= 0) return "PAID";
        if (paid.signum() > 0) return "PARTIAL";
        return "UNPAID";
    }

    private String bikeLabel(JobCard j) {
        StringBuilder sb = new StringBuilder();
        if (j.getMotorcycle().getVariant().getModel().getBrand() != null) sb.append(j.getMotorcycle().getVariant().getModel().getBrand());
        if (j.getMotorcycle().getVariant().getModel() != null) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(j.getMotorcycle().getVariant().getModel());
        }
        if (j.getMotorcycle().getRegNo() != null && !j.getMotorcycle().getRegNo().isBlank()) {
            sb.append(" (").append(j.getMotorcycle().getRegNo()).append(')');
        }
        return sb.toString();
    }

    private String monthKey(YearMonth ym) {
        return String.format("%04d-%02d", ym.getYear(), ym.getMonthValue());
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** JPQL aggregates come back as BigDecimal / Long / Integer depending on the expression. */
    private BigDecimal toMoney(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal) return (BigDecimal) o;
        if (o instanceof Number) return BigDecimal.valueOf(((Number) o).longValue());
        return BigDecimal.ZERO;
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number) return ((Number) o).longValue();
        return 0L;
    }
}
