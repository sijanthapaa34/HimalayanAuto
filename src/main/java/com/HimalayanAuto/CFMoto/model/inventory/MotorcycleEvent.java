package com.HimalayanAuto.CFMoto.model.inventory;

import com.HimalayanAuto.CFMoto.common.BaseEntity;
import com.HimalayanAuto.CFMoto.common.enums.MotorcycleStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable lifecycle event for a motorcycle.
 *
 * Authoritative audit trail. The Motorcycle.status field is a derived cache
 * that can be rebuilt from these events. Each transition emits a row here.
 *
 * Rules:
 *  - Rows are APPEND-ONLY. No UPDATE, no DELETE — enforced via DB grants.
 *  - For financial events (SOLD, DELIVERED, WRITTEN_OFF), the `payload`
 *    captures the sale_id, invoice_no, and other irreversible references.
 *  - The user_id records who triggered the transition (accountability).
 */
@Entity
@Table(name = "motorcycle_events")
@Getter
@Setter
public class MotorcycleEvent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motorcycle_id", nullable = false)
    private Motorcycle motorcycle;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private MotorcycleStatus eventType;

    /** Optional reference to the new status (usually equals eventType). */
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 20)
    private MotorcycleStatus toStatus;

    @Column(nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant occurredAt;

    @Column(name = "user_id", columnDefinition = "UUID")
    private UUID userId;

    /** JSONB. Example for SOLD: {"sale_id": "...", "invoice_no": "CFM-PKH-2026-0001"}. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String payload;

    @Column(length = 500)
    private String reason;  // Required for DAMAGED, RETURNED, WRITTEN_OFF
}
