package com.HimalayanAuto.CFMoto.controller;


import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.dto.inquiry.InquiryDtos;
import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.dto.website.WebsiteDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Public API controller — consolidates ALL public-facing endpoints (no auth required).
 *
 * Every endpoint on this controller is accessible without a JWT token. It is
 * rate-limited at the edge (Cloudflare/Vercel) to prevent spam.
 *
 * NEVER exposes: cost price, supplier info, customer PII, financial totals,
 * staff data, or any internal-only field.
 *
 * The public Next.js website consumes ONLY these endpoints. All admin/staff
 * functionality is on the module-specific controllers (MotorbikeController,
 * SaleController, etc.) which require JWT + RBAC.
 *
 * Base path: /api/public/**
 */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicApiController {

    private final MotorcycleService motorcycleService;
    private final InventoryService inventoryService;
    private final InquiryService inquiryService;
    private final MotorcycleModelService modelService;
    private final TestRideService testRideService;
    private final CmsService cmsService;
    private final AdvancedService advancedService;
    private final WebsiteService websiteService;

    // ===== Motorcycles (public) =====

    /** GET /api/public/motorcycles — list all available motorcycles. */
    @GetMapping("/motorcycles")
    public ResponseEntity<ApiResponse<List<MotorcycleDtos.PublicMotorcycleResponse>>> listMotorcycles() {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.listPublic()));
    }

    /** GET /api/public/motorcycles/{slug} — model detail page. */
    @GetMapping("/motorcycles/{slug}")
    public ResponseEntity<ApiResponse<CatalogDtos.ModelResponse>> getMotorcycleModel(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(modelService.getModelBySlug(slug)));
    }

    // ===== Inventory: Accessories + Spare Parts (public) =====

    /** GET /api/public/inventory?type=ACCESSORY — list published items in stock. */
    @GetMapping("/inventory")
    public ResponseEntity<ApiResponse<List<InventoryDtos.PublicInventoryItemResponse>>> listInventory(
            @RequestParam(required = false) InventoryItemType type) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listPublic(type)));
    }
//
//    /** GET /api/public/inventory/categories — all categories. */
//    @GetMapping("/inventory/categories")
//    public ResponseEntity<ApiResponse<List<InventoryDtos.CategoryResponse>>> inventoryCategories() {
//        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getAllCategories()));
//    }
//
//    /** GET /api/public/inventory/categories/{itemType} — categories by type. */
//    @GetMapping("/inventory/categories/{itemType}")
//    public ResponseEntity<ApiResponse<List<InventoryDtos.CategoryResponse>>> inventoryCategoriesByType(
//            @PathVariable InventoryItemType itemType) {
//        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listCategoriesByType(itemType)));
//    }

    /** GET /api/public/accessories — list accessories only. */
    @GetMapping("/accessories")
    public ResponseEntity<ApiResponse<List<InventoryDtos.PublicInventoryItemResponse>>> listAccessories() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listPublic(InventoryItemType.ACCESSORY)));
    }

    /** GET /api/public/spares — list spare parts only. */
    @GetMapping("/spares")
    public ResponseEntity<ApiResponse<List<InventoryDtos.PublicInventoryItemResponse>>> listSpares() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listPublic(InventoryItemType.SPARE_PART)));
    }

    // ===== Website Management (public reads of staff-curated content) =====

    /** GET /api/public/website/home — homepage bundle: settings + banners + featured + sections. */
    @GetMapping("/website/home")
    public ResponseEntity<ApiResponse<WebsiteDtos.PublicWebsiteHome>> websiteHome() {
        return ResponseEntity.ok(ApiResponse.ok(websiteService.getHomeBundle()));
    }

    /** GET /api/public/website/motorcycles — published, sellable listings (staff-curated cards). */
    @GetMapping("/website/motorcycles")
    public ResponseEntity<ApiResponse<List<WebsiteDtos.PublicMotorcycleCard>>> websiteMotorcycles() {
        return ResponseEntity.ok(ApiResponse.ok(websiteService.listPublishedMotorcycles()));
    }

    /** GET /api/public/website/motorcycles/{id} — one listing's full 8-chapter detail content. */
    @GetMapping("/website/motorcycles/{id}")
    public ResponseEntity<ApiResponse<WebsiteDtos.PublicMotorcycleDetail>> websiteMotorcycleDetail(
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(websiteService.getPublishedMotorcycleDetail(id)));
    }

    /** GET /api/public/website/products?type=ACCESSORY — visible products (spare parts / accessories). */
    @GetMapping("/website/products")
    public ResponseEntity<ApiResponse<List<WebsiteDtos.PublicProductCard>>> websiteProducts(
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(ApiResponse.ok(websiteService.listVisibleProducts(type)));
    }

    /** GET /api/public/website/products/{id} — one product's detail incl. Product Attributes. */
    @GetMapping("/website/products/{id}")
    public ResponseEntity<ApiResponse<WebsiteDtos.PublicProductDetail>> websiteProductDetail(
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(websiteService.getVisibleProductDetail(id)));
    }

    // ===== Inquiries (public submission) =====

    /** POST /api/public/inquiries — submit an inquiry (auto round-robin to salesperson). */
    @PostMapping("/inquiries")
    public ResponseEntity<ApiResponse<InquiryDtos.InquiryResponse>> submitInquiry(
            @Valid @RequestBody InquiryDtos.PublicInquiryRequest request) {
        return ResponseEntity.ok(ApiResponse.created(inquiryService.submitPublic(request)));
    }

    // ===== Test Rides (public booking) =====

    /** POST /api/public/test-rides — book a test ride. */
    @PostMapping("/test-rides")
    public ResponseEntity<ApiResponse<ServiceDtos.TestRideResponse>> bookTestRide(
            @Valid @RequestBody ServiceDtos.PublicTestRideRequest request) {
        return ResponseEntity.ok(ApiResponse.created(testRideService.submitPublic(request)));
    }

    // ===== CMS Pages (public) =====

    /** GET /api/public/pages/{slug} — get a published CMS page (About, Contact, Privacy). */
    @GetMapping("/pages/{slug}")
    public ResponseEntity<ApiResponse<MiscDtos.CmsPageResponse>> getCmsPage(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(cmsService.getPublicPage(slug)));
    }

    /** GET /api/public/pages/footer — list footer navigation pages. */
    @GetMapping("/pages/footer")
    public ResponseEntity<ApiResponse<List<MiscDtos.CmsPageResponse>>> footerPages() {
        return ResponseEntity.ok(ApiResponse.ok(cmsService.listFooterPages()));
    }

    // ===== Advanced Tools (public) =====

    /** POST /api/public/tools/emi-calculator — calculate EMI. */
    @PostMapping("/tools/emi-calculator")
    public ResponseEntity<ApiResponse<MiscDtos.EmiCalculationResponse>> calculateEmi(
            @Valid @RequestBody MiscDtos.EmiCalculationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(advancedService.calculateEmi(request)));
    }

    /** POST /api/public/tools/whatsapp-link — generate pre-filled WhatsApp link. */
    @PostMapping("/tools/whatsapp-link")
    public ResponseEntity<ApiResponse<MiscDtos.WhatsAppLinkResponse>> generateWhatsAppLink(
            @Valid @RequestBody MiscDtos.WhatsAppLinkRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(advancedService.generateWhatsAppLink(request)));
    }
}
