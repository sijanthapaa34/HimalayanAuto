package com.HimalayanAuto.CFMoto.model.inventory;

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

/**
 * Category for grouping inventory items in the catalog and on the public website.
 *
 * Examples:
 *   SPARE_PART categories:  Brake System, Engine, Electrical, Fuel System, Transmission, Body, Consumables
 *   ACCESSORY categories:   Helmets, Gloves, Jackets, Boots, Riding Pants, Crash Guards, Luggage, Lighting
 *
 * Categories are organized by `itemType` so the UI can show separate trees
 * for parts vs accessories.
 */
@Entity
@Table(name = "inventory_categories", uniqueConstraints = {
    @UniqueConstraint(name = "uk_inv_cat_slug", columnNames = "slug"),
    @UniqueConstraint(name = "uk_inv_cat_type_name", columnNames = {"item_type", "name"})
})
@Getter
@Setter
public class InventoryItemCategory extends BaseEntity {

    /** SPARE_PART or ACCESSORY. */
    @Column(name = "item_type", nullable = false, length = 15)
    private String itemType;  // InventoryItemType enum stored as string

    @Column(nullable = false, length = 60)
    private String name;

    /** URL-safe: 'brake-system', 'helmets', 'gloves'. */
    @Column(nullable = false, unique = true, length = 40)
    private String slug;

    @Column(length = 500)
    private String description;

    /** Optional parent for sub-categories (e.g., Helmets → Full-face, Half-face). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private InventoryItemCategory parent;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = true;
}
