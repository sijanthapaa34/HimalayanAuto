package com.HimalayanAuto.CFMoto.model.purchasing;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.PurchaseStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    @Column(name = "total_qty_ordered", nullable = false)
    private Integer totalQtyOrdered = 0;

    @Column(name = "total_qty_received", nullable = false)
    private Integer totalQtyReceived = 0;

    /** Staff who created the PO. */
    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    /** Staff who approved (MANAGER or OWNER). Required to move to APPROVED. */
    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "po_date", nullable = false)
    private Instant poDate;

    @Column(name = "expected_delivery")
    private Instant expectedDelivery;

    /** DRAFT, SUBMITTED, APPROVED, ORDERED, PARTIAL_RECEIVED, RECEIVED, CLOSED, CANCELLED. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PurchaseStatus status;

    @Column(name = "invoice_no", length = 100)
    private String invoiceNo;

    /** Sum of all line totals (before tax). */
    @Column(name = "subtotal", nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    /** Tax amount (e.g., 13% VAT on purchases). */
    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    /** Shipping/freight cost. */
    @Column(name = "shipping_cost", precision = 14, scale = 2)
    private BigDecimal shippingCost = BigDecimal.ZERO;

    /** Grand total = subtotal + tax_amount + shipping_cost. */
    @Column(name = "grand_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal grandTotal = BigDecimal.ZERO;

    /** Amount already paid to supplier against this PO. */
    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "ordered_at")
    private Instant orderedAt;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseOrderItem> items = new ArrayList<>();

    public int totalQtyOrdered()  { return items.stream().mapToInt(PurchaseOrderItem::getQty).sum(); }
    public int totalQtyReceived() { return items.stream().mapToInt(PurchaseOrderItem::getQtyReceived).sum(); }

    // in PurchaseOrder
    public void recalcReceiveStatus() {
        if (totalQtyReceived == 0) return;                 // nothing arrived yet, leave status
        if (totalQtyReceived >= totalQtyOrdered) {
            this.status = PurchaseStatus.RECEIVED;
            if (receivedAt == null) this.receivedAt = Instant.now();
        } else {
            this.status = PurchaseStatus.PARTIAL_RECEIVED;
        }
    }
}