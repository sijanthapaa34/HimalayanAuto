package com.HimalayanAuto.CFMoto.model.catalog;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
        //need to change this
    @UniqueConstraint(name = "uk_models_brand_name", columnNames = {"brand_id", "name"})
})
@Getter
@Setter
public class MotorcycleModel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    //model in front
    @Column(nullable = false, length = 60)
    private String name;

    /** URL-safe: '450mt', '250nk'. */
    //cleaned names or signature used for the system communication.
    @Column(nullable = false, unique = true, length = 40)
    private String slug;

    @Column(name = "model_year_start")
    private Integer modelYear;


    @Column(name = "displacement_cc", nullable = false)
    private Integer displacementCc;

    @Column(length = 17)
    private String vin;

    /** High-level category for filtering. */
    @Column(nullable = false, length = 30)
    private String category;  // NAKED, ADVENTURE_TOURING, SUPERSPORT, DUAL_SPORT, ATV, ELECTRIC_SCOOTER

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MotorcycleStatus status;

    @Column(name = "engine_number", length = 40)
    private String engineNumber;

    @Column(name = "reg_number", length = 30)
    private String regNumber;

    @Column(name = "cost_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal costPrice;

    @Column(name = "selling_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal sellingPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal discount;

    @Column(length = 100)
    private String warranty;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(columnDefinition = "TEXT")
    private String description;

    // Website listing
    @Column(name = "publish_to_website", nullable = false)
    private Boolean publishToWebsite = false;

    @ElementCollection
    @CollectionTable(name = "motorcycle_website_images", joinColumns = @JoinColumn(name = "motorcycle_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url", length = 255)
    private List<String> websiteImages = new ArrayList<>();

    @Column(name = "website_description", columnDefinition = "TEXT")
    private String websiteDescription;

    @ElementCollection
    @CollectionTable(name = "motorcycle_website_highlights", joinColumns = @JoinColumn(name = "motorcycle_id"))
    @OrderColumn(name = "position")
    @Column(name = "highlight", length = 150)
    private List<String> websiteHighlights = new ArrayList<>();

    @Column(name = "website_discount_percent", precision = 5, scale = 2)
    private BigDecimal websiteDiscountPercent;


    /** Hero image for listing pages. */
    @Column(name = "hero_image_url", length = 255)
    private String heroImageUrl;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;

}
