package com.HimalayanAuto.CFMoto.model.catalog;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * Motorcycle manufacturer. For CFMoto Pokhara, the seed row is CFMoto itself
 * (and possibly Zeeho for electric two-wheelers).
 *
 * A showroom may in future carry multiple brands (e.g., a Triumph Pokhara
 * showroom carrying Triumph + CFMoto accessories). The schema supports this
 * even though MVP is single-brand.
 */
@Entity
@Table(name = "brands", uniqueConstraints = {
    @UniqueConstraint(name = "uk_brands_slug", columnNames = "slug")
})
@Getter
@Setter
public class Brand extends BaseEntity{


    @Column(nullable = false, length = 60)
    private String name;

    /** URL-safe identifier: 'HimalayanAuto.CFMoto', 'zeeho'. */
    @Column(nullable = false, unique = true, length = 40)
    private String slug;

    /** Logo URL on object storage (R2/S3). */
    @Column(name = "logo_url", length = 255)
    private String logoUrl;

    @Column(length = 500)
    private String description;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;
}
