package com.HimalayanAuto.CFMoto.model.content;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Global website identity/settings — SINGLE-ROW entity.
 *
 * Holds everything the public site shell needs on every page: site name,
 * logo, contact block, social links, and the master sitePublished switch.
 * CmsPage/WebsiteSection cannot express these because they are per-page or
 * per-block, never site-wide.
 *
 * SINGLE ROW ENFORCED IN THE SERVICE LAYER:
 *  - first load creates the row if missing (defaults below)
 *  - every save updates that same row
 *  - the admin API exposes GET/PUT /api/website-settings (no POST, no DELETE)
 *
 * sitePublished is the MASTER KILL SWITCH for the whole public site:
 *  - true  → public site renders normally
 *  - false → maintenance page for everything except staff login
 * Independent of individual pages/banners/sections being published.
 */
@Entity
@Table(name = "website_settings")
@Getter
@Setter
public class WebsiteSetting extends BaseEntity {

    /** Site name shown in the header/footer: 'HimalayanAuto — CFMOTO Nepal'. */
    @Column(name = "site_name", nullable = false, length = 120)
    private String siteName = "HimalayanAuto — CFMOTO Nepal";

    /** Tagline under the logo: 'Adventure Starts Here — Pokhara'. */
    @Column(length = 255)
    private String tagline;

    /** Logo URL (header, 240x80 recommended). */
    @Column(name = "logo_url", length = 255)
    private String logoUrl;

    /** Favicon URL (.ico / .png 32x32). */
    @Column(name = "favicon_url", length = 255)
    private String faviconUrl;

    /** Public contact phone (footer + contact page). */
    @Column(name = "contact_phone", length = 20)
    private String contactPhone;

    /** Public contact email. */
    @Column(name = "contact_email", length = 120)
    private String contactEmail;

    /** Showroom address (rendered in footer/contact and used for SEO local business data). */
    @Column(columnDefinition = "TEXT")
    private String address;

    // ---- Social links (shown in footer; empty = hidden) ----

    /** WhatsApp business number with country code: '97798XXXXXXXX'. */
    @Column(name = "whatsapp_number", length = 20)
    private String whatsappNumber;

    @Column(name = "facebook_url", length = 255)
    private String facebookUrl;

    @Column(name = "instagram_url", length = 255)
    private String instagramUrl;

    @Column(name = "youtube_url", length = 255)
    private String youtubeUrl;

    @Column(name = "tiktok_url", length = 255)
    private String tiktokUrl;

    /**
     * MASTER switch for the whole public site.
     * false → maintenance page everywhere except staff login.
     */
    @Column(name = "site_published", nullable = false)
    private Boolean sitePublished = false;
}
