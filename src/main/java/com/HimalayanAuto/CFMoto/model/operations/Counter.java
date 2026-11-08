package com.HimalayanAuto.CFMoto.model.operations;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Monotonic document-number counter (invoice / job card / PO / appointment).
 *
 * Document numbers must be gap-tolerant but NEVER repeat and NEVER go
 * backwards. Sequences live in this table instead of DB SEQUENCE objects
 * so numbering format, per-year reset and prefix are all app-controlled.
 *
 * One row per (document type, year). Row is created lazily on first use
 * of the year. Example rows:
 *
 *   counter_key                prefix      current_number  →  next doc no
 *   sale_invoice_2026          CFM-PKH     42              →  CFM-PKH-2026-0043
 *   job_card_2026              JC          41              →  JC-2026-0042
 *   purchase_order_2026        PO          88              →  PO-2026-0089
 *   service_appointment_2026   SA          0               →  SA-2026-0001
 *
 * ALLOCATION (atomic; choose per deployment):
 *   UPDATE counters SET current_number = current_number + 1,
 *                       last_used_at = now()
 *    WHERE counter_key = :key
 *  RETURNING current_number, prefix, pad_width;
 * (or SELECT ... FOR UPDATE inside the issuing transaction).
 * Because allocation is transactional, rolled-back transactions leave gaps —
 * that is fine: numbers must never REPEAT, gaps are acceptable.
 *
 * Year rollover: at first issue of a new year the key '..._<newyear>' does
 * not exist; the service layer inserts it with current_number = 0.
 */
@Entity
@Table(name = "counters", uniqueConstraints = {
    @UniqueConstraint(name = "uk_counters_key", columnNames = "counter_key")
}, indexes = {
    @Index(name = "idx_counters_last_used", columnList = "last_used_at")
})
@Getter
@Setter
public class Counter extends BaseEntity {

    /** 'sale_invoice_2026', 'job_card_2026', 'purchase_order_2026', 'service_appointment_2026'. */
    @Column(name = "counter_key", nullable = false, unique = true, length = 60)
    private String counterKey;

    /** Text before the year segment: 'CFM-PKH', 'JC', 'PO', 'SA'. */
    @Column(length = 30)
    private String prefix;

    /** Last issued number. Next document = current_number + 1. */
    @Column(name = "current_number", nullable = false)
    private Long currentNumber = 0L;

    /** Zero-padding width of the number segment (4 → '0042'). */
    @Column(name = "pad_width", nullable = false)
    private Integer padWidth = 4;

    /** When this counter last issued a number (housekeeping / stale-year audit). */
    @Column(name = "last_used_at", columnDefinition = "TIMESTAMPTZ")
    private Instant lastUsedAt;

    /** Optional admin-facing label: 'Sale invoice numbers (per year)'. */
    @Column(length = 200)
    private String description;
}
