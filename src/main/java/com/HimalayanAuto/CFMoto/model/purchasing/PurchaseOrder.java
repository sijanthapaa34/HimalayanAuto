package com.HimalayanAuto.CFMoto.model.purchasing;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Purchase Order to a supplier. Can order:
 *   - Inventory items (parts + accessories) → via PurchaseOrderItem
 *   - Motorcycles → via PurchaseOrderItem (motorcycle_id references a placeholder; units are created on GRN)
 *
 * Lifecycle:
 *   DRAFT → SUBMITTED → APPROVED → ORDERED → PARTIAL_RECEIVED → RECEIVED → CLOSED
 *   or → CANCELLED at any pre-ORDERED stage
 *
 * When goods arrive (GRN = Goods Received Note):
 *   1. PurchaseOrderItem.qtyReceived is updated
 *   2. StockMovement(type=RECEIVE) is created for each item
 *   3. InventoryItem.costPrice is updated to the PO line's unitCost (the REAL cost)
 *   4. InventoryItem.qtyOnHand is incremented
 *   5. Supplier.balanceNpr is incremented by the PO total
 */
@Entity
@Table(name = "purchase_orders", uniqueConstraints = {
    @UniqueConstraint(name = "uk_pos_po_no", columnNames = "po_no")
})
@Getter
@Setter
public class PurchaseOrder extends BaseEntity {

    /** Human-readable: 'PO-2026-0089'. */
    @Column(name = "po_no", nullable = false, unique = true, length = 20)
    private String poNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    /** Staff who created the PO. */
    @Column(name = "created_by", nullable = false, columnDefinition = "UUID")
    private UUID createdBy;

    /** Staff who approved (MANAGER or OWNER). Required to move to APPROVED. */
    @Column(name = "approved_by", columnDefinition = "UUID")
    private UUID approvedBy;

    @Column(name = "po_date", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant poDate;

    @Column(name = "expected_delivery", columnDefinition = "TIMESTAMPTZ")
    private Instant expectedDelivery;

    /** DRAFT, SUBMITTED, APPROVED, ORDERED, PARTIAL_RECEIVED, RECEIVED, CLOSED, CANCELLED. */
    @Column(nullable = false, length = 20)
    private String status = "DRAFT";

    /** Sum of all line totals (before tax). */
    @Column(name = "subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    /** Tax amount (e.g., 13% VAT on purchases). */
    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    /** Shipping/freight cost. */
    @Column(name = "shipping_cost", precision = 14, scale = 2)
    private BigDecimal shippingCost = BigDecimal.ZERO;

    /** Grand total = subtotal + tax_amount + shipping_cost. */
    @Column(name = "grand_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal grandTotal = BigDecimal.ZERO;

    /** Amount already paid to supplier against this PO. */
    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "ordered_at", columnDefinition = "TIMESTAMPTZ")
    private Instant orderedAt;

    @Column(name = "received_at", columnDefinition = "TIMESTAMPTZ")
    private Instant receivedAt;

    @Column(name = "closed_at", columnDefinition = "TIMESTAMPTZ")
    private Instant closedAt;

    @Column(columnDefinition = "TEXT")
    private String notes;
}
