package com.HimalayanAuto.CFMoto.model.content;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Homepage hero banner / promo slide.
 *
 * CmsPage cannot express this: a banner is a CAROUSEL SLIDE with an image,
 * a two-layer headline and a call-to-action button that routes to a view
 * of the public site. Ordered by sortOrder; inactive slides are filtered
 * out server-side.
 *
 * CTA routing:
 *  - ctaLabel — button text: 'Book a Test Ride', 'View 450MT Offers'
 *  - ctaView  — frontend route/view the button navigates to:
 *               '/models/450mt', '/test-ride', '/contact', '/service'
 *
 * Image files live on object storage; imageUrl is the public URL
 * (ideally a pre-resized hero asset, 1920x800 WebP).
 */
@Entity
@Table(name = "website_banners", indexes = {
    @Index(name = "idx_website_banners_sort", columnList = "sort_order")
})
@Getter
@Setter
public class WebsiteBanner extends BaseEntity {

    /** Primary headline line (bold, large). */
    @Column(nullable = false, length = 120)
    private String title;

    /** Secondary line under the title (optional). */
    @Column(length = 255)
    private String subtitle;

    /** Hero image URL on object storage (1920x800 recommended). */
    @Column(name = "image_url", nullable = false, length = 255)
    private String imageUrl;

    /** Call-to-action button text (empty = no button). */
    @Column(name = "cta_label", length = 60)
    private String ctaLabel;

    /** Frontend route/view for the CTA button: '/models/450mt', '/test-ride'. */
    @Column(name = "cta_view", length = 120)
    private String ctaView;

    /** Slide position in the carousel (lower = earlier). */
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    /** Master on/off for the slide; inactive slides are hidden on the site. */
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
