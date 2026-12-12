package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.website.WebsiteDtos;
import com.HimalayanAuto.CFMoto.service.WebsiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Website Management controller — STAFF surface (JWT required).
 *
 * Contract source of truth: HimalayanAuto-Frontend
 * src/components/website/hooks.ts + src/lib/types.ts. Every path, method,
 * wrapper and field name below matches that client exactly:
 *
 *   GET    /api/website/overview                 → { stats, recentInquiries, topMotorcycles }
 *   GET    /api/website/motorcycles?search&…     → { items: StaffMotorcycle[] }
 *   PATCH  /api/website/motorcycles              → { motorcycle }
 *   GET    /api/website/products?search&…        → { items: StaffProduct[] }
 *   PATCH  /api/website/products                 → { product }
 *   GET    /api/website/banners                  → { items }
 *   POST   /api/website/banners                  → { banner }
 *   PATCH  /api/website/banners                  → { banner }
 *   DELETE /api/website/banners?id=              → { ok }
 *   GET    /api/website/sections?page=HOME       → { items }
 *   POST   /api/website/sections                 → { section }
 *   PATCH  /api/website/sections                 → { section }
 *   DELETE /api/website/sections?id=             → { ok }
 *   GET    /api/website/settings                 → { settings }
 *   PATCH  /api/website/settings                 → { settings }
 *   GET    /api/website/inquiries?status&type&…  → { items, counts }
 *   PATCH  /api/website/inquiries                → { inquiry }
 *   DELETE /api/website/inquiries?id=            → { ok }
 *
 * Motorcycles: staff curate MotorcycleModel website content, not physical units.
 * Roles: ADMIN everywhere; SALES curates listing/product content;
 *        SERVICE manages banners/sections/settings/inquiries.
 */
@RestController
@RequestMapping("/api/website")
@RequiredArgsConstructor
public class WebsiteController {

    private final WebsiteService websiteService;

    // ─── Overview dashboard ───────────────────────────────────────────────

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.StaffOverview>> overview() {
        return ResponseEntity.ok(ApiResponse.ok(websiteService.staffOverview()));
    }

    // ─── Motorcycles (model website content) ──────────────────────────────

    @GetMapping("/motorcycles")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.ItemsResponse<WebsiteDtos.StaffMotorcycle>>> listMotorcycles(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean featured) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.ItemsResponse<>(
                        websiteService.staffListMotorcycles(search, status, featured))));
    }

    @PatchMapping("/motorcycles")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<WebsiteDtos.MotorcycleRefWrapper>> patchMotorcycle(
            @RequestBody WebsiteDtos.StaffMotorcyclePatch patch) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.MotorcycleRefWrapper(
                        websiteService.staffPatchMotorcycle(patch))));
    }

    // ─── Products (website visibility + Product Attributes surface) ───────

    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.ItemsResponse<WebsiteDtos.StaffProduct>>> listProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean visible) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.ItemsResponse<>(
                        websiteService.staffListProducts(search, category, visible))));
    }

    @PatchMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<WebsiteDtos.ProductRefWrapper>> patchProduct(
            @RequestBody WebsiteDtos.StaffProductPatch patch) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.ProductRefWrapper(
                        websiteService.staffPatchProduct(patch))));
    }

    // ─── Hero banners ─────────────────────────────────────────────────────

    @GetMapping("/banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.ItemsResponse<WebsiteDtos.StaffBanner>>> listBanners() {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.ItemsResponse<>(websiteService.staffListBanners())));
    }

    @PostMapping("/banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.BannerRefWrapper>> createBanner(
            @RequestBody WebsiteDtos.StaffBannerPatch patch) {
        return ResponseEntity.ok(ApiResponse.created(
                new WebsiteDtos.BannerRefWrapper(websiteService.staffCreateBanner(patch))));
    }

    @PatchMapping("/banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.BannerRefWrapper>> updateBanner(
            @RequestBody WebsiteDtos.StaffBannerPatch patch) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.BannerRefWrapper(websiteService.staffUpdateBanner(patch))));
    }

    @DeleteMapping("/banners")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.OkResponse>> deleteBanner(@RequestParam UUID id) {
        websiteService.deleteBanner(id);
        return ResponseEntity.ok(ApiResponse.ok(WebsiteDtos.OkResponse.INSTANCE));
    }

    // ─── Page sections ────────────────────────────────────────────────────

    @GetMapping("/sections")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.ItemsResponse<WebsiteDtos.StaffSection>>> listSections(
            @RequestParam(required = false, defaultValue = "HOME") String page) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.ItemsResponse<>(websiteService.staffListSections(page))));
    }

    @PostMapping("/sections")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.SectionRefWrapper>> createSection(
            @RequestBody WebsiteDtos.StaffSectionPatch patch) {
        return ResponseEntity.ok(ApiResponse.created(
                new WebsiteDtos.SectionRefWrapper(websiteService.staffCreateSection(patch))));
    }

    @PatchMapping("/sections")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.SectionRefWrapper>> updateSection(
            @RequestBody WebsiteDtos.StaffSectionPatch patch) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.SectionRefWrapper(websiteService.staffUpdateSection(patch))));
    }

    @DeleteMapping("/sections")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.OkResponse>> deleteSection(@RequestParam UUID id) {
        websiteService.deleteSection(id);
        return ResponseEntity.ok(ApiResponse.ok(WebsiteDtos.OkResponse.INSTANCE));
    }

    // ─── Settings ─────────────────────────────────────────────────────────

    @GetMapping("/settings")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.SettingsRefWrapper>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.SettingsRefWrapper(websiteService.staffGetSettings())));
    }

    @PatchMapping("/settings")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.SettingsRefWrapper>> updateSettings(
            @RequestBody WebsiteDtos.StaffSettingsPatch patch) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.SettingsRefWrapper(websiteService.staffUpdateSettings(patch))));
    }

    // ─── Inquiries (website funnel) ───────────────────────────────────────

    @GetMapping("/inquiries")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.StaffInquiryList>> listInquiries(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.ok(
                websiteService.staffListInquiries(status, type, search)));
    }

    @PatchMapping("/inquiries")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.InquiryRefWrapper>> patchInquiry(
            @RequestBody WebsiteDtos.StaffInquiryPatch patch) {
        return ResponseEntity.ok(ApiResponse.ok(
                new WebsiteDtos.InquiryRefWrapper(
                        websiteService.staffPatchInquiry(patch))));
    }

    @DeleteMapping("/inquiries")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<WebsiteDtos.OkResponse>> deleteInquiry(@RequestParam UUID id) {
        websiteService.staffDeleteInquiry(id);
        return ResponseEntity.ok(ApiResponse.ok(WebsiteDtos.OkResponse.INSTANCE));
    }
}
