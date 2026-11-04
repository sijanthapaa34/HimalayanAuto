package com.HimalayanAuto.CFMoto.model.catalog;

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
 * Motorcycle model. Belongs to exactly one Brand.
 *
 * Example: Brand=CFMoto, Model='450MT', category='ADVENTURE_TOURING'.
 *
 * NOTE: 'model' is a JPA/Hibernate reserved word in some contexts, so the
 * class is named MotorcycleModel and the table is `motorcycle_models`.
 */
@Entity
@Table(name = "motorcycle_models", uniqueConstraints = {
    @UniqueConstraint(name = "uk_models_slug", columnNames = "slug"),
    @UniqueConstraint(name = "uk_models_brand_name", columnNames = {"brand_id", "name"})
})
@Getter
@Setter
public class MotorcycleModel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @Column(nullable = false, length = 60)
    private String name;

    /** URL-safe: '450mt', '250nk'. */
    @Column(nullable = false, unique = true, length = 40)
    private String slug;

    /** High-level category for filtering. */
    @Column(nullable = false, length = 30)
    private String category;  // NAKED, ADVENTURE_TOURING, SUPERSPORT, DUAL_SPORT, ATV, ELECTRIC_SCOOTER

    @Column(name = "displacement_cc", nullable = false)
    private Integer displacementCc;

    @Column(name = "model_year_start")
    private Integer modelYearStart;

    @Column(name = "model_year_end")
    private Integer modelYearEnd;

    /** Hero image for listing pages. */
    @Column(name = "hero_image_url", length = 255)
    private String heroImageUrl;

    /** Editorial description (Nepali + English mixed). */
    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;
}
