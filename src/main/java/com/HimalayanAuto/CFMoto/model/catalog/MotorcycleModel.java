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
    private List<Variant> variant;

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

    // Website listing fields
    @Column(name = "website_description", columnDefinition = "TEXT")
    private String websiteDescription;

    @Column(name = "hero_image_url", length = 255)
    private String heroImageUrl;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;
}