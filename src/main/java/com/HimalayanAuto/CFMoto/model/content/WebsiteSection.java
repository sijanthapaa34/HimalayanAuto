package com.HimalayanAuto.CFMoto.model.content;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.WebsitePage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * Editable content section of a public website page.
 *
 * CmsPage covers whole static pages (About, Privacy...); WebsiteSection
 * covers the BLOCKS inside structured pages — the pieces the staff edits
 * without a developer: intro paragraphs, 'why choose us' blurbs, workshop
 * description, opening-hours text, map caption, etc.
 *
 * Key naming: stable snake_case slug, unique per page —
 *   HOME     → 'hero_intro', 'featured_models_header', 'testimonials_header'
 *   ABOUT    → 'story', 'team_intro', 'showroom_gallery'
 *   CONTACT  → 'address_block', 'opening_hours', 'map_caption'
 *   SERVICES → 'workshop_intro', 'service_packages', 'booking_cta'
 *
 * The public site renders sections by (page, key); unknown keys are
 * ignored so content can be added without a frontend redeploy.
 * sortOrder orders sections within a page; isPublished hides a section
 * that is still being drafted.
 */
@Entity
@Table(name = "website_sections", uniqueConstraints = {
    @UniqueConstraint(name = "uk_website_sections_page_key", columnNames = {"page", "section_key"})
})
@Getter
@Setter
public class WebsiteSection extends BaseEntity {

    /** Page this section belongs to. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WebsitePage page;

    /** Snake_case section key within the page: 'hero_intro', 'opening_hours'. */
    @Column(name = "section_key", nullable = false, length = 60)
    private String sectionKey;

    /** Section heading (optional for pure-text blocks). */
    @Column(length = 120)
    private String title;

    /** Section body (Markdown, rendered by the public site). */
    @Column(columnDefinition = "TEXT")
    private String body;

    /** Optional supporting image (block illustration, gallery photo). */
    @Column(name = "image_url", length = 255)
    private String imageUrl;

    /** Optional CTA button text (empty = no button). */
    @Column(name = "cta_label", length = 60)
    private String ctaLabel;

    /** Frontend route for the CTA button: '/models', '/service', '/contact'. */
    @Column(name = "cta_url", length = 255)
    private String ctaUrl;

    /** Display position within the page (lower = higher). */
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    /** Draft sections are hidden on the public site. */
    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;
}
