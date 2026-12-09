package com.HimalayanAuto.CFMoto.model.inventory;

import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryCategory;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.InventorySubcategory;
import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;


import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 40)
    private InventoryCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "subcategory", length = 40)
    private InventorySubcategory subcategory;

    @Column(nullable = false, unique = true, length = 48)
    private String sku;

    @Column(unique = true, length = 48)
    private String barcode;

    @Column(nullable = false, length = 200)
    private String name;
    @Column(name = "size", length = 30)
    private String size;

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

    // ─── Website Management (staff-curated public product content) ─────────
    //
    // Public website surface for accessories / spare parts. costPrice,
    // minPrice, supplier and stock location are STAFF-ONLY and are never
    // mapped into the public DTOs (see dto/website/WebsiteDtos).

    /** Starred products appear in the homepage 'Featured gear & parts' slideshow. */
    @Column(name = "is_featured", nullable = false)
    private Boolean isFeatured = false;

    /**
     * Website price override; NULL → the public site shows sellingPrice.
     * When lower than sellingPrice the site derives and shows the % saved.
     */
    @Column(name = "public_price", precision = 14, scale = 2)
    private BigDecimal publicPrice;

    /** Website photo gallery — first photo is the cover. JSON array of URL strings. */
    @Column(name = "website_images", columnDefinition = "TEXT")
    private String websiteImages;
}