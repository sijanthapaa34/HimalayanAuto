package com.HimalayanAuto.CFMoto.config;

import com.HimalayanAuto.CFMoto.dto.website.WebsiteDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryCategory;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.InventorySubcategory;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.content.WebsiteBanner;
import com.HimalayanAuto.CFMoto.model.content.WebsiteSection;
import com.HimalayanAuto.CFMoto.model.content.WebsiteSetting;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.repository.content.WebsiteBannerRepository;
import com.HimalayanAuto.CFMoto.repository.content.WebsiteSectionRepository;
import com.HimalayanAuto.CFMoto.repository.content.WebsiteSettingRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Seeds the DEMO WEBSITE CONTENT on a fresh database so the public website
 * (and the staff Website Management module) has realistic staff-curated
 * content to render and edit from day one.
 *
 * This is REAL data in the REAL database served through the REAL API —
 * not a frontend mock. Staff can edit or delete every row through the
 * Website Management module. Skips entirely when the demo motorcycle
 * already exists (idempotent, safe on every boot).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebsiteDemoContentInitializer implements ApplicationRunner {

    private final BrandRepository brandRepository;
    private final MotorcycleModelRepository modelRepository;
    private final VariantRepository variantRepository;
    private final MotorcycleRepository motorcycleRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final WebsiteBannerRepository bannerRepository;
    private final WebsiteSectionRepository sectionRepository;
    private final WebsiteSettingRepository settingRepository;
    private final ObjectMapper objectMapper;

    private static final String DEMO_STOCK_ID = "CFM-PKH-2025-0001";

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            seed();
        } catch (Exception e) {
            log.warn("Website demo content skipped: {}", e.getMessage());
        }
    }

    private void seed() {
        boolean motorcycleExists = motorcycleRepository.findAll().stream()
                .anyMatch(m -> DEMO_STOCK_ID.equals(m.getStockId()));
        boolean productsExist = inventoryItemRepository.findAll().stream()
                .anyMatch(i -> i.getSku() != null && i.getSku().startsWith("DEMO-"));
        if (motorcycleExists && productsExist) return;

        WebsiteSetting settings = getOrCreateSettings();

        // ── Hero banners ──────────────────────────────────────────────────
        if (bannerRepository.findAllOrdered().isEmpty()) {
            bannerRepository.save(banner("Ride the Streetfighter",
                    "The CFMoto 450NK has landed in Pokhara.",
                    "/uploads/demo-450nk/hero.png", "Explore 450NK", "/motorcycles", 1));
            bannerRepository.save(banner("Adventure Starts Here",
                    "Book a test ride at Buddha Chowk showroom.",
                    "/uploads/demo-450nk/lifestyle-1.png", "Book a test ride", "/test-ride", 2));
            bannerRepository.save(banner("Gear up for the road",
                    "Genuine CFMoto helmets, jackets and accessories.",
                    "/uploads/products/helmet.png", "Browse gear", "/accessories", 3));
            log.info("Seeded 3 demo hero banners");
        }

        // ── HOME content sections ─────────────────────────────────────────
        if (sectionRepository.findAllByPage(com.HimalayanAuto.CFMoto.model.common.enums.WebsitePage.HOME).isEmpty()) {
            WebsiteSection intro = new WebsiteSection();
            intro.setPage(com.HimalayanAuto.CFMoto.model.common.enums.WebsitePage.HOME);
            intro.setSectionKey("hero_intro");
            intro.setTitle("HimalayanAuto — CFMOTO Nepal");
            intro.setBody("Authorized CFMOTO dealership at Buddha Chowk, Pokhara. "
                    + "Sales, service and genuine parts under one roof.");
            intro.setSortOrder(1);
            intro.setIsPublished(true);
            sectionRepository.save(intro);

            WebsiteSection why = new WebsiteSection();
            why.setPage(com.HimalayanAuto.CFMoto.model.common.enums.WebsitePage.HOME);
            why.setSectionKey("why_choose_us");
            why.setTitle("Why riders choose us");
            why.setBody("Factory-trained technicians, genuine CFMOTO parts and a "
                    + "test ride fleet ready at the showroom every day.");
            why.setSortOrder(2);
            why.setIsPublished(true);
            sectionRepository.save(why);
            log.info("Seeded 2 demo HOME sections");
        }

        // ── Catalog: CFMoto → 450NK → variant ─────────────────────────────
        Brand brand = brandRepository.findAll().stream()
                .filter(b -> "cfmoto".equalsIgnoreCase(b.getSlug()))
                .findFirst().orElseGet(() -> {
                    Brand b = new Brand();
                    b.setName("CFMoto");
                    b.setSlug("cfmoto");
                    b.setDescription("CFMOTO motorcycles — distributed in Nepal by HimalayanAuto.");
                    b.setDisplayOrder(1);
                    return brandRepository.save(b);
                });

        MotorcycleModel model = modelRepository.findAll().stream()
                .filter(m -> "450nk".equalsIgnoreCase(m.getSlug()))
                .findFirst().orElseGet(() -> {
                    MotorcycleModel m = new MotorcycleModel();
                    m.setBrand(brand);
                    m.setName("450NK");
                    m.setSlug("450nk");
                    m.setModelYear(2025);
                    m.setDisplacement(new BigDecimal("449.00"));
                    m.setCategory("Naked / Streetfighter");
                    m.setWarranty("2 years / 30,000 km");
                    m.setIsPublished(true);
                    return modelRepository.save(m);
                });

        Variant variant = variantRepository.findAll().stream()
                .filter(v -> "450nk".equalsIgnoreCase(v.getSlug()))
                .findFirst().orElseGet(() -> {
                    Variant v = new Variant();
                    v.setModel(model);
                    v.setName("450NK Standard");
                    v.setSlug("450nk");
                    v.setColor("Midnight Black");
                    v.setColorHex("#17181c");
                    v.setPriceNpr(new BigDecimal("1349000"));
                    v.setSellingPrice(new BigDecimal("1349000"));
                    v.setIsPublished(true);
                    v.setDisplayOrder(1);
                    return variantRepository.save(v);
                });

        // ── Demo listing with the full 8-chapter website content ─────────
        if (!motorcycleExists) {
            Motorcycle bike = new Motorcycle();
            bike.setStockId(DEMO_STOCK_ID);
            bike.setVariant(variant);
            bike.setEngineNo("DEMO-ENG-450NK-001");
            bike.setVin("DEMOCFM450NK000001");
            bike.setModelYear(2025);
            bike.setPurchaseDate(LocalDate.of(2025, 1, 15));
            bike.setCostPrice(new BigDecimal("1180000"));
            bike.setIsPricePublished(true);
            bike.setStatus(MotorcycleStatus.AVAILABLE);

            bike.setIsWebsitePublished(true);
            bike.setIsFeatured(true);
            bike.setPublicPrice(new BigDecimal("1349000"));
            bike.setWebsiteDiscountPercent(5);
            bike.setHeroImage("/uploads/demo-450nk/hero.png");
            bike.setTagline("Aggressive streetfighter. Twin-cylinder attitude.");
            bike.setOverview("The CFMoto 450NK brings aggressive streetfighter styling and "
                    + "twin-cylinder performance to the streets of Pokhara. A 449 cc parallel-twin "
                    + "with Bosch EFI, KYB suspension and a 5-inch curved TFT dash — built for "
                    + "city sprints and weekend mountain runs alike.");
            bike.setPublicDescription("The CFMoto 450NK brings aggressive streetfighter styling and "
                    + "twin-cylinder performance to the streets of Pokhara. This unit is on the "
                    + "floor now — single owner, full dealer service history and on-the-road "
                    + "insurance included.");

            bike.setWebsiteImages(json(List.of(
                    "/uploads/demo-450nk/hero.png",
                    "/uploads/demo-450nk/gallery-1.png",
                    "/uploads/demo-450nk/gallery-2.png",
                    "/uploads/demo-450nk/gallery-3.png",
                    "/uploads/demo-450nk/lifestyle-1.png",
                    "/uploads/demo-450nk/lifestyle-2.png",
                    "/uploads/demo-450nk/color-black.png",
                    "/uploads/demo-450nk/color-grey.png")));
            bike.setDesignGallery(json(List.of(
                    "/uploads/demo-450nk/gallery-1.png",
                    "/uploads/demo-450nk/gallery-2.png",
                    "/uploads/demo-450nk/gallery-3.png")));
            bike.setEngineSpecs(json(List.of(
                    row("Displacement", "449 cc"),
                    row("Engine Type", "Liquid-cooled parallel twin"),
                    row("Max Power", "45 PS @ 9,500 rpm"),
                    row("Max Torque", "39 Nm @ 7,750 rpm"),
                    row("Transmission", "6-speed constant mesh"),
                    row("Top Speed", "180 km/h (approx)"),
                    row("Cooling", "Liquid-cooled"),
                    row("Fuel Supply", "Bosch EFI"),
                    row("Mileage", "28 km/l (approx)"),
                    row("Fuel Capacity", "14 litres"))));
            bike.setFeatures(json(List.of(
                    feature("5-inch curved TFT display", "Full-colour dash with phone connectivity and ride data."),
                    feature("KYB upside-down forks", "Preload-adjustable USD front end with linkaged mono-shock."),
                    feature("Dual-channel ABS", "Bosch 9.1 ABS as standard on both discs."),
                    feature("Full LED lighting", "Headlamp, tail lamp and indicators — all LED."))));
            bike.setLifestyleImages(json(List.of(
                    "/uploads/demo-450nk/lifestyle-1.png",
                    "/uploads/demo-450nk/lifestyle-2.png")));
            bike.setColors(json(List.of(
                    colorOption("Midnight Black", "#17181c", "/uploads/demo-450nk/color-black.png"),
                    colorOption("Nardo Grey", "#8a9096", "/uploads/demo-450nk/color-grey.png"),
                    colorOption("Inferno Red", "#c22f2f", "/uploads/demo-450nk/color-red.png"))));
            bike.setTechSpecs(json(List.of(
                    grow("Dimensions & Weight", "Length x Width x Height", "1990 x 835 x 1095 mm"),
                    grow("Dimensions & Weight", "Wheelbase", "1370 mm"),
                    grow("Dimensions & Weight", "Seat Height", "795 mm"),
                    grow("Dimensions & Weight", "Kerb Weight", "179 kg"),
                    grow("Chassis & Suspension", "Frame", "Tubular steel trellis"),
                    grow("Chassis & Suspension", "Front Suspension", "KYB 37 mm USD fork"),
                    grow("Chassis & Suspension", "Rear Suspension", "Linkaged mono-shock, preload adjustable"),
                    grow("Brakes & Tyres", "Front Brake", "320 mm single disc, dual-piston caliper"),
                    grow("Brakes & Tyres", "Rear Brake", "220 mm single disc, single-piston caliper"),
                    grow("Brakes & Tyres", "Tyres", "110/70-17 front · 150/60-17 rear"),
                    grow("Electrical & Drivetrain", "Battery", "12V 8.6Ah maintenance-free"),
                    grow("Electrical & Drivetrain", "Clutch", "Slipper clutch, cable actuated"),
                    grow("Engine & Transmissions", "Bore x Stroke", "72.3 x 54.6 mm"),
                    grow("Engine & Transmissions", "Compression Ratio", "11.5 : 1"),
                    grow("Engine & Transmissions", "Final Drive", "Chain (520)"))));
            bike.setHighlights(json(List.of(
                    "449cc liquid-cooled parallel-twin engine",
                    "KYB upside-down forks & linkaged mono-shock",
                    "5-inch curved TFT dash with phone connectivity",
                    "Dual-channel ABS as standard",
                    "Full LED lighting package")));

            motorcycleRepository.save(bike);
            log.info("Seeded demo motorcycle {} (450NK, 8-chapter website content)", DEMO_STOCK_ID);
        }

        // ── Demo products (gear / parts with Product Attributes) ─────────
        if (!productsExist) {
            InventoryItem helmet = new InventoryItem();
            helmet.setItemType(InventoryItemType.ACCESSORY);
            helmet.setCategory(InventoryCategory.HELMETS);
            helmet.setSubcategory(InventorySubcategory.FULL_FACE);
            helmet.setSku("DEMO-AC-HLM-001");
            helmet.setName("CFMoto Carbon Full-Face Helmet");
            helmet.setBrand(brand);
            helmet.setCostPrice(new BigDecimal("9500"));
            helmet.setSellingPrice(new BigDecimal("13500"));
            helmet.setPublicPrice(new BigDecimal("12500"));
            helmet.setQtyOnHand(12);
            helmet.setMinStock(2);
            helmet.setWarrantyMonths(24);
            helmet.setDescription("ECE-certified full-face helmet with carbon-aramid shell, "
                    + "Pinlock-ready visor and removable washable liner. DOT approved for "
                    + "Nepal road use.");
            helmet.setIsPublished(true);
            helmet.setIsFeatured(true);
            helmet.setWebsiteImages(json(List.of(
                    "/uploads/products/helmet.png",
                    "/uploads/demo-450nk/gallery-2.png")));
            helmet.setAttributes(json(List.of(
                    attr("Shell Material", "Carbon-aramid fibre"),
                    attr("Certification", "ECE 22.06 / DOT"),
                    attr("Weight", "1,350 g ± 50 g"),
                    attr("Visor", "Pinlock-ready anti-fog"),
                    attr("Sizes", "S / M / L / XL"),
                    attr("Closure", "Double-D ring"))));
            inventoryItemRepository.save(helmet);

            InventoryItem gloves = new InventoryItem();
            gloves.setItemType(InventoryItemType.ACCESSORY);
            gloves.setCategory(InventoryCategory.GLOVES);
            gloves.setSubcategory(InventorySubcategory.RIDING_GLOVES);
            gloves.setSku("DEMO-AC-GLV-001");
            gloves.setName("CFMoto Summer Riding Gloves");
            gloves.setBrand(brand);
            gloves.setCostPrice(new BigDecimal("2200"));
            gloves.setSellingPrice(new BigDecimal("3200"));
            gloves.setQtyOnHand(30);
            gloves.setMinStock(5);
            gloves.setWarrantyMonths(6);
            gloves.setDescription("Breathable mesh riding gloves with TPU knuckle armour "
                    + "and touchscreen-compatible fingertips.");
            gloves.setIsPublished(true);
            gloves.setIsFeatured(true);
            gloves.setWebsiteImages(json(List.of("/uploads/products/gloves.png")));
            gloves.setAttributes(json(List.of(
                    attr("Material", "Goat leather + air mesh"),
                    attr("Knuckle Guard", "TPU hard armour"),
                    attr("Touchscreen", "Yes — index & thumb"),
                    attr("Sizes", "M / L / XL"),
                    attr("Colour", "Black / Grey"))));
            inventoryItemRepository.save(gloves);

            InventoryItem chain = new InventoryItem();
            chain.setItemType(InventoryItemType.SPARE_PART);
            chain.setCategory(InventoryCategory.TRANSMISSION);
            chain.setSku("DEMO-SP-CHN-520");
            chain.setName("520H Heavy-Duty Drive Chain (120L)");
            chain.setBrand(brand);
            chain.setCostPrice(new BigDecimal("3100"));
            chain.setSellingPrice(new BigDecimal("4400"));
            chain.setQtyOnHand(18);
            chain.setMinStock(4);
            chain.setWarrantyMonths(12);
            chain.setDescription("O-ring sealed 520H heavy-duty chain, 120 links with "
                    + "clip link. Fits 450NK / 450MT / Papio.");
            chain.setIsPublished(true);
            chain.setIsFeatured(true);
            chain.setWebsiteImages(json(List.of("/uploads/products/chain.png")));
            chain.setAttributes(json(List.of(
                    attr("Chain Size", "520H"),
                    attr("Links", "120 with clip link"),
                    attr("Seal Type", "O-ring"),
                    attr("Tensile Strength", "3,900 kgf"),
                    attr("Fits", "450NK / 450MT / Papio"))));
            inventoryItemRepository.save(chain);

            log.info("Seeded 3 demo products (2 accessories, 1 spare part) with Product Attributes");
        }

        log.info("Website demo content ready (settings sitePublished={})", settings.getSitePublished());
    }

    // ─── small builders ──────────────────────────────────────────────────

    private WebsiteSetting getOrCreateSettings() {
        List<WebsiteSetting> rows = settingRepository.findAll();
        if (!rows.isEmpty()) return rows.get(0);
        WebsiteSetting s = new WebsiteSetting();
        s.setSiteName("HimalayanAuto — CFMOTO Nepal");
        s.setTagline("Adventure Starts Here — Pokhara");
        s.setContactPhone("+977-61-540788");
        s.setContactEmail("sales@himalayanauto.com");
        s.setAddress("Buddha Chowk, Lakeside Road, Pokhara 33700, Nepal");
        s.setWhatsappNumber("9779856000000");
        s.setFacebookUrl("https://facebook.com/himalayanauto");
        s.setInstagramUrl("https://instagram.com/himalayanauto");
        s.setSitePublished(true);
        return settingRepository.save(s);
    }

    private WebsiteBanner banner(String title, String subtitle, String image, String cta, String view, int order) {
        WebsiteBanner b = new WebsiteBanner();
        b.setTitle(title);
        b.setSubtitle(subtitle);
        b.setImageUrl(image);
        b.setCtaLabel(cta);
        b.setCtaView(view);
        b.setSortOrder(order);
        b.setIsActive(true);
        return b;
    }

    private WebsiteDtos.SpecRow row(String label, String value) {
        return new WebsiteDtos.SpecRow(label, value);
    }

    private WebsiteDtos.FeatureItem feature(String title, String description) {
        return new WebsiteDtos.FeatureItem(title, description);
    }

    private WebsiteDtos.ColorOption colorOption(String name, String hex, String image) {
        return new WebsiteDtos.ColorOption(name, hex, image);
    }

    private WebsiteDtos.GroupedSpecRow grow(String group, String label, String value) {
        return new WebsiteDtos.GroupedSpecRow(group, label, value);
    }

    private WebsiteDtos.AttributeRow attr(String name, String value) {
        return new WebsiteDtos.AttributeRow(name, value);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("Demo seed serialization failed", e);
        }
    }
}
