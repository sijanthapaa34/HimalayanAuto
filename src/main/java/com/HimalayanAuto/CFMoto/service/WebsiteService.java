package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.website.WebsiteDtos;

import java.util.List;
import java.util.UUID;

/**
 * Website Management module — the staff-curated content layer of the
 * public website.
 *
 * PUBLIC surface (no auth; served through PublicApiController):
 *   - home bundle (settings + banners + featured + sections)
 *   - published motorcycle listings (cards + 8-chapter detail)
 *   - visible products (cards + detail with Product Attributes)
 *
 * STAFF surface (JWT + roles; served through WebsiteController):
 *   - hero banners CRUD, page sections CRUD, global settings
 *   - per-listing Website Content editor (8 chapters)
 *   - per-product website editor incl. Product Attributes rows
 */
public interface WebsiteService {

    // ─── Public reads ─────────────────────────────────────────────────────

    WebsiteDtos.PublicWebsiteHome getHomeBundle();

    List<WebsiteDtos.PublicMotorcycleCard> listPublishedMotorcycles();

    WebsiteDtos.PublicMotorcycleDetail getPublishedMotorcycleDetail(UUID id);

    List<WebsiteDtos.PublicProductCard> listVisibleProducts(String itemType);

    WebsiteDtos.PublicProductDetail getVisibleProductDetail(UUID id);

    // ─── Staff: settings ──────────────────────────────────────────────────

    WebsiteDtos.PublicWebsiteSettings getSettings();

    WebsiteDtos.PublicWebsiteSettings updateSettings(WebsiteDtos.SettingsRequest request);

    // ─── Staff: hero banners ──────────────────────────────────────────────

    List<WebsiteDtos.PublicBanner> listBanners();

    WebsiteDtos.PublicBanner createBanner(WebsiteDtos.BannerRequest request);

    WebsiteDtos.PublicBanner updateBanner(UUID id, WebsiteDtos.BannerRequest request);

    void deleteBanner(UUID id);

    // ─── Staff: page sections ─────────────────────────────────────────────

    List<WebsiteDtos.PublicSection> listSections(String page);

    WebsiteDtos.PublicSection createSection(WebsiteDtos.SectionRequest request);

    WebsiteDtos.PublicSection updateSection(UUID id, WebsiteDtos.SectionRequest request);

    void deleteSection(UUID id);

    // ─── Staff: motorcycle website content ────────────────────────────────

    List<WebsiteDtos.MotorcycleContentView> listMotorcycleContent();

    WebsiteDtos.MotorcycleContentView getMotorcycleContent(UUID id);

    WebsiteDtos.MotorcycleContentView saveMotorcycleContent(UUID id, WebsiteDtos.MotorcycleContentRequest request);

    // ─── Staff: product website content ───────────────────────────────────

    List<WebsiteDtos.ProductContentView> listProductContent(String itemType);

    WebsiteDtos.ProductContentView getProductContent(UUID id);

    WebsiteDtos.ProductContentView saveProductContent(UUID id, WebsiteDtos.ProductContentRequest request);

    // ─── Staff: HimalayanAuto-Frontend management contract ────────────────

    WebsiteDtos.StaffOverview staffOverview();

    List<WebsiteDtos.StaffMotorcycle> staffListMotorcycles(String search, String status, Boolean featured);

    WebsiteDtos.StaffMotorcycle staffPatchMotorcycle(WebsiteDtos.StaffMotorcyclePatch patch);

    List<WebsiteDtos.StaffProduct> staffListProducts(String search, String category, Boolean visible);

    WebsiteDtos.StaffProduct staffPatchProduct(WebsiteDtos.StaffProductPatch patch);

    List<WebsiteDtos.StaffBanner> staffListBanners();

    WebsiteDtos.StaffBanner staffCreateBanner(WebsiteDtos.StaffBannerPatch patch);

    WebsiteDtos.StaffBanner staffUpdateBanner(WebsiteDtos.StaffBannerPatch patch);

    List<WebsiteDtos.StaffSection> staffListSections(String page);

    WebsiteDtos.StaffSection staffCreateSection(WebsiteDtos.StaffSectionPatch patch);

    WebsiteDtos.StaffSection staffUpdateSection(WebsiteDtos.StaffSectionPatch patch);

    WebsiteDtos.StaffSetting staffGetSettings();

    WebsiteDtos.StaffSetting staffUpdateSettings(WebsiteDtos.StaffSettingsPatch patch);

    WebsiteDtos.StaffInquiryList staffListInquiries(String status, String type, String search);

    WebsiteDtos.StaffInquiry staffPatchInquiry(WebsiteDtos.StaffInquiryPatch patch);

    void staffDeleteInquiry(UUID id);
}
