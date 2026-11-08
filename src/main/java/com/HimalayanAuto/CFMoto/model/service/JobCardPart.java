package com.HimalayanAuto.CFMoto.model.service;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;


/**
 * A spare part or accessory consumed against a service job card.
 *
 * Lines are added by the technician/service advisor while the job is
 * IN_PROGRESS. Each line pairs with exactly one StockMovement when stock
 * is deducted:
 *
 *   JobCardPart created            → stockDeducted = false (billable amount reserved)
 *   stock confirmed deducted       → stockDeducted = true  AND
 *                                    StockMovement(type=ISSUE, delta=-qty,
 *                                                  refType='JOB_CARD', refId=jobCardId)
 *                                    AND InventoryItem.qtyOnHand -= qty
 *
 * stockDeducted is a FLAG, not a cache: it records that the movement was
 * emitted, so a line can never be deducted twice. The authoritative stock
 * trail is always stock_movements (append-only).
 *
 * PRICING (mirrors SaleItem):
 *   unitPrice  defaults to InventoryItem.sellingPrice; staff may override
 *              within min-price rules (never below cost for billed parts).
 *   lineTotal  = qty * unitPrice
 *   Warranty parts (isWarrantyPart = true) stay on the card for history but
 *   are EXCLUDED from JobCard.partsTotal and from the generated invoice.
 *
 * Denormalized fields (description, partNo) keep the printed job sheet and
 * the service history intact even if the item is later renamed or retired.
 */
@Entity
@Table(name = "job_card_parts")
@Getter
@Setter
public class JobCardPart extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_card_id", nullable = false)
    private JobCard jobCard;

    /** Consumed item from inventory. NULL for externally sourced parts (rare). */
    @Column(name = "inventory_item_id", columnDefinition = "UUID")
    private UUID inventoryItemId;

    /** Convenience link to InventoryItem (nullable; for JPA queries). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_item_id", insertable = false, updatable = false)
    private InventoryItem inventoryItem;

    /** Denormalized manufacturer part no (for printed job sheet / re-order history). */
    @Column(name = "part_no", length = 60)
    private String partNo;

    /** Display name (denormalized — survives item rename/delete). */
    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false)
    private Integer qty = 1;

    /** Price charged per unit (defaults to InventoryItem.sellingPrice). */
    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    /** qty * unitPrice. */
    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    /**
     * True once the StockMovement(type=ISSUE) for this line has been created
     * and qtyOnHand decremented. Guarantees one deduction per line.
     */
    @Column(name = "stock_deducted", nullable = false)
    private Boolean stockDeducted = false;

    /**
     * True when the part is supplied under warranty: excluded from
     * JobCard.partsTotal and from the invoice, still deducted from stock.
     */
    @Column(name = "is_warranty_part", nullable = false)
    private Boolean isWarrantyPart = false;

    /** Staff who added this line (accountability). */
    @Column(name = "added_by", columnDefinition = "UUID")
    private UUID addedBy;
}
