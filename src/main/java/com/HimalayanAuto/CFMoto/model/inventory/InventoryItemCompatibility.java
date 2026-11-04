package com.HimalayanAuto.CFMoto.model.inventory;


import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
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
 * Many-to-many link between inventory items (parts + accessories) and
 * motorcycle models they fit.
 *
 * For SPARE_PARTS: usually model-specific (e.g., 450MT brake pad fits 450MT only).
 * For ACCESSORIES: usually universal (helmets fit all models) but some are
 *                  model-specific (crash guards for 450MT won't fit 250NK).
 *
 * The `notes` field captures fitment caveats:
 *   "Requires modification to rear footpeg bracket"
 *   "Fits 2024+ models only"
 */
@Entity
@Table(name = "inventory_item_compatibilities", uniqueConstraints = {
    @UniqueConstraint(name = "uk_inv_compat_item_model", columnNames = {"item_id", "model_id"})
})
@Getter
@Setter
public class InventoryItemCompatibility extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private InventoryItem item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "model_id", nullable = false)
    private MotorcycleModel model;

    /** Fitment notes: "2024+ only", "Requires bracket modification". */
    @Column(length = 200)
    private String notes;

    /** True if this is an OEM part for this model (vs aftermarket). */
    @Column(name = "is_oem", nullable = false)
    private Boolean isOem = false;
}
