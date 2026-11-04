package com.HimalayanAuto.CFMoto.model.operations;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.DailyLogAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Daily Activity Log — the admin's "what happened today" feed.
 *
 * Every significant dealership event emits a row here. This gives the admin
 * dashboard a single chronological feed without joining 8+ tables.
 *
 * This is a DENORMALIZED view — the authoritative data lives in the source
 * tables (sales, payments, stock_movements, job_cards, etc.). This log
 * exists purely for fast admin queries.
 *
 * Example entries:
 *   2026-11-03 10:15  SALE_CREATED         "Sale CFM-PKH-2026-0001 created for Ram Sharma"
 *   2026-11-03 10:15  MOTORCYCLE_SOLD      "450MT (CFM-PKH-2026-0142) sold to Ram Sharma"
 *   2026-11-03 10:16  INVENTORY_SOLD       "1x Full-face Helmet LS2 (HELMET-LS2-FF800-BLK-L) sold"
 *   2026-11-03 10:16  PAYMENT_RECEIVED     "NPR 50,000 received via bank transfer from Ram Sharma"
 *   2026-11-03 11:30  JOB_CARD_CREATED     "Job card JC-2026-0042 created for Honda CB350 (Hari Gurung)"
 *   2026-11-03 14:00  INVENTORY_RECEIVED   "10x Brake Pad Front received from Supplier X (PO-2026-0089)"
 *   2026-11-03 15:00  TEST_RIDE_COMPLETED  "Test ride completed: 250NK for Sita Thapa"
 *
 * The `logDate` column (date only, no time) enables fast "show me today"
 * queries via a partial index.
 */
@Entity
@Table(
    name = "daily_activity_logs",
    indexes = {
        @Index(name = "idx_daily_log_date", columnList = "log_date"),
        @Index(name = "idx_daily_log_action_date", columnList = "action, log_date"),
        @Index(name = "idx_daily_log_user", columnList = "user_id, log_date")
    }
)
@Getter
@Setter
public class DailyActivityLog extends BaseEntity {

    /** Date-only (no time) for fast daily grouping queries. */
    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    /** Full timestamp of the event. */
    @Column(name = "occurred_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DailyLogAction action;

    /** Entity type the action relates to: 'Sale', 'Motorcycle', 'InventoryItem', 'JobCard', etc. */
    @Column(name = "entity_type", length = 40)
    private String entityType;

    @Column(name = "entity_id", columnDefinition = "UUID")
    private UUID entityId;

    /** Human-readable summary for the feed display. */
    @Column(nullable = false, length = 500)
    private String summary;

    /** Optional: monetary amount involved (sale total, payment amount, etc.). */
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;

    /** Optional: customer name (denormalized for fast display). */
    @Column(name = "customer_name", length = 100)
    private String customerName;

    /** Optional: invoice/JC/PO reference number (denormalized). */
    @Column(name = "reference_no", length = 30)
    private String referenceNo;

    /** Staff who triggered the action. */
    @Column(name = "user_id", columnDefinition = "UUID")
    private UUID userId;

    @Column(name = "user_name", length = 100)
    private String userName;

    /** Optional: JSONB with additional context (item details, payment method, etc.). */
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String details;
}
