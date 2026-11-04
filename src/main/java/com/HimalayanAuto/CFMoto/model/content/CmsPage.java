package com.HimalayanAuto.CFMoto.model.content;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * CMS-managed static page (About, Contact, Privacy, Terms, FAQ).
 *
 * Stored as Markdown body; rendered to HTML on the public site.
 * Slug is the URL path: 'about' → /about, 'privacy-policy' → /privacy-policy.
 *
 * SEO fields (seoTitle, seoDescription) override the page title/description
 * in the <head> for search engines.
 */
@Entity
@Table(name = "cms_pages", uniqueConstraints = {
    @UniqueConstraint(name = "uk_cms_pages_slug", columnNames = "slug")
})
@Getter
@Setter
public class CmsPage extends BaseEntity {

    @Column(nullable = false, unique = true, length = 60)
    private String slug;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String bodyMarkdown;

    @Column(name = "seo_title", length = 120)
    private String seoTitle;

    @Column(name = "seo_description", length = 200)
    private String seoDescription;

    @Column(name = "is_published", nullable = false)
    private Boolean isPublished = false;

    @Column(name = "display_in_footer", nullable = false)
    private Boolean displayInFooter = false;

    @Column(name = "display_in_menu", nullable = false)
    private Boolean displayInMenu = false;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;
}
