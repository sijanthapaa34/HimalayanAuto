package com.HimalayanAuto.CFMoto.dto.website;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Website Management module DTOs.
 *
 * Two surfaces live here:
 *
 * 1. PUBLIC READS (served by PublicApiController under /api/public/website/**)
 *    — the exact JSON the public Next.js site renders. Field names are the
 *    contract of src/lib/backend/types.ts on the frontend. NEVER includes
 *    staff-only data (costPrice, purchase info, suppliers, internal notes).
 *
 * 2. STAFF MANAGEMENT (served by WebsiteController under /api/website/**,
 *    JWT + role protected) — editor payloads the staff Website Management
 *    module submits (banners, page sections, settings, per-model content,
 *    per-product content).
 *
 * Motorcycle catalogue architecture: MotorcycleModel → Variant → Motorcycle
 *   - Public motorcycle cards/details represent MotorcycleModel records.
 *   - Variants are nested under models.
 *   - Physical Motorcycle (inventory) IDs are never used as catalogue identities.
 */
public record WebsiteDtos() {

    // ─── Shared row shapes ────────────────────────────────────────────────

    /** One 'Label | Value' spec row (engine specs, tech specs without group). */
    public record SpecRow(String label, String value) {}

    /** One grouped tech-spec row (chapter 7 — group + label + value). */
    public record GroupedSpecRow(String group, String label, String value) {}

    /** One feature card (chapter 4). */
    public record FeatureItem(String title, String description) {}

    /** One colour swatch (chapter 6): name + hex + optional photo. */
    public record ColorOption(String name, String hex, String image) {}

    /** One Product Attributes row (accessories / spare parts detail page). */
    public record AttributeRow(String name, String value) {}

    // ─── Public reads ─────────────────────────────────────────────────────

    /** Site-wide identity block (GET home payload .settings). */
    public record PublicWebsiteSettings(
            String siteTitle,
            String tagline,
            String phone,
            String email,
            String address,
            String whatsapp,
            String facebook,
            String instagram,
            String youtube,
            String tiktok,
            boolean sitePublished
    ) {}

    /** One hero carousel slide. */
    public record PublicBanner(
            UUID id,
            String title,
            String subtitle,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder
    ) {}

    /** One editable page content block (promotional strip, intro, ...). */
    public record PublicSection(
            UUID id,
            String key,
            String title,
            String body,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder
    ) {}

    // ─── Public motorcycle catalogue (MotorcycleModel-based) ──────────────

    /**
     * One variant summary nested under a model card.
     * Provides color swatch, price and variant identity for the selector.
     */
    public record PublicVariantSummary(
            UUID id,
            String name,
            String color,
            String colorHex,
            BigDecimal priceNpr,
            Integer displayOrder
    ) {}

    /**
     * One published motorcycle model card (catalogue listings, homepage featured,
     * slideshows).
     *
     * Represents a MotorcycleModel, not a physical inventory unit.
     * id = model UUID; variants are nested for the color/price selector.
     */
    public record PublicMotorcycleCard(
            UUID id,
            String brand,
            String model,
            String slug,
            Integer year,
            BigDecimal basePrice,         // lowest variant price
            List<String> images,
            List<String> highlights,
            String tagline,
            String description,
            boolean featured,
            List<PublicVariantSummary> variants
    ) {}

    /**
     * Full model detail page — shared model content + nested published variants
     * with their specifications.
     *
     * The frontend renders the model content once; variant selection updates
     * color, price and specifications without re-fetching the model.
     */
    public record PublicVariantDetail(
            UUID id,
            String name,
            String color,
            String colorHex,
            BigDecimal priceNpr,
            Integer displayOrder,
            List<PublicSpecRow> specifications
    ) {}

    public record PublicSpecRow(
            String key,
            String value,
            String unit,
            String group,
            Integer displayOrder
    ) {}

    public record PublicMotorcycleDetail(
            // Model identity
            UUID id,
            String brand,
            String model,
            String slug,
            Integer year,
            String category,
            BigDecimal displacement,
            String warranty,
            // Shared editorial content
            String description,
            String tagline,
            String heroImage,
            String overview,
            List<String> images,
            List<String> designGallery,
            List<SpecRow> engineSpecs,
            List<FeatureItem> features,
            List<String> lifestyleImages,
            List<GroupedSpecRow> techSpecs,
            List<String> highlights,
            boolean featured,
            // Variants (each with their own specs and color)
            List<PublicVariantDetail> variants
    ) {}

    /** One visible product card (spare part / accessory). */
    public record PublicProductCard(
            UUID id,
            String name,
            String sku,
            String itemType,       // SPARE_PART | ACCESSORY
            String brand,
            String categoryName,
            String subcategoryName,
            BigDecimal price,
            BigDecimal basePrice,
            List<String> images,
            String description,
            boolean inStock,
            Integer warrantyMonths,
            boolean featured
    ) {}

    /** Product detail = card + the staff-curated Product Attributes table. */
    public record PublicProductDetail(
            UUID id,
            String name,
            String sku,
            String itemType,
            String brand,
            String categoryName,
            String subcategoryName,
            BigDecimal price,
            BigDecimal basePrice,
            List<String> images,
            String description,
            boolean inStock,
            Integer warrantyMonths,
            boolean featured,
            List<AttributeRow> attributes
    ) {}

    /**
     * Homepage bundle — everything the landing page renders in one round trip.
     * Featured motorcycles, accessories and spare parts are separate collections
     * so the frontend does not need to guess content type.
     */
    public record PublicWebsiteHome(
            PublicWebsiteSettings settings,
            List<PublicBanner> banners,
            List<PublicMotorcycleCard> featuredMotorcycles,
            List<PublicProductCard> featuredAccessories,
            List<PublicProductCard> featuredSpareparts,
            List<PublicSection> sections
    ) {}

    // ─── Staff management: editor payloads ────────────────────────────────

    /** Create/update one hero banner slide. */
    public record BannerRequest(
            String title,
            String subtitle,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder,
            Boolean isActive
    ) {}

    /** Create/update one page content section. */
    public record SectionRequest(
            String page,          // WebsitePage name: HOME, ABOUT, CONTACT, SERVICES
            String sectionKey,
            String title,
            String body,
            String imageUrl,
            String ctaLabel,
            String ctaUrl,
            Integer sortOrder,
            Boolean isPublished
    ) {}

    /** Update the single-row global settings. */
    public record SettingsRequest(
            String siteTitle,
            String tagline,
            String phone,
            String email,
            String address,
            String whatsapp,
            String facebook,
            String instagram,
            String youtube,
            String tiktok,
            Boolean sitePublished
    ) {}

    /**
     * Website content editor payload for ONE motorcycle model.
     * Updates model-level shared content (not physical inventory fields).
     */
    public record MotorcycleContentRequest(
            Boolean published,
            Boolean featured,
            String heroImage,
            String tagline,
            String overview,
            List<String> images,
            List<String> designGallery,
            List<SpecRow> engineSpecs,
            List<FeatureItem> features,
            List<String> lifestyleImages,
            List<GroupedSpecRow> techSpecs,
            List<String> highlights,
            String description
    ) {}

    /** The website editor payload for ONE accessory / spare part. */
    public record ProductContentRequest(
            Boolean published,
            Boolean featured,
            BigDecimal publicPrice,
            List<String> images,
            List<AttributeRow> attributes
    ) {}

    // ─── Staff management: views ──────────────────────────────────────────

    /**
     * Staff view of one motorcycle MODEL's website content (editor round-trip).
     * Represents a MotorcycleModel, not a physical inventory unit.
     */
    public record MotorcycleContentView(
            UUID id,
            String brand,
            String model,
            String slug,
            Integer year,
            Boolean published,
            Boolean featured,
            String heroImage,
            String tagline,
            String overview,
            List<String> images,
            List<String> designGallery,
            List<SpecRow> engineSpecs,
            List<FeatureItem> features,
            List<String> lifestyleImages,
            List<GroupedSpecRow> techSpecs,
            List<String> highlights,
            String description
    ) {}

    /** Staff view of one product's website content (editor round-trip). */
    public record ProductContentView(
            UUID id,
            String sku,
            String name,
            String itemType,
            String brand,
            BigDecimal sellingPrice,
            Boolean published,
            Boolean featured,
            BigDecimal publicPrice,
            List<String> images,
            List<AttributeRow> attributes
    ) {}

    // ══════════════════════════════════════════════════════════════════════
    // STAFF MANAGEMENT CONTRACT (consumed by HimalayanAuto-Frontend
    // src/components/website — shapes mirror src/lib/types.ts exactly).
    // ══════════════════════════════════════════════════════════════════════

    /** Generic { items: [...] } list wrapper. */
    public record ItemsResponse<T>(List<T> items) {}

    /** Singleton { ok: true } delete response. */
    public record OkResponse(boolean ok) {
        public static final OkResponse INSTANCE = new OkResponse(true);
    }

    /** Mutation wrappers (staff hooks read .data.motorcycle / .data.product / ...). */
    public record MotorcycleRefWrapper(StaffMotorcycle motorcycle) {}
    public record ProductRefWrapper(StaffProduct product) {}
    public record BannerRefWrapper(StaffBanner banner) {}
    public record SectionRefWrapper(StaffSection section) {}
    public record SettingsRefWrapper(StaffSetting settings) {}
    public record InquiryRefWrapper(StaffInquiry inquiry) {}

    /** Staff banner row. */
    public record StaffBanner(
            UUID id,
            String title,
            String subtitle,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {}

    /** Staff page section row. */
    public record StaffSection(
            UUID id,
            String key,
            String page,
            String title,
            String body,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder,
            boolean published,
            String updatedBy,
            Instant createdAt,
            Instant updatedAt
    ) {}

    /** Staff single-row settings. */
    public record StaffSetting(
            UUID id,
            String siteTitle,
            String tagline,
            String phone,
            String email,
            String address,
            String facebook,
            String instagram,
            boolean sitePublished,
            String updatedBy,
            Instant updatedAt
    ) {}

    /**
     * Staff motorcycle row — represents a MotorcycleModel, not a physical unit.
     * Website content fields are returned as typed objects (not raw JSON),
     * matching the refactored model-based architecture.
     */
    public record StaffMotorcycle(
            UUID id,
            String brand,
            String model,
            String slug,
            Integer year,
            BigDecimal displacement,
            String category,
            String warranty,
            Instant createdAt,
            // website fields
            String websiteStatus,       // PUBLISHED | UNPUBLISHED
            boolean websiteFeatured,
            String websiteDescription,
            String websiteImages,       // JSON string — parsed client-side
            String websiteHighlights,   // JSON string — parsed client-side
            Instant websitePublishedAt,
            String websiteHeroImage,
            String websiteTagline,
            String websiteOverview,
            String websiteDesignGallery,  // JSON string — parsed client-side
            String websiteEngineSpecs,    // JSON string — parsed client-side
            String websiteFeatures,       // JSON string — parsed client-side
            String websiteLifestyleImages, // JSON string — parsed client-side
            String websiteTechSpecs       // JSON string — parsed client-side
    ) {}

    /** Staff product row = inventory item + website visibility fields. */
    public record StaffProduct(
            UUID id,
            String name,
            String sku,
            String category,
            String subCategory,
            String brand,
            String size,
            String material,
            Integer warrantyMonths,
            String description,
            String unit,
            String compatibleBrands,
            String compatibleModels,
            BigDecimal costPrice,
            BigDecimal sellingPrice,
            String discountType,
            BigDecimal discountValue,
            BigDecimal minSellingPrice,
            Integer stock,
            Integer minStock,
            String location,
            String status,
            String supplierId,
            Instant createdAt,
            // website fields
            boolean websiteVisible,
            boolean websiteFeatured,
            String websiteDescription,
            String websiteImages,
            BigDecimal websitePrice,
            String attributes
    ) {}

    /** Staff inquiry row (staff funnel statuses + customer + product/motorcycle links). */
    public record StaffInquiry(
            UUID id,
            String number,
            String type,
            String name,
            String phone,
            String email,
            String message,
            UUID motorcycleId,
            MotorcycleRef motorcycle,
            UUID productId,
            ProductRef product,
            String status,
            String internalNotes,
            String handledBy,
            String source,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record MotorcycleRef(UUID id, String brand, String model, String color, Integer year) {}

    public record ProductRef(UUID id, String name, String sku) {}

    /** Inquiry funnel counts for the staff view's tab badges. */
    public record InquiryCounts(
            int NEW,
            int CONTACTED,
            int TEST_SCHEDULED,
            int CONVERTED,
            int CLOSED,
            int total
    ) {}

    /** Staff inquiries list response: { items, counts }. */
    public record StaffInquiryList(List<StaffInquiry> items, InquiryCounts counts) {}

    /** Homepage dashboard top-listing row (model-based). */
    public record StaffTopMotorcycle(
            UUID id,
            String brand,
            String model,
            String slug,
            Integer year,
            String websiteStatus,
            boolean websiteFeatured
    ) {}

    /** Overview dashboard payload. */
    public record StaffOverview(
            StaffOverviewStats stats,
            List<StaffInquiry> recentInquiries,
            List<StaffTopMotorcycle> topMotorcycles
    ) {}

    public record StaffOverviewStats(
            long publishedModels,
            long featuredModels,
            long visibleAccessories,
            long featuredAccessories,
            long visibleSpareparts,
            long featuredSpareparts,
            long activeBanners,
            long publishedSections,
            long newInquiries,
            long openInquiries,
            long totalInquiries,
            boolean sitePublished
    ) {}

    // ─── Staff PATCH payloads (field names match the staff hooks) ─────────

    /** PATCH /api/website/motorcycles body — updates model website content. */
    public record StaffMotorcyclePatch(
            UUID id,
            String websiteStatus,
            Boolean websiteFeatured,
            String websiteDescription,
            List<String> websiteImages,
            List<String> websiteHighlights,
            String websiteHeroImage,
            String websiteTagline,
            String websiteOverview,
            List<String> websiteDesignGallery,
            List<SpecRow> websiteEngineSpecs,
            List<FeatureItem> websiteFeatures,
            List<String> websiteLifestyleImages,
            List<GroupedSpecRow> websiteTechSpecs
    ) {}

    /** PATCH /api/website/products body. */
    public record StaffProductPatch(
            UUID id,
            Boolean websiteVisible,
            Boolean websiteFeatured,
            String websiteDescription,
            List<String> websiteImages,
            BigDecimal websitePrice,
            List<AttributeRow> attributes
    ) {}

    /** POST/PATCH /api/website/banners body. */
    public record StaffBannerPatch(
            UUID id,
            String title,
            String subtitle,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder,
            Boolean active
    ) {}

    /** POST/PATCH /api/website/sections body. */
    public record StaffSectionPatch(
            UUID id,
            String key,
            String page,
            String title,
            String body,
            String imageUrl,
            String ctaLabel,
            String ctaView,
            Integer sortOrder,
            Boolean published
    ) {}

    /** PATCH /api/website/settings body. */
    public record StaffSettingsPatch(
            String siteTitle,
            String tagline,
            String phone,
            String email,
            String address,
            String facebook,
            String instagram,
            Boolean sitePublished
    ) {}

    /** PATCH /api/website/inquiries body. */
    public record StaffInquiryPatch(
            UUID id,
            String status,
            String internalNotes,
            String handledBy
    ) {}
}
