package com.HimalayanAuto.CFMoto.model.catalog;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Motorcycle model. Belongs to exactly one Brand.
 *
 * Example: Brand=CFMoto, Model='450MT', category='ADVENTURE_TOURING'.
 *
 * This entity owns ALL information that is shared across its variants:
 *   - Brand, name, slug, year, displacement, category, warranty
 *   - Website editorial content (description, galleries, features, specs)
 *   - Publication and featured status for the public catalogue
 *
 * Variant-specific data (color, price, specifications) lives on Variant.
 * Physical inventory data (VIN, engine number, cost price) lives on Motorcycle.
 *
 * NOTE: 'model' is a JPA/Hibernate reserved word in some contexts, so the
 * class is named MotorcycleModel and the table is `motorcycle_models`.
 */
@Entity
@Table(
        name = "motorcycle_models",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_models_brand_name",
                        columnNames = {"brand_id", "name"}
                )
        }
)
@Getter
@Setter
public class MotorcycleModel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @OneToMany(mappedBy = "model", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Variant> variant = new ArrayList<>();

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, unique = true, length = 40)
    private String slug;

    @Column(name = "model_year_start")
    private Integer modelYear;

    @Column(name = "displacement", nullable = false, precision = 7, scale = 2)
    private BigDecimal displacement;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false)
    private Boolean isActive = true;

    @Column(length = 100)
    private String warranty;

    @Column(columnDefinition = "TEXT")
    private String description;

    // ─── Website catalogue fields ──────────────────────────────────────────
    //
    // All editorial content that is shared across all variants of this model.
    // These fields drive the public catalogue (card + detail page).
    // Physical inventory fields (VIN, cost price, stock status) remain on Motorcycle.
    //
    // Structured collections (galleries, feature cards, spec rows) are stored
    // as JSON TEXT columns and parsed defensively in WebsiteServiceImpl.

    /** Public-site catalogue description (shown on model cards and detail pages). */
    @Column(name = "website_description", columnDefinition = "TEXT")
    private String websiteDescription;

    /** Full-viewport cinematic hero photo. */
    @Column(name = "hero_image_url", length = 255)
    private String heroImageUrl;

    /** Short punchy tagline shown above the hero photo. */
    @Column(length = 180)
    private String tagline;

    /** Overview chapter text (multi-paragraph). */
    @Column(columnDefinition = "TEXT")
    private String overview;

    /**
     * Listing photos — first photo is the cover used on model cards.
     * JSON array of URL strings.
     */
    @Column(name = "website_images", columnDefinition = "TEXT")
    private String websiteImages;

    /** Design gallery photos. JSON array of URL strings. */
    @Column(name = "design_gallery", columnDefinition = "TEXT")
    private String designGallery;

    /**
     * Engine & Performance rows — any number of label/value pairs.
     * JSON array of {label, value}.
     */
    @Column(name = "engine_specs", columnDefinition = "TEXT")
    private String engineSpecs;

    /** Feature cards. JSON array of {title, description}. */
    @Column(columnDefinition = "TEXT")
    private String features;

    /** Lifestyle photo collage. JSON array of URL strings. */
    @Column(name = "lifestyle_images", columnDefinition = "TEXT")
    private String lifestyleImages;

    /**
     * Grouped tech specs — group + label + value rows.
     * JSON array of {group, label, value}.
     */
    @Column(name = "tech_specs", columnDefinition = "TEXT")
    private String techSpecs;

    /** Bullet highlights shown on cards and badges. JSON array of strings. */
    @Column(columnDefinition = "TEXT")
    private String highlights;

    /** Website visibility switch. */
    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;

    /**
     * Starred models appear in the homepage 'Featured motorcycles' section.
     * Featured status is independent from publication status:
     * a model can be published but not featured, or featured-and-published.
     */
    @Column(name = "is_featured", nullable = false)
    private Boolean isFeatured = false;

    /** When the model was last published (drives 'Published X ago' UI). */
    @Column(name = "website_published_at")
    private java.time.Instant websitePublishedAt;
}
