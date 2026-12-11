package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.website.WebsiteDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.WebsitePage;
import com.HimalayanAuto.CFMoto.model.content.WebsiteBanner;
import com.HimalayanAuto.CFMoto.model.content.WebsiteSection;
import com.HimalayanAuto.CFMoto.model.content.WebsiteSetting;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.crm.Inquiry;
import com.HimalayanAuto.CFMoto.model.identity.User;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.repository.content.WebsiteBannerRepository;
import com.HimalayanAuto.CFMoto.repository.content.WebsiteSectionRepository;
import com.HimalayanAuto.CFMoto.repository.content.WebsiteSettingRepository;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.crm.InquiryRepository;
import com.HimalayanAuto.CFMoto.repository.identity.UserRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.service.WebsiteService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Website Management module implementation.
 *
 * Data rules enforced here (the public website is a pure presentation layer):
 *  - Public motorcycle reads = isWebsitePublished AND status ∈ {AVAILABLE, RESERVED}
 *    AND not soft-deleted. costPrice / notes / purchase data are NEVER mapped.
 *  - Public price = publicPrice override, else sellingPrice when
 *    isPricePublished; basePrice always = sellingPrice so the site can
 *    render the saving badge.
 *  - Structured editorial content (spec rows, colours, galleries) is stored
 *    as JSON TEXT columns; parsing is defensive — corrupt/empty documents
 *    degrade to empty lists, never 500s on the public site.
 *  - Product Attributes (Attribute | Value) are the existing
 *    inventory_items.attributes JSON column, reused as the staff-curated
 *    public table on accessory / spare-part detail pages.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebsiteServiceImpl implements WebsiteService {

    private final MotorcycleRepository motorcycleRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final WebsiteBannerRepository bannerRepository;
    private final WebsiteSectionRepository sectionRepository;
    private final WebsiteSettingRepository settingRepository;
    private final InquiryRepository inquiryRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    // ══════════════════════════════════════════════════════════════════════
    // Public reads
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.PublicWebsiteHome getHomeBundle() {
        WebsiteSetting settings = getOrCreateSettings();
        return new WebsiteDtos.PublicWebsiteHome(
                toPublicSettings(settings),
                bannerRepository.findActiveOrdered().stream().map(this::toPublicBanner).toList(),
                motorcycleRepository.findAll().stream()
                        .filter(this::isPubliclyVisible)
                        .filter(m -> Boolean.TRUE.equals(m.getIsFeatured()))
                        .map(this::toPublicCard)
                        .toList(),
                inventoryItemRepository.findAll().stream()
                        .filter(this::isProductVisible)
                        .filter(i -> Boolean.TRUE.equals(i.getIsFeatured()))
                        .map(this::toPublicProductCard)
                        .toList(),
                sectionRepository.findPublishedByPage(WebsitePage.HOME).stream()
                        .map(this::toPublicSection)
                        .toList()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.PublicMotorcycleCard> listPublishedMotorcycles() {
        return motorcycleRepository.findAll().stream()
                .filter(this::isPubliclyVisible)
                .map(this::toPublicCard)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.PublicMotorcycleDetail getPublishedMotorcycleDetail(UUID id) {
        Motorcycle m = motorcycleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
        if (!isPubliclyVisible(m)) {
            throw new ResourceNotFoundException("Motorcycle", id);
        }
        return new WebsiteDtos.PublicMotorcycleDetail(
                m.getId(),
                brandOf(m), modelOf(m), variantOf(m),
                m.getModelYear(),
                m.getVariant() != null ? m.getVariant().getColor() : null,
                publicPriceOf(m),
                m.getVariant().getSellingPrice(),
                m.getWebsiteDiscountPercent() == null ? 0 : m.getWebsiteDiscountPercent(),
                parseStrings(m.getWebsiteImages()),
                parseStrings(m.getHighlights()),
                m.getTagline(),
                m.getPublicDescription(),
                m.getStatus() == MotorcycleStatus.RESERVED ? "RESERVED" : "AVAILABLE",
                Boolean.TRUE.equals(m.getIsFeatured()),
                m.getHeroImage(),
                m.getOverview(),
                parseStrings(m.getDesignGallery()),
                parseSpecRows(m.getEngineSpecs()),
                parseFeatureItems(m.getFeatures()),
                parseStrings(m.getLifestyleImages()),
                parseColorOptions(m.getColors()),
                parseGroupedSpecRows(m.getTechSpecs())
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.PublicProductCard> listVisibleProducts(String itemType) {
        InventoryItemType type = parseItemType(itemType);
        return inventoryItemRepository.findAll().stream()
                .filter(this::isProductVisible)
                .filter(i -> type == null || i.getItemType() == type)
                .map(this::toPublicProductCard)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.PublicProductDetail getVisibleProductDetail(UUID id) {
        InventoryItem item = inventoryItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));
        if (!isProductVisible(item)) {
            throw new ResourceNotFoundException("InventoryItem", id);
        }
        WebsiteDtos.PublicProductCard card = toPublicProductCard(item);
        return new WebsiteDtos.PublicProductDetail(
                card.id(), card.name(), card.sku(), card.itemType(),
                card.brand(), card.categoryName(), card.subcategoryName(),
                card.price(), card.basePrice(), card.images(),
                card.description(), card.inStock(), card.warrantyMonths(), card.featured(),
                parseAttributeRows(item.getAttributes())
        );
    }

    // ══════════════════════════════════════════════════════════════════════
    // Staff: settings
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.PublicWebsiteSettings getSettings() {
        return toPublicSettings(getOrCreateSettings());
    }

    @Override
    @Transactional
    public WebsiteDtos.PublicWebsiteSettings updateSettings(WebsiteDtos.SettingsRequest request) {
        WebsiteSetting s = getOrCreateSettings();
        if (request.siteTitle() != null) s.setSiteName(request.siteTitle());
        if (request.tagline() != null) s.setTagline(request.tagline());
        if (request.phone() != null) s.setContactPhone(request.phone());
        if (request.email() != null) s.setContactEmail(request.email());
        if (request.address() != null) s.setAddress(request.address());
        if (request.whatsapp() != null) s.setWhatsappNumber(request.whatsapp());
        if (request.facebook() != null) s.setFacebookUrl(request.facebook());
        if (request.instagram() != null) s.setInstagramUrl(request.instagram());
        if (request.youtube() != null) s.setYoutubeUrl(request.youtube());
        if (request.tiktok() != null) s.setTiktokUrl(request.tiktok());
        if (request.sitePublished() != null) s.setSitePublished(request.sitePublished());
        return toPublicSettings(settingRepository.save(s));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Staff: hero banners
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.PublicBanner> listBanners() {
        return bannerRepository.findAllOrdered().stream().map(this::toPublicBanner).toList();
    }

    @Override
    @Transactional
    public WebsiteDtos.PublicBanner createBanner(WebsiteDtos.BannerRequest request) {
        WebsiteBanner banner = new WebsiteBanner();
        applyBanner(banner, request);
        return toPublicBanner(bannerRepository.save(banner));
    }

    @Override
    @Transactional
    public WebsiteDtos.PublicBanner updateBanner(UUID id, WebsiteDtos.BannerRequest request) {
        WebsiteBanner banner = bannerRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("WebsiteBanner", id));
        applyBanner(banner, request);
        return toPublicBanner(bannerRepository.save(banner));
    }

    @Override
    @Transactional
    public void deleteBanner(UUID id) {
        WebsiteBanner banner = bannerRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("WebsiteBanner", id));
        banner.setDeletedAt(java.time.Instant.now());
        bannerRepository.save(banner);
    }

    private void applyBanner(WebsiteBanner banner, WebsiteDtos.BannerRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new BusinessException("BANNER_TITLE_REQUIRED", "Banner title is required");
        }
        if (request.imageUrl() == null || request.imageUrl().isBlank()) {
            throw new BusinessException("BANNER_IMAGE_REQUIRED", "Banner image is required");
        }
        banner.setTitle(request.title().trim());
        banner.setSubtitle(trimOrNull(request.subtitle()));
        banner.setImageUrl(request.imageUrl().trim());
        banner.setCtaLabel(trimOrNull(request.ctaLabel()));
        banner.setCtaView(trimOrNull(request.ctaView()));
        banner.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        banner.setIsActive(request.isActive() == null || request.isActive());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Staff: page sections
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.PublicSection> listSections(String page) {
        WebsitePage p = parsePage(page);
        List<WebsiteSection> sections = p == null
                ? sectionRepository.findAll().stream().filter(s -> s.getDeletedAt() == null).toList()
                : sectionRepository.findAllByPage(p);
        return sections.stream().map(this::toPublicSection).toList();
    }

    @Override
    @Transactional
    public WebsiteDtos.PublicSection createSection(WebsiteDtos.SectionRequest request) {
        WebsiteSection section = new WebsiteSection();
        applySection(section, request);
        return toPublicSection(sectionRepository.save(section));
    }

    @Override
    @Transactional
    public WebsiteDtos.PublicSection updateSection(UUID id, WebsiteDtos.SectionRequest request) {
        WebsiteSection section = sectionRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("WebsiteSection", id));
        applySection(section, request);
        return toPublicSection(sectionRepository.save(section));
    }

    @Override
    @Transactional
    public void deleteSection(UUID id) {
        WebsiteSection section = sectionRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("WebsiteSection", id));
        section.setDeletedAt(java.time.Instant.now());
        sectionRepository.save(section);
    }

    private void applySection(WebsiteSection section, WebsiteDtos.SectionRequest request) {
        if (request.sectionKey() == null || request.sectionKey().isBlank()) {
            throw new BusinessException("SECTION_KEY_REQUIRED", "Section key is required");
        }
        WebsitePage page = parsePage(request.page());
        if (page == null) {
            throw new BusinessException("SECTION_PAGE_INVALID", "Unknown page: " + request.page());
        }
        section.setPage(page);
        section.setSectionKey(request.sectionKey().trim().toLowerCase(Locale.ROOT));
        section.setTitle(trimOrNull(request.title()));
        section.setBody(trimOrNull(request.body()));
        section.setImageUrl(trimOrNull(request.imageUrl()));
        section.setCtaLabel(trimOrNull(request.ctaLabel()));
        section.setCtaUrl(trimOrNull(request.ctaUrl()));
        section.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        section.setIsPublished(request.isPublished() != null && request.isPublished());
    }

    // ══════════════════════════════════════════════════════════════════════
    // Staff: motorcycle website content (the 8-chapter editor)
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.MotorcycleContentView> listMotorcycleContent() {
        return motorcycleRepository.findAll().stream()
                .filter(m -> m.getDeletedAt() == null)
                .map(this::toContentView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.MotorcycleContentView getMotorcycleContent(UUID id) {
        return toContentView(loadMotorcycle(id));
    }

    @Override
    @Transactional
    public WebsiteDtos.MotorcycleContentView saveMotorcycleContent(UUID id, WebsiteDtos.MotorcycleContentRequest request) {
        Motorcycle m = loadMotorcycle(id);

        if (request.published() != null) m.setIsWebsitePublished(request.published());
        if (request.featured() != null) m.setIsFeatured(request.featured());
        if (request.publicPrice() != null) m.setPublicPrice(request.publicPrice());
        if (request.discountPercent() != null) {
            if (request.discountPercent() < 0 || request.discountPercent() > 90) {
                throw new BusinessException("INVALID_DISCOUNT", "Website discount must be between 0 and 90 percent");
            }
            m.setWebsiteDiscountPercent(request.discountPercent());
        }
        if (request.heroImage() != null) m.setHeroImage(trimOrNull(request.heroImage()));
        if (request.tagline() != null) m.setTagline(trimOrNull(request.tagline()));
        if (request.overview() != null) m.setOverview(trimOrNull(request.overview()));
        if (request.description() != null) m.setPublicDescription(trimOrNull(request.description()));

        if (request.images() != null) m.setWebsiteImages(writeJson(cleanUrls(request.images())));
        if (request.designGallery() != null) m.setDesignGallery(writeJson(cleanUrls(request.designGallery())));
        if (request.engineSpecs() != null) m.setEngineSpecs(writeJson(request.engineSpecs()));
        if (request.features() != null) m.setFeatures(writeJson(request.features()));
        if (request.lifestyleImages() != null) m.setLifestyleImages(writeJson(cleanUrls(request.lifestyleImages())));
        if (request.colors() != null) m.setColors(writeJson(request.colors()));
        if (request.techSpecs() != null) m.setTechSpecs(writeJson(request.techSpecs()));
        if (request.highlights() != null) m.setHighlights(writeJson(cleanStrings(request.highlights())));

        return toContentView(motorcycleRepository.save(m));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Staff: product website content (photos, price override, attributes)
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.ProductContentView> listProductContent(String itemType) {
        InventoryItemType type = parseItemType(itemType);
        return inventoryItemRepository.findAll().stream()
                .filter(i -> i.getDeletedAt() == null)
                .filter(i -> type == null || i.getItemType() == type)
                .map(this::toProductContentView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.ProductContentView getProductContent(UUID id) {
        return toProductContentView(loadItem(id));
    }

    @Override
    @Transactional
    public WebsiteDtos.ProductContentView saveProductContent(UUID id, WebsiteDtos.ProductContentRequest request) {
        InventoryItem item = loadItem(id);

        if (request.published() != null) item.setIsPublished(request.published());
        if (request.featured() != null) item.setIsFeatured(request.featured());
        if (request.publicPrice() != null) {
            if (item.getSellingPrice() != null && request.publicPrice().compareTo(item.getSellingPrice()) > 0) {
                throw new BusinessException("INVALID_PUBLIC_PRICE",
                        "Website price cannot exceed the selling price");
            }
            item.setPublicPrice(request.publicPrice());
        }
        if (request.images() != null) item.setWebsiteImages(writeJson(cleanUrls(request.images())));
        if (request.attributes() != null) item.setAttributes(writeJson(request.attributes()));

        return toProductContentView(inventoryItemRepository.save(item));
    }

    // ══════════════════════════════════════════════════════════════════════
    // Mapping helpers
    // ══════════════════════════════════════════════════════════════════════

    private Motorcycle loadMotorcycle(UUID id) {
        Motorcycle m = motorcycleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Motorcycle", id));
        if (m.getDeletedAt() != null) throw new ResourceNotFoundException("Motorcycle", id);
        return m;
    }

    private InventoryItem loadItem(UUID id) {
        InventoryItem i = inventoryItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));
        if (i.getDeletedAt() != null) throw new ResourceNotFoundException("InventoryItem", id);
        return i;
    }

    private boolean isPubliclyVisible(Motorcycle m) {
        return m.getDeletedAt() == null
                && Boolean.TRUE.equals(m.getIsWebsitePublished())
                && (m.getStatus() == MotorcycleStatus.AVAILABLE || m.getStatus() == MotorcycleStatus.RESERVED);
    }

    private boolean isProductVisible(InventoryItem i) {
        return i.getDeletedAt() == null && Boolean.TRUE.equals(i.getIsPublished());
    }

    private String brandOf(Motorcycle m) {
        MotorcycleModel model = modelOf2(m);
        return model != null && model.getBrand() != null ? model.getBrand().getName() : null;
    }

    private String modelOf(Motorcycle m) {
        MotorcycleModel model = modelOf2(m);
        return model != null ? model.getName() : null;
    }

    private MotorcycleModel modelOf2(Motorcycle m) {
        return m.getVariant() != null ? m.getVariant().getModel() : null;
    }

    private String variantOf(Motorcycle m) {
        return m.getVariant() != null ? m.getVariant().getName() : null;
    }

    /** Website price: publicPrice override wins; else sellingPrice if published. */
    private BigDecimal publicPriceOf(Motorcycle m) {
        if (m.getPublicPrice() != null) return m.getPublicPrice();
        if (Boolean.TRUE.equals(m.getIsPricePublished())) return m.getVariant().getSellingPrice();
        return null;
    }

    private WebsiteDtos.PublicMotorcycleCard toPublicCard(Motorcycle m) {
        return new WebsiteDtos.PublicMotorcycleCard(
                m.getId(),
                brandOf(m), modelOf(m), variantOf(m),
                m.getModelYear(),
                m.getVariant() != null ? m.getVariant().getColor() : null,
                publicPriceOf(m),
                m.getVariant().getSellingPrice(),
                m.getWebsiteDiscountPercent() == null ? 0 : m.getWebsiteDiscountPercent(),
                parseStrings(m.getWebsiteImages()),
                parseStrings(m.getHighlights()),
                m.getTagline(),
                m.getPublicDescription(),
                m.getStatus() == MotorcycleStatus.RESERVED ? "RESERVED" : "AVAILABLE",
                Boolean.TRUE.equals(m.getIsFeatured())
        );
    }

    private WebsiteDtos.PublicProductCard toPublicProductCard(InventoryItem i) {
        // Website photos fall back to the single inventory photo when the
        // staff gallery has not been curated yet.
        List<String> images = parseStrings(i.getWebsiteImages());
        if (images.isEmpty() && i.getImageUrl() != null && !i.getImageUrl().isBlank()) {
            images = List.of(i.getImageUrl());
        }
        return new WebsiteDtos.PublicProductCard(
                i.getId(),
                i.getName(),
                i.getSku(),
                i.getItemType() == null ? null : i.getItemType().name(),
                i.getBrand() != null ? i.getBrand().getName() : null,
                i.getCategory() != null ? i.getCategory().getDisplayName() : null,
                i.getSubcategory() != null ? i.getSubcategory().getDisplayName() : null,
                i.getPublicPrice() != null ? i.getPublicPrice() : i.getSellingPrice(),
                i.getSellingPrice(),
                images,
                i.getDescription(),
                i.getQtyOnHand() != null && i.getQtyOnHand() > 0,
                i.getWarrantyMonths(),
                Boolean.TRUE.equals(i.getIsFeatured())
        );
    }

    private WebsiteDtos.MotorcycleContentView toContentView(Motorcycle m) {
        return new WebsiteDtos.MotorcycleContentView(
                m.getId(),
                m.getStockId(),
                brandOf(m), modelOf(m), variantOf(m),
                m.getModelYear(),
                m.getStatus() == null ? null : m.getStatus().name(),
                m.getVariant().getSellingPrice(),
                Boolean.TRUE.equals(m.getIsWebsitePublished()),
                Boolean.TRUE.equals(m.getIsFeatured()),
                m.getPublicPrice(),
                m.getWebsiteDiscountPercent() == null ? 0 : m.getWebsiteDiscountPercent(),
                m.getHeroImage(),
                m.getTagline(),
                m.getOverview(),
                parseStrings(m.getWebsiteImages()),
                parseStrings(m.getDesignGallery()),
                parseSpecRows(m.getEngineSpecs()),
                parseFeatureItems(m.getFeatures()),
                parseStrings(m.getLifestyleImages()),
                parseColorOptions(m.getColors()),
                parseGroupedSpecRows(m.getTechSpecs()),
                parseStrings(m.getHighlights()),
                m.getPublicDescription()
        );
    }

    private WebsiteDtos.ProductContentView toProductContentView(InventoryItem i) {
        List<String> images = parseStrings(i.getWebsiteImages());
        if (images.isEmpty() && i.getImageUrl() != null && !i.getImageUrl().isBlank()) {
            images = List.of(i.getImageUrl());
        }
        return new WebsiteDtos.ProductContentView(
                i.getId(),
                i.getSku(),
                i.getName(),
                i.getItemType() == null ? null : i.getItemType().name(),
                i.getBrand() != null ? i.getBrand().getName() : null,
                i.getSellingPrice(),
                Boolean.TRUE.equals(i.getIsPublished()),
                Boolean.TRUE.equals(i.getIsFeatured()),
                i.getPublicPrice(),
                images,
                parseAttributeRows(i.getAttributes())
        );
    }

    private WebsiteDtos.PublicBanner toPublicBanner(WebsiteBanner b) {
        return new WebsiteDtos.PublicBanner(
                b.getId(), b.getTitle(), b.getSubtitle(), b.getImageUrl(),
                b.getCtaLabel(), b.getCtaView(), b.getSortOrder()
        );
    }

    private WebsiteDtos.PublicSection toPublicSection(WebsiteSection s) {
        return new WebsiteDtos.PublicSection(
                s.getId(), s.getSectionKey(), s.getTitle(), s.getBody(),
                s.getImageUrl(), s.getCtaLabel(), s.getCtaUrl(), s.getSortOrder()
        );
    }

    private WebsiteDtos.PublicWebsiteSettings toPublicSettings(WebsiteSetting s) {
        return new WebsiteDtos.PublicWebsiteSettings(
                s.getSiteName(),
                s.getTagline(),
                s.getContactPhone(),
                s.getContactEmail(),
                s.getAddress(),
                s.getWhatsappNumber(),
                s.getFacebookUrl(),
                s.getInstagramUrl(),
                s.getYoutubeUrl(),
                s.getTiktokUrl(),
                Boolean.TRUE.equals(s.getSitePublished())
        );
    }

    /** Lazily creates the single settings row. */
    private WebsiteSetting getOrCreateSettings() {
        List<WebsiteSetting> rows = settingRepository.findAll();
        if (!rows.isEmpty()) return rows.get(0);
        WebsiteSetting s = new WebsiteSetting();
        s.setSitePublished(true); // fresh dev instance: site visible by default
        return settingRepository.save(s);
    }

    // ══════════════════════════════════════════════════════════════════════
    // Staff: HimalayanAuto-Frontend management contract
    // (shapes mirror src/lib/types.ts of the staff app — see WebsiteDtos)
    // ══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.StaffOverview staffOverview() {
        List<Motorcycle> motorcycles = motorcycleRepository.findAll().stream()
                .filter(m -> m.getDeletedAt() == null).toList();
        List<InventoryItem> products = inventoryItemRepository.findAll().stream()
                .filter(i -> i.getDeletedAt() == null).toList();
        List<Inquiry> inquiries = inquiryRepository.findAll().stream()
                .filter(i -> i.getDeletedAt() == null).toList();

        long publishedMotorcycles = motorcycles.stream().filter(this::isPubliclyVisible).count();
        long featuredMotorcycles = motorcycles.stream()
                .filter(this::isPubliclyVisible)
                .filter(m -> Boolean.TRUE.equals(m.getIsFeatured())).count();
        long visibleProducts = products.stream().filter(this::isProductVisible).count();
        long featuredProducts = products.stream()
                .filter(this::isProductVisible)
                .filter(i -> Boolean.TRUE.equals(i.getIsFeatured())).count();
        long activeBanners = bannerRepository.findActiveOrdered().size();
        long publishedSections = sectionRepository.findAll().stream()
                .filter(s -> s.getDeletedAt() == null && Boolean.TRUE.equals(s.getIsPublished())).count();
        long newInquiries = inquiries.stream().filter(i -> i.getStatus() == InquiryStatus.NEW).count();
        long openInquiries = inquiries.stream().filter(i -> STAFF_OPEN_BACKEND.contains(i.getStatus())).count();

        List<WebsiteDtos.StaffInquiry> recent = inquiries.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .limit(6)
                .map(this::toStaffInquiry)
                .toList();

        List<WebsiteDtos.StaffTopMotorcycle> top = motorcycles.stream()
                .filter(this::isPubliclyVisible)
                .limit(5)
                .map(this::toStaffTopMotorcycle)
                .toList();

        return new WebsiteDtos.StaffOverview(
                new WebsiteDtos.StaffOverviewStats(
                        publishedMotorcycles, featuredMotorcycles, visibleProducts, featuredProducts,
                        activeBanners, publishedSections, newInquiries, openInquiries,
                        inquiries.size(), Boolean.TRUE.equals(getOrCreateSettings().getSitePublished())),
                recent, top);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.StaffMotorcycle> staffListMotorcycles(String search, String status, Boolean featured) {
        return motorcycleRepository.findAll().stream()
                .filter(m -> m.getDeletedAt() == null)
                .filter(m -> status == null || status.isBlank()
                        || websiteStatusOf(m).equalsIgnoreCase(status.trim()))
                .filter(m -> featured == null || Boolean.TRUE.equals(m.getIsFeatured()) == featured)
                .filter(m -> matchesMotorcycleSearch(m, search))
                .map(this::toStaffMotorcycle)
                .toList();
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffMotorcycle staffPatchMotorcycle(WebsiteDtos.StaffMotorcyclePatch patch) {
        if (patch.id() == null) {
            throw new BusinessException("MOTORCYCLE_ID_REQUIRED", "Patch payload requires an id");
        }
        Motorcycle m = loadMotorcycle(patch.id());

        if (patch.websiteStatus() != null) {
            boolean publish = "PUBLISHED".equalsIgnoreCase(patch.websiteStatus().trim());
            m.setIsWebsitePublished(publish);
            if (publish) m.setWebsitePublishedAt(java.time.Instant.now());
        }
        if (patch.websiteFeatured() != null) m.setIsFeatured(patch.websiteFeatured());
        if (patch.websiteDescription() != null) m.setPublicDescription(trimOrNull(patch.websiteDescription()));
        if (patch.websiteImages() != null) m.setWebsiteImages(writeJson(cleanUrls(patch.websiteImages())));
        if (patch.websiteHighlights() != null) m.setHighlights(writeJson(cleanStrings(patch.websiteHighlights())));
        if (patch.websitePrice() != null) m.setPublicPrice(patch.websitePrice());
        if (patch.websiteDiscountPercent() != null) {
            if (patch.websiteDiscountPercent() < 0 || patch.websiteDiscountPercent() > 90) {
                throw new BusinessException("INVALID_DISCOUNT", "Website discount must be between 0 and 90 percent");
            }
            m.setWebsiteDiscountPercent(patch.websiteDiscountPercent());
        }
        if (patch.websiteHeroImage() != null) m.setHeroImage(trimOrNull(patch.websiteHeroImage()));
        if (patch.websiteTagline() != null) m.setTagline(trimOrNull(patch.websiteTagline()));
        if (patch.websiteOverview() != null) m.setOverview(trimOrNull(patch.websiteOverview()));
        if (patch.websiteDesignGallery() != null) m.setDesignGallery(writeJson(cleanUrls(patch.websiteDesignGallery())));
        if (patch.websiteEngineSpecs() != null) m.setEngineSpecs(writeJson(patch.websiteEngineSpecs()));
        if (patch.websiteFeatures() != null) m.setFeatures(writeJson(patch.websiteFeatures()));
        if (patch.websiteLifestyleImages() != null) m.setLifestyleImages(writeJson(cleanUrls(patch.websiteLifestyleImages())));
        if (patch.websiteColors() != null) m.setColors(writeJson(patch.websiteColors()));
        if (patch.websiteTechSpecs() != null) m.setTechSpecs(writeJson(patch.websiteTechSpecs()));

        return toStaffMotorcycle(motorcycleRepository.save(m));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.StaffProduct> staffListProducts(String search, String category, Boolean visible) {
        return inventoryItemRepository.findAll().stream()
                .filter(i -> i.getDeletedAt() == null)
                .filter(i -> visible == null || Boolean.TRUE.equals(i.getIsPublished()) == visible)
                .filter(i -> matchesStaffProductCategory(i, category))
                .filter(i -> search == null || search.isBlank()
                        || i.getName().toLowerCase().contains(search.trim().toLowerCase())
                        || i.getSku().toLowerCase().contains(search.trim().toLowerCase()))
                .map(this::toStaffProduct)
                .toList();
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffProduct staffPatchProduct(WebsiteDtos.StaffProductPatch patch) {
        if (patch.id() == null) {
            throw new BusinessException("PRODUCT_ID_REQUIRED", "Patch payload requires an id");
        }
        InventoryItem item = loadItem(patch.id());
        if (patch.websiteVisible() != null) item.setIsPublished(patch.websiteVisible());
        if (patch.websiteFeatured() != null) item.setIsFeatured(patch.websiteFeatured());
        if (patch.websiteDescription() != null) item.setDescription(trimOrNull(patch.websiteDescription()));
        if (patch.websiteImages() != null) item.setWebsiteImages(writeJson(cleanUrls(patch.websiteImages())));
        if (patch.websitePrice() != null) {
            if (item.getSellingPrice() != null && patch.websitePrice().compareTo(item.getSellingPrice()) > 0) {
                throw new BusinessException("INVALID_PUBLIC_PRICE",
                        "Website price cannot exceed the selling price");
            }
            item.setPublicPrice(patch.websitePrice());
        }
        if (patch.attributes() != null) {
            item.setAttributes(writeJson(patch.attributes()));
        }
        return toStaffProduct(inventoryItemRepository.save(item));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.StaffBanner> staffListBanners() {
        return bannerRepository.findAllOrdered().stream().map(this::toStaffBanner).toList();
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffBanner staffCreateBanner(WebsiteDtos.StaffBannerPatch patch) {
        WebsiteBanner banner = new WebsiteBanner();
        applyStaffBanner(banner, patch);
        return toStaffBanner(bannerRepository.save(banner));
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffBanner staffUpdateBanner(WebsiteDtos.StaffBannerPatch patch) {
        if (patch.id() == null) {
            throw new BusinessException("BANNER_ID_REQUIRED", "Banner update requires an id");
        }
        WebsiteBanner banner = bannerRepository.findByIdAndDeletedAtIsNull(patch.id())
                .orElseThrow(() -> new ResourceNotFoundException("WebsiteBanner", patch.id()));
        applyStaffBanner(banner, patch);
        return toStaffBanner(bannerRepository.save(banner));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebsiteDtos.StaffSection> staffListSections(String page) {
        WebsitePage p = parsePage(page);
        List<WebsiteSection> sections = p == null
                ? sectionRepository.findAll().stream().filter(s -> s.getDeletedAt() == null).toList()
                : sectionRepository.findAllByPage(p);
        return sections.stream().map(this::toStaffSection).toList();
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffSection staffCreateSection(WebsiteDtos.StaffSectionPatch patch) {
        WebsiteSection section = new WebsiteSection();
        applyStaffSection(section, patch, true);
        return toStaffSection(sectionRepository.save(section));
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffSection staffUpdateSection(WebsiteDtos.StaffSectionPatch patch) {
        if (patch.id() == null) {
            throw new BusinessException("SECTION_ID_REQUIRED", "Section update requires an id");
        }
        WebsiteSection section = sectionRepository.findByIdAndDeletedAtIsNull(patch.id())
                .orElseThrow(() -> new ResourceNotFoundException("WebsiteSection", patch.id()));
        applyStaffSection(section, patch, false);
        return toStaffSection(sectionRepository.save(section));
    }

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.StaffSetting staffGetSettings() {
        return toStaffSetting(getOrCreateSettings());
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffSetting staffUpdateSettings(WebsiteDtos.StaffSettingsPatch patch) {
        WebsiteSetting s = getOrCreateSettings();
        if (patch.siteTitle() != null && !patch.siteTitle().isBlank()) s.setSiteName(patch.siteTitle().trim());
        if (patch.tagline() != null) s.setTagline(trimOrNull(patch.tagline()));
        if (patch.phone() != null) s.setContactPhone(trimOrNull(patch.phone()));
        if (patch.email() != null) s.setContactEmail(trimOrNull(patch.email()));
        if (patch.address() != null) s.setAddress(trimOrNull(patch.address()));
        if (patch.facebook() != null) s.setFacebookUrl(trimOrNull(patch.facebook()));
        if (patch.instagram() != null) s.setInstagramUrl(trimOrNull(patch.instagram()));
        if (patch.sitePublished() != null) s.setSitePublished(patch.sitePublished());
        return toStaffSetting(settingRepository.save(s));
    }

    @Override
    @Transactional(readOnly = true)
    public WebsiteDtos.StaffInquiryList staffListInquiries(String status, String type, String search) {
        List<Inquiry> all = inquiryRepository.findAll().stream()
                .filter(i -> i.getDeletedAt() == null).toList();

        InquiryStatus statusEnum = mapStaffStatusToBackend(status);
        List<WebsiteDtos.StaffInquiry> items = all.stream()
                .filter(i -> statusEnum == null || i.getStatus() == statusEnum)
                .filter(i -> type == null || type.isBlank()
                        || (i.getSubjectType() != null && i.getSubjectType().equalsIgnoreCase(type.trim())))
                .filter(i -> matchesInquirySearch(i, search))
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(this::toStaffInquiry)
                .toList();

        return new WebsiteDtos.StaffInquiryList(items, inquiryCountsOf(all));
    }

    @Override
    @Transactional
    public WebsiteDtos.StaffInquiry staffPatchInquiry(WebsiteDtos.StaffInquiryPatch patch) {
        if (patch.id() == null) {
            throw new BusinessException("INQUIRY_ID_REQUIRED", "Patch payload requires an id");
        }
        Inquiry inquiry = inquiryRepository.findById(patch.id())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", patch.id()));
        if (inquiry.getDeletedAt() != null) throw new ResourceNotFoundException("Inquiry", patch.id());

        InquiryStatus mapped = mapStaffStatusToBackend(patch.status());
        if (mapped != null) {
            inquiry.setStatus(mapped);
            if (mapped == InquiryStatus.ACKNOWLEDGED && inquiry.getAcknowledgedAt() == null) {
                inquiry.setAcknowledgedAt(java.time.Instant.now());
            }
        }
        if (patch.internalNotes() != null) {
            inquiry.setOutcomeNotes(patch.internalNotes().isBlank() ? null : patch.internalNotes().trim());
        }
        Inquiry saved = inquiryRepository.save(inquiry);
        return toStaffInquiry(saved);
    }

    @Override
    @Transactional
    public void staffDeleteInquiry(UUID id) {
        Inquiry inquiry = inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry", id));
        if (inquiry.getDeletedAt() != null) throw new ResourceNotFoundException("Inquiry", id);
        inquiry.setDeletedAt(java.time.Instant.now());
        inquiryRepository.save(inquiry);
    }

    /** Inquiry funnel counts keyed by the staff status tabs. */
    private WebsiteDtos.InquiryCounts inquiryCountsOf(List<Inquiry> all) {
        return new WebsiteDtos.InquiryCounts(
                (int) all.stream().filter(i -> i.getStatus() == InquiryStatus.NEW).count(),
                (int) all.stream().filter(i ->
                        i.getStatus() == InquiryStatus.ACKNOWLEDGED || i.getStatus() == InquiryStatus.IN_PROGRESS).count(),
                (int) all.stream().filter(i -> i.getStatus() == InquiryStatus.TEST_RIDE_BOOKED).count(),
                (int) all.stream().filter(i -> i.getStatus() == InquiryStatus.CONVERTED).count(),
                (int) all.stream().filter(i -> STAFF_CLOSED_BACKEND.contains(i.getStatus())).count(),
                all.size());
    }

    // ─── Staff mapping helpers ────────────────────────────────────────────

    private static final java.util.Set<InquiryStatus> STAFF_OPEN_BACKEND = java.util.Set.of(
            InquiryStatus.NEW, InquiryStatus.ACKNOWLEDGED, InquiryStatus.IN_PROGRESS, InquiryStatus.TEST_RIDE_BOOKED);

    private static final java.util.Set<InquiryStatus> STAFF_CLOSED_BACKEND = java.util.Set.of(
            InquiryStatus.LOST, InquiryStatus.LOST_TO_COMPETITOR);

    /** Backend InquiryStatus → staff funnel status string. */
    private String staffStatusOf(InquiryStatus status) {
        if (status == null) return "NEW";
        return switch (status) {
            case NEW -> "NEW";
            case ACKNOWLEDGED, IN_PROGRESS -> "CONTACTED";
            case TEST_RIDE_BOOKED -> "TEST_SCHEDULED";
            case CONVERTED -> "CONVERTED";
            default -> "CLOSED";
        };
    }

    /** Staff funnel status string → backend InquiryStatus (null = no change). */
    private InquiryStatus mapStaffStatusToBackend(String staffStatus) {
        if (staffStatus == null || staffStatus.isBlank()) return null;
        return switch (staffStatus.trim().toUpperCase(Locale.ROOT)) {
            case "NEW" -> InquiryStatus.NEW;
            case "CONTACTED" -> InquiryStatus.ACKNOWLEDGED;
            case "TEST_SCHEDULED" -> InquiryStatus.TEST_RIDE_BOOKED;
            case "CONVERTED" -> InquiryStatus.CONVERTED;
            case "CLOSED" -> InquiryStatus.LOST;
            default -> throw new BusinessException("INVALID_INQUIRY_STATUS",
                    "Unknown inquiry status: " + staffStatus);
        };
    }

    private String websiteStatusOf(Motorcycle m) {
        return Boolean.TRUE.equals(m.getIsWebsitePublished()) ? "PUBLISHED" : "UNPUBLISHED";
    }

    private boolean matchesMotorcycleSearch(Motorcycle m, String search) {
        if (search == null || search.isBlank()) return true;
        String q = search.trim().toLowerCase();
        MotorcycleModel model = modelOf2(m);
        String brand = model != null && model.getBrand() != null ? model.getBrand().getName() : "";
        String modelName = model != null ? model.getName() : "";
        String variantName = m.getVariant() != null ? m.getVariant().getName() : "";
        return (m.getStockId() != null && m.getStockId().toLowerCase().contains(q))
                || brand.toLowerCase().contains(q) || modelName.toLowerCase().contains(q)
                || variantName.toLowerCase().contains(q)
                || (m.getVin() != null && m.getVin().toLowerCase().contains(q));
    }

    private boolean matchesStaffProductCategory(InventoryItem i, String category) {
        if (category == null || category.isBlank()) return true;
        String c = category.trim().toUpperCase(Locale.ROOT);
        if ("PART".equals(c)) c = "SPARE_PART";
        try {
            return i.getItemType() == InventoryItemType.valueOf(c);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean matchesInquirySearch(Inquiry i, String search) {
        if (search == null || search.isBlank()) return true;
        String q = search.trim().toLowerCase();
        Customer c = i.getCustomerId() != null
                ? customerRepository.findById(i.getCustomerId()).orElse(null) : null;
        return (c != null && ((c.getName() != null && c.getName().toLowerCase().contains(q))
                || (c.getPhone() != null && c.getPhone().contains(q))))
                || (i.getMessage() != null && i.getMessage().toLowerCase().contains(q));
    }

    private WebsiteDtos.StaffMotorcycle toStaffMotorcycle(Motorcycle m) {
        MotorcycleModel model = modelOf2(m);
        BigDecimal displacement = model != null ? model.getDisplacement() : null;
        return new WebsiteDtos.StaffMotorcycle(
                m.getId(),
                m.getStockId(),
                brandOf(m), modelOf(m), variantOf(m),
                m.getModelYear(), m.getModelYear(),
                displacement,
                m.getVariant() != null ? m.getVariant().getColor() : null,
                m.getVin(), m.getEngineNo(), m.getRegNo(),
                m.getCostPrice(), m.getVariant().getSellingPrice(),
                m.getWebsiteDiscountPercent() == null ? 0 : m.getWebsiteDiscountPercent(),
                m.getStatus() == null ? null : m.getStatus().name(),
                m.getIsPricePublished(),
                m.getPurchaseDate(),
                m.getNotes(),
                m.getCreatedAt(),
                websiteStatusOf(m),
                Boolean.TRUE.equals(m.getIsFeatured()),
                m.getPublicDescription(),
                m.getWebsiteImages(),
                m.getHighlights(),
                m.getPublicPrice(),
                m.getWebsiteDiscountPercent() == null ? 0 : m.getWebsiteDiscountPercent(),
                m.getWebsitePublishedAt(),
                m.getHeroImage(),
                m.getTagline(),
                m.getOverview(),
                m.getDesignGallery(),
                m.getEngineSpecs(),
                m.getFeatures(),
                m.getLifestyleImages(),
                m.getColors(),
                m.getTechSpecs()
        );
    }

    private WebsiteDtos.StaffProduct toStaffProduct(InventoryItem i) {
        return new WebsiteDtos.StaffProduct(
                i.getId(),
                i.getName(),
                i.getSku(),
                i.getItemType() == InventoryItemType.SPARE_PART ? "PART" : "ACCESSORY",
                i.getSubcategory() != null ? i.getSubcategory().getDisplayName() : null,
                i.getBrand() != null ? i.getBrand().getName() : null,
                i.getSize(),
                null,
                i.getWarrantyMonths(),
                i.getDescription(),
                "pcs",
                "",
                "",
                i.getCostPrice(),
                i.getSellingPrice(),
                "NONE",
                BigDecimal.ZERO,
                i.getMinPrice(),
                i.getQtyOnHand() == null ? 0 : i.getQtyOnHand(),
                i.getMinStock() == null ? 0 : i.getMinStock(),
                i.getLocation(),
                Boolean.TRUE.equals(i.getIsPublished()) ? "ACTIVE" : "ARCHIVED",
                i.getDefaultSupplier() != null ? i.getDefaultSupplier().getId().toString() : null,
                i.getCreatedAt(),
                Boolean.TRUE.equals(i.getIsPublished()),
                Boolean.TRUE.equals(i.getIsFeatured()),
                i.getDescription(),
                i.getWebsiteImages(),
                i.getPublicPrice(),
                i.getAttributes()
        );
    }

    private WebsiteDtos.StaffBanner toStaffBanner(WebsiteBanner b) {
        return new WebsiteDtos.StaffBanner(
                b.getId(), b.getTitle(), b.getSubtitle(), b.getImageUrl(),
                b.getCtaLabel(), b.getCtaView(), b.getSortOrder(),
                Boolean.TRUE.equals(b.getIsActive()), b.getCreatedAt(), b.getUpdatedAt());
    }

    private WebsiteDtos.StaffSection toStaffSection(WebsiteSection s) {
        return new WebsiteDtos.StaffSection(
                s.getId(), s.getSectionKey(), s.getPage().name(), s.getTitle(), s.getBody(),
                s.getImageUrl(), s.getCtaLabel(), s.getCtaUrl(), s.getSortOrder(),
                Boolean.TRUE.equals(s.getIsPublished()), null, s.getCreatedAt(), s.getUpdatedAt());
    }

    private WebsiteDtos.StaffSetting toStaffSetting(WebsiteSetting s) {
        return new WebsiteDtos.StaffSetting(
                s.getId(), s.getSiteName(), s.getTagline(), s.getContactPhone(), s.getContactEmail(),
                s.getAddress(), s.getFacebookUrl(), s.getInstagramUrl(),
                Boolean.TRUE.equals(s.getSitePublished()), null, s.getUpdatedAt());
    }

    private WebsiteDtos.StaffTopMotorcycle toStaffTopMotorcycle(Motorcycle m) {
        return new WebsiteDtos.StaffTopMotorcycle(
                m.getId(), brandOf(m), modelOf(m), m.getModelYear(),
                m.getVariant() != null ? m.getVariant().getColor() : null,
                variantOf(m), m.getVariant().getSellingPrice(),  m.getPublicPrice(),
                m.getWebsiteDiscountPercent() == null ? 0 : m.getWebsiteDiscountPercent(),
                websiteStatusOf(m), Boolean.TRUE.equals(m.getIsFeatured()));
    }

    private WebsiteDtos.StaffInquiry toStaffInquiry(Inquiry i) {
        Customer customer = i.getCustomerId() != null
                ? customerRepository.findById(i.getCustomerId()).orElse(null) : null;
        String handledBy = i.getAssignedTo() != null
                ? userRepository.findById(i.getAssignedTo()).map(User::getFullName).orElse(null) : null;

        WebsiteDtos.MotorcycleRef motoRef = null;
        if (i.getMotorcycleId() != null) {
            Motorcycle m = motorcycleRepository.findById(i.getMotorcycleId()).orElse(null);
            if (m != null) {
                motoRef = new WebsiteDtos.MotorcycleRef(m.getId(), brandOf(m), modelOf(m),
                        m.getVariant() != null ? m.getVariant().getColor() : null, m.getModelYear());
            }
        }

        return new WebsiteDtos.StaffInquiry(
                i.getId(),
                "INQ-" + i.getId().toString().substring(0, 8).toUpperCase(Locale.ROOT),
                i.getSubjectType() == null ? "GENERAL" : i.getSubjectType().toUpperCase(Locale.ROOT),
                customer != null ? customer.getName() : null,
                customer != null ? customer.getPhone() : null,
                customer != null ? customer.getEmail() : null,
                i.getMessage(),
                i.getMotorcycleId(), motoRef,
                null, null,
                staffStatusOf(i.getStatus()),
                i.getOutcomeNotes(),
                handledBy,
                i.getChannel() == null ? null : i.getChannel().name(),
                i.getCreatedAt(), i.getUpdatedAt());
    }

    private void applyStaffBanner(WebsiteBanner banner, WebsiteDtos.StaffBannerPatch patch) {
        if (patch.title() == null || patch.title().isBlank()) {
            throw new BusinessException("BANNER_TITLE_REQUIRED", "Banner title is required");
        }
        if (patch.imageUrl() == null || patch.imageUrl().isBlank()) {
            throw new BusinessException("BANNER_IMAGE_REQUIRED", "Banner image is required");
        }
        banner.setTitle(patch.title().trim());
        banner.setSubtitle(trimOrNull(patch.subtitle()));
        banner.setImageUrl(patch.imageUrl().trim());
        banner.setCtaLabel(trimOrNull(patch.ctaLabel()));
        banner.setCtaView(trimOrNull(patch.ctaView()));
        banner.setSortOrder(patch.sortOrder() == null ? 0 : patch.sortOrder());
        banner.setIsActive(patch.active() == null || patch.active());
    }

    private void applyStaffSection(WebsiteSection section, WebsiteDtos.StaffSectionPatch patch, boolean create) {
        if (create) {
            if (patch.key() == null || patch.key().isBlank()) {
                throw new BusinessException("SECTION_KEY_REQUIRED", "Section key is required");
            }
            WebsitePage page = parsePage(patch.page());
            if (page == null) {
                throw new BusinessException("SECTION_PAGE_INVALID", "Unknown page: " + patch.page());
            }
            section.setPage(page);
            section.setSectionKey(patch.key().trim().toLowerCase(Locale.ROOT));
        }
        if (patch.title() != null) section.setTitle(trimOrNull(patch.title()));
        if (patch.body() != null) section.setBody(trimOrNull(patch.body()));
        if (patch.imageUrl() != null) section.setImageUrl(trimOrNull(patch.imageUrl()));
        if (patch.ctaLabel() != null) section.setCtaLabel(trimOrNull(patch.ctaLabel()));
        if (patch.ctaView() != null) section.setCtaUrl(trimOrNull(patch.ctaView()));
        if (patch.sortOrder() != null) section.setSortOrder(patch.sortOrder());
        if (patch.published() != null) section.setIsPublished(patch.published());
    }

    // ══════════════════════════════════════════════════════════════════════
    // JSON column helpers (defensive: never 500 the public site)
    // ══════════════════════════════════════════════════════════════════════

    private List<String> parseStrings(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<String> list = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return list == null ? List.of() : list.stream().filter(v -> v != null && !v.isBlank()).toList();
        } catch (Exception e) {
            log.warn("Corrupt JSON string list ignored: {}", e.getMessage());
            return List.of();
        }
    }

    private List<WebsiteDtos.SpecRow> parseSpecRows(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<WebsiteDtos.SpecRow> rows =
                    objectMapper.readValue(json, new TypeReference<List<WebsiteDtos.SpecRow>>() {});
            return rows == null ? List.of() : rows;
        } catch (Exception e) {
            log.warn("Corrupt engine specs JSON ignored: {}", e.getMessage());
            return List.of();
        }
    }

    private List<WebsiteDtos.GroupedSpecRow> parseGroupedSpecRows(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<WebsiteDtos.GroupedSpecRow> rows =
                    objectMapper.readValue(json, new TypeReference<List<WebsiteDtos.GroupedSpecRow>>() {});
            return rows == null ? List.of() : rows;
        } catch (Exception e) {
            log.warn("Corrupt tech specs JSON ignored: {}", e.getMessage());
            return List.of();
        }
    }

    private List<WebsiteDtos.FeatureItem> parseFeatureItems(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<WebsiteDtos.FeatureItem> rows =
                    objectMapper.readValue(json, new TypeReference<List<WebsiteDtos.FeatureItem>>() {});
            return rows == null ? List.of() : rows;
        } catch (Exception e) {
            log.warn("Corrupt features JSON ignored: {}", e.getMessage());
            return List.of();
        }
    }

    private List<WebsiteDtos.ColorOption> parseColorOptions(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<WebsiteDtos.ColorOption> rows =
                    objectMapper.readValue(json, new TypeReference<List<WebsiteDtos.ColorOption>>() {});
            return rows == null ? List.of() : rows;
        } catch (Exception e) {
            log.warn("Corrupt colours JSON ignored: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Product Attributes rows. The column has historically also been written
     * as a map ({\"Brand\": \"CFMoto\"}) or a double-encoded string, so both
     * shapes are accepted and normalized to {name,value} rows.
     */
    private List<WebsiteDtos.AttributeRow> parseAttributeRows(String json) {
        if (json == null || json.isBlank()) return List.of();
        String payload = json.trim();
        try {
            // Double-encoded JSON string → unwrap once.
            if (payload.startsWith("\"")) {
                payload = objectMapper.readValue(payload, String.class);
            }
            if (payload.startsWith("{")) {
                var map = objectMapper.readValue(payload,
                        new TypeReference<java.util.LinkedHashMap<String, Object>>() {});
                List<WebsiteDtos.AttributeRow> rows = new ArrayList<>();
                map.forEach((k, v) -> rows.add(new WebsiteDtos.AttributeRow(k, v == null ? "" : String.valueOf(v))));
                return rows;
            }
            List<WebsiteDtos.AttributeRow> rows =
                    objectMapper.readValue(payload, new TypeReference<List<WebsiteDtos.AttributeRow>>() {});
            return rows == null ? List.of() : rows;
        } catch (Exception e) {
            log.warn("Corrupt product attributes JSON ignored: {}", e.getMessage());
            return List.of();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException("CONTENT_SERIALIZATION_FAILED",
                    "Could not serialize website content: " + e.getMessage());
        }
    }

    private List<String> cleanUrls(List<String> urls) {
        if (urls == null) return List.of();
        return urls.stream()
                .filter(u -> u != null && !u.isBlank())
                .map(String::trim)
                .toList();
    }

    private List<String> cleanStrings(List<String> values) {
        if (values == null) return List.of();
        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(String::trim)
                .toList();
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private InventoryItemType parseItemType(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return InventoryItemType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("INVALID_ITEM_TYPE", "Unknown item type: " + raw);
        }
    }

    private WebsitePage parsePage(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return WebsitePage.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("SECTION_PAGE_INVALID", "Unknown page: " + raw);
        }
    }

}
