package com.HimalayanAuto.CFMoto.model.inventory;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A customer hold on a specific motorcycle unit, against a refundable deposit.
 *
 * Default expiry: 72 hours from creation. After expiry, a scheduled job
 * releases the reservation and returns the motorcycle to AVAILABLE.
 *
 * Reservations do NOT block other staff from viewing the motorcycle, but
 * the public website shows 'Reserved' badge and disables the inquiry CTA.
 */
@Entity
@Table(name = "reservations")
@Getter
@Setter
public class Reservation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motorcycle_id", nullable = false)
    private Motorcycle motorcycle;

    @Column(name = "customer_id", nullable = false, columnDefinition = "UUID")
    private UUID customerId;

    @Column(name = "salesperson_id", columnDefinition = "UUID")
    private UUID salespersonId;

    @Column(nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant expiresAt;

    /** Deposit amount in NPR. Default 0 if no deposit required. */
    @Column(precision = 14, scale = 2)
    private BigDecimal depositAmount;

    /** CASH, BANK_TRANSFER, ESEWA, etc. */
    @Column(name = "deposit_method", length = 30)
    private String depositMethod;

    @Column(name = "deposit_reference", length = 60)
    private String depositReference;

    /** ACTIVE, EXPIRED, RELEASED, CONVERTED_TO_SALE. */
    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "released_at", columnDefinition = "TIMESTAMPTZ")
    private Instant releasedAt;

    @Column(name = "released_reason", length = 200)
    private String releasedReason;
}
