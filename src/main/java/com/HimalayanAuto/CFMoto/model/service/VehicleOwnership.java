package com.HimalayanAuto.CFMoto.model.service;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Ownership history for a motorcycle unit (who owned it, when, on which plate).
 *
 * Why: Motorcycle.customerId only holds the CURRENT owner. Nepali bikes
 * change hands (resale) and get re-registered (plate number changes), and
 * the showroom needs the full chain for:
 *  - service history lookup ("which service visits belong to this bike?")
 *  - resale / buy-back valuation
 *  - blue-book and ownership-transfer paperwork (nalisha / sarjin forms)
 *
 * Rules:
 *  - APPEND-ONLY. A new owner never overwrites an old row; the previous
 *    row gets its ownerTo closed instead.
 *  - The current owner is the row with ownerTo = NULL. Motorcycle.customerId
 *    is a hot cache of exactly that row (kept in sync by the service layer).
 *  - ownerSequence starts at 1 (first owner) and increments per change.
 *  - A re-registration (same owner, new plate) is recorded as a new row
 *    with the same customer and sequence + 1 — the plate history matters
 *    for transfer paperwork.
 */
@Entity
@Table(name = "vehicle_ownerships", indexes = {
    @Index(name = "idx_vehicle_ownerships_motorcycle", columnList = "motorcycle_id"),
    @Index(name = "idx_vehicle_ownerships_customer", columnList = "customer_id"),
    @Index(name = "idx_vehicle_ownerships_reg", columnList = "reg_number")
})
@Getter
@Setter
public class VehicleOwnership extends BaseEntity {

    /** The unit whose ownership is recorded. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motorcycle_id", nullable = false)
    private Motorcycle motorcycle;

    /** Owner (current or historical). */
    @Column(name = "customer_id", nullable = false, columnDefinition = "UUID")
    private UUID customerId;

    /** Denormalized owner name (history survives customer merge/rename). */
    @Column(name = "owner_name", length = 100)
    private String ownerName;

    /** Registration plate while this owner held the bike ('GA 2 PA 1234'). */
    @Column(name = "reg_number", length = 20)
    private String regNumber;

    /** 1 = first owner, 2 = second owner, ... (increments on every transfer). */
    @Column(name = "owner_sequence", nullable = false)
    private Integer ownerSequence = 1;

    /** Ownership start (sale/purchase date). */
    @Column(name = "owner_from", nullable = false)
    private LocalDate ownerFrom;

    /** Ownership end (resale/transfer date). NULL = current owner. */
    @Column(name = "owner_to")
    private LocalDate ownerTo;

    /** Transfer notes: 'resale', 'inheritance', 're-registration', etc. */
    @Column(length = 200)
    private String notes;
}
