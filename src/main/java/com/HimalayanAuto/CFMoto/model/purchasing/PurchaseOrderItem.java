package com.HimalayanAuto.CFMoto.model.purchasing;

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

/**
 * Line item on a Purchase Order.
 *
 * One of inventoryItemId OR isMotorcycle must be set:
 *   - inventoryItemId → ordering parts/accessories (quantity-tracked)
 *   - isMotorcycle=true → ordering motorcycle units (unit-tracked; created on GRN)
 *
 * The unitCost here is the REAL cost from the supplier. On goods receipt,
 * this value updates InventoryItem.costPrice (the system's source of truth
 * for cost).
 */
@Entity
@Table(name = "purchase_order_items")
@Getter
@Setter
public class PurchaseOrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "po_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    /** Set if ordering an existing inventory item (part/accessory). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_item_id")
    private InventoryItem inventoryItem;

    /** Set if ordering motorcycle units (placeholder; units created on GRN). */
    @Column(name = "is_motorcycle", nullable = false)
    private Boolean isMotorcycle = false;

    /** For motorcycle orders: which variant. For parts: denormalized name. */
    @Column(name = "variant_id", columnDefinition = "UUID")
    private java.util.UUID variantId;

    /** Display name (denormalized for PO history). */
    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false)
    private Integer qty = 1;

    /** Quantity received so far (partial receipts supported). */
    @Column(name = "qty_received", nullable = false)
    private Integer qtyReceived = 0;

    /**
     * REAL unit cost from supplier. Staff-entered when creating the PO line.
     * On goods receipt, this becomes InventoryItem.costPrice.
     */
    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitCost;

    /** Line total = qty * unit_cost. */
    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    /** Optional: supplier's part number for cross-reference. */
    @Column(name = "supplier_part_no", length = 60)
    private String supplierPartNo;
}
