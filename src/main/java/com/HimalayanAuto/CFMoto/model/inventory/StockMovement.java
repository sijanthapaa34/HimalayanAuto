package com.HimalayanAuto.CFMoto.model.inventory;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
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

import java.util.UUID;

/**
 * Immutable stock movement record. EVERY change to qty_on_hand gets a row here.
 *
 * qty_on_hand on InventoryItem is a DERIVED CACHE. The authoritative stock
 * level = SUM(stock_movements.qty_delta WHERE item_id = X).
 *
 * Rules:
 *   - Rows are APPEND-ONLY. No UPDATE, no DELETE (enforced via DB grants).
 *   - Each movement references a source document (PO, sale, job card, manual).
 *   - The user_id records who made the change (accountability).
 *   - A nightly rebuild job recomputes qty_on_hand from movements to fix drift.
 *
 * ---- AUTO-STOCK-UPDATE FLOW ----
 *
 * When a Sale is finalized (status → INVOICED or PAID):
 *   SaleService iterates SaleItems:
 *     - If sale_item.inventory_item_id is set → create StockMovement(type=SALE, delta=-qty, ref=sale_id)
 *     - If sale_item.motorcycle_id is set → Motorcycle.status = SOLD (no StockMovement; motorcycles are unit-tracked)
 *
 * When a JobCard consumes a part:
 *   JobCardService creates StockMovement(type=ISSUE, delta=-qty, ref=job_card_id)
 *
 * When goods are received against a PO:
 *   PurchaseOrderService creates StockMovement(type=RECEIVE, delta=+qty, ref=po_id)
 *   AND sets InventoryItem.costPrice = the real cost from the PO line.
 */
@Entity
@Table(name = "stock_movements")
@Getter
@Setter
public class StockMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private InventoryItem item;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 15)
    private StockMovementType movementType;

    /** Signed quantity delta. Positive for inbound, negative for outbound. */
    @Column(nullable = false)
    private Integer qtyDelta;

    /** Resulting qty_on_hand after this movement (snapshot for audit). */
    @Column(name = "qty_after", nullable = false)
    private Integer qtyAfter;

    /** Source document type: 'PURCHASE_ORDER', 'SALE', 'JOB_CARD', 'MANUAL', 'STOCKTAKE'. */
    @Column(name = "ref_type", length = 20)
    private String refType;

    /** Source document ID (PO id, sale id, job card id, etc.). */
    @Column(name = "ref_id", columnDefinition = "UUID")
    private UUID refId;

    /** Human-readable reference for display: 'PO-2026-0089', 'INV-CFM-PKH-2026-0001', 'JC-2026-0042'. */
    @Column(name = "ref_display", length = 30)
    private String refDisplay;

    /** Staff who recorded the movement. */
    @Column(name = "user_id", columnDefinition = "UUID")
    private UUID userId;

    /** For TRANSFER: from location. For ADJUST: reason. For DAMAGE: cause. */
    @Column(length = 200)
    private String reason;

    /** For TRANSFER: to location. */
    @Column(name = "to_location", length = 40)
    private String toLocation;

    /**
     * Unit cost at the time of this movement (for valuation).
     * For RECEIVE: the cost from the PO.
     * For ISSUE/SALE: the current cost_price (FIFO accounting).
     * Nullable for TRANSFER (no value change).
     */
    @Column(name = "unit_cost", precision = 14, scale = 2)
    private java.math.BigDecimal unitCost;
}
