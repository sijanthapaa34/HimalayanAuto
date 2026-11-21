package com.HimalayanAuto.CFMoto.model.catalog;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Specific variant of a model. Variant = color + trim + features + price.
 *
 * Example:
 *   Model = 450MT
 *   Variant = '450MT Standard - Green'
 *     color = 'Forest Green'
 *     price = NPR 12,69,900
 *
 * The price here is the catalog list price. The actual sell_price for each
 * physical unit is stored on the Motorcycle entity (allows per-unit discounts).
 */
@Entity
@Table(name = "variants", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_variants_model_name",
                columnNames = {"model_id", "name"}
        ),
        @UniqueConstraint(
                name = "uk_variants_model_slug",
                columnNames = {"model_id", "slug"}
        )
})
@Getter
@Setter
public class Variant extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "model_id", nullable = false)
    private MotorcycleModel model;

    @Column(nullable = false, length = 80)
    private String name;

    /** Display color name: 'Forest Green', 'Racing Red'. */
    @Column(length = 40)
    private String color;

    /** Hex code for color swatch UI: '#2d5a27'. */
    @Column(name = "color_hex", length = 7)
    private String colorHex;

    /**
     * Catalog list price in NPR, ex-showroom Pokhara, including VAT.
     * Stored as NUMERIC(14,2). NEVER use Double/Float for money.
     */
    @Column(name = "price_npr", nullable = false, precision = 14, scale = 2)
    private BigDecimal priceNpr;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @Column(nullable = false, length = 120)
    private String slug;

    @OneToMany(
            mappedBy = "variant",
            fetch = FetchType.LAZY
    )
    private List<Specification> specifications = new ArrayList<>();
}
