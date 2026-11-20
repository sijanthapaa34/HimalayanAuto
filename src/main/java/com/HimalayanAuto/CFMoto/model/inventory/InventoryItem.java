package com.HimalayanAuto.CFMoto.model.inventory;


import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

/**
 * Unified inventory item for BOTH spare parts AND accessories.
 *
 * Design decision: one table for both types because:
 *   - Stock management logic is identical (qty_on_hand, min/max, movements)
 *   - Sale line items reference one table (simpler SaleItem)
 *   - Reporting across "all inventory" is one query
 *   - The `type` field (SPARE_PART vs ACCESSORY) drives UI grouping and filtering
 *
 * Type-specific attributes (size, color, compatible_models) are stored in
 * the `attributes` JSONB column, keeping the schema flexible without
 * requiring a table per item type.
 *
 * ---- PRICING MODEL ----
 *
 * costPrice     — The REAL cost paid to the supplier. Set when stock is received
 *                 (via PurchaseOrder GRN or direct receive). Staff-entered.
 *                 Audit-logged. NEVER exposed to public API.
 *
 * sellingPrice  — The retail price shown to customers. Editable by staff
 *                 (SALESPERSON, INVENTORY_MANAGER) and admin (MANAGER, OWNER).
 *                 Audit-logged. May be overridden per-sale via SaleItem.unit_price.
 *
 * minPrice      — Floor price below which discounts are not allowed.
 *                 Set by MANAGER/OWNER. Prevents below-cost selling.
 *
 * Discount at sale time is captured on SaleItem.lineDiscount (not here).
 *
 * ---- STOCK MODEL ----
 *
 * qtyOnHand   — Current quantity in store. DERIVED CACHE.
 *               Authoritative source = SUM(stock_movements.qty_delta) for this item.
 *               A nightly rebuild job recomputes this from movements to fix drift.
 *
 * minStock    — Reorder threshold. When qty_on_hand <= min_stock, a reorder
 *               suggestion appears on the dashboard. Does NOT auto-create a PO.
 *
 * maxStock    — Optimal ceiling. Used by the reorder suggestion to compute
 *               suggested order quantity = max_stock - qty_on_hand.
 */
@Entity
@Table(name = "inventory_items", uniqueConstraints = {
        @UniqueConstraint(name = "uk_inv_items_sku", columnNames = "sku"),
        @UniqueConstraint(name = "uk_inv_items_barcode", columnNames = "barcode")
})
@Getter
@Setter
public class InventoryItem extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 15)
    private InventoryItemType itemType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private InventoryItemCategory category;

    @Column(nullable = false, unique = true, length = 48)
    private String sku;

    @Column(unique = true, length = 48)
    private String barcode;

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @Column(name = "manufacturer_part_no", length = 60)
    private String manufacturerPartNo;

    @Column(name = "cost_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "selling_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "min_price", precision = 14, scale = 2)
    private BigDecimal minPrice;

    @Column(name = "qty_on_hand", nullable = false)
    private Integer qtyOnHand = 0;

    @Column(name = "min_stock", nullable = false)
    private Integer minStock = 0;

    @Column(name = "max_stock")
    private Integer maxStock;

    @Column(length = 40)
    private String location;

    @Column(name = "secondary_location", length = 40)
    private String secondaryLocation;

    @Column(name = "warranty_months")
    private Integer warrantyMonths;

    @Column(name = "image_url", length = 255)
    private String imageUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private String attributes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_supplier_id")
    private Supplier defaultSupplier;
}