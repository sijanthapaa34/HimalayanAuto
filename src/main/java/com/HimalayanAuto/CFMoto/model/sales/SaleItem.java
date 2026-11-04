package com.HimalayanAuto.CFMoto.model.sales;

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
 * Line item on a sale. Can be a motorcycle, an accessory, or a spare part.
 *
 * Exactly ONE of the following must be set (never both, never neither):
 *   - motorcycleId     — selling a motorcycle unit (unit-tracked)
 *   - inventoryItemId  — selling an accessory or spare part (quantity-tracked)
 *
 * When a sale is finalized (status → INVOICED or PAID):
 *   - If motorcycleId is set → Motorcycle.status = SOLD (no stock movement; unit-tracked)
 *   - If inventoryItemId is set → StockMovement(type=SALE, delta=-qty) created
 *                                 InventoryItem.qtyOnHand decremented
 *
 * PRICING & DISCOUNT:
 *   - unitPrice    — the selling price charged to the customer. Defaults to
 *                    InventoryItem.sellingPrice or Motorcycle.sellPrice, but
 *                    staff may override per-sale (e.g., festive discount).
 *   - lineDiscount — flat discount on this line (NPR). Allows per-item
 *                    discounts without changing the catalog price.
 *   - lineTotal    = qty * unitPrice - lineDiscount
 *
 * The unitPrice CANNOT go below InventoryItem.minPrice (DB CHECK constraint
 * prevents below-cost selling). The service layer enforces this for
 * motorcycles too (Motorcycle.sellPrice is the floor).
 *
 * The original cost (InventoryItem.costPrice or Motorcycle.purchasePrice) is
 * NOT stored here — it's captured in the StockMovement for inventory items
 * (for FIFO accounting) and in the Motorcycle entity for units.
 */
@Entity
@Table(name = "sale_items")
@Getter
@Setter
public class SaleItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    /** Set if this line item is a motorcycle unit. */
    @Column(name = "motorcycle_id", columnDefinition = "UUID")
    private UUID motorcycleId;

    /** Set if this line item is an accessory or spare part. */
    @Column(name = "inventory_item_id", columnDefinition = "UUID")
    private UUID inventoryItemId;

    /** Convenience link to InventoryItem (nullable; for JPA queries). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_item_id", insertable = false, updatable = false)
    private InventoryItem inventoryItem;

    /** Display name (denormalized for invoice history — survives item rename/delete). */
    @Column(nullable = false, length = 200)
    private String description;

    /** Denormalized SKU (for invoice history). */
    @Column(name = "item_sku", length = 48)
    private String itemSku;

    @Column(nullable = false)
    private Integer qty = 1;

    /** Selling price charged to customer (per unit). Staff may override within discount rules. */
    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    /** Flat discount on this line (NPR). Allows per-item discounts. */
    @Column(name = "line_discount", precision = 14, scale = 2)
    private BigDecimal lineDiscount = BigDecimal.ZERO;

    /** qty * unitPrice - lineDiscount. */
    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    /** Staff who added this line (for salesperson attribution on mixed sales). */
    @Column(name = "added_by", columnDefinition = "UUID")
    private UUID addedBy;
}
