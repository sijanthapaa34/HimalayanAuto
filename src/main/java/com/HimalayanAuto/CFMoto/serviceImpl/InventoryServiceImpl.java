package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.InventoryMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryCategory;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.InventorySubcategory;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItemCompatibility;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemCompatibilityRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.StockMovementRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.BrandService;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Inventory service implementation for parts + accessories.
 *
 * Handles CRUD, pricing updates, stock movements (receive/issue/adjust/transfer),
 * and low-stock alerts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class InventoryServiceImpl implements InventoryService {

    private final BrandService brandService;
    private final InventoryItemRepository itemRepo;
    private final InventoryItemCompatibilityRepository compatibilityRepository;
    private final StockMovementRepository movementRepo;
    private final SupplierRepository supplierRepo;
    private final InventoryMapper mapper;
    private final StockMovementRepository stockMovementRepository;
    private final ObjectMapper objectMapper;
    private final BrandRepository brandRepo;
    private final Helper helper;
    private final MotorcycleModelRepository modelRepo;


    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getAllCategories(InventoryItemType itemType) {
        return Arrays.stream(InventoryCategory.values())
                .filter(category -> category.getItemType() == itemType)
                .collect(Collectors.toMap(
                        InventoryCategory::getSlug,
                        InventoryCategory::getDisplayName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getSubCategoriesByCategory(
            InventoryItemType itemType,
            String categorySlug
    ) {
        InventoryCategory category = Arrays.stream(InventoryCategory.values())
                .filter(c -> c.getItemType() == itemType)
                .filter(c -> c.getSlug().equals(categorySlug))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "InventoryCategory",
                        categorySlug
                ));

        return Arrays.stream(InventorySubcategory.values())
                .filter(subcategory ->
                        subcategory.getParentCategory() == category)
                .collect(Collectors.toMap(
                        InventorySubcategory::getSlug,
                        InventorySubcategory::getDisplayName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }



    @Override
    @Transactional
    public List<InventoryDtos.InventoryItemResponse> createVariants(
            InventoryDtos.CreateInventoryVariantsRequest req,
            UserPrincipal actor
    ) {
        var product = req.product();

        // Normalize SKU prefix.
        String skuPrefix = product.skuPrefix()
                .trim()
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9-]+", "-")
                .replaceAll("^-|-$", "");

        if (skuPrefix.isEmpty()) {
            throw new BusinessException(
                    "INVALID_SKU_PREFIX",
                    "SKU prefix must contain letters or numbers"
            );
        }

        // Resolve or create shared records once.
        Brand brand = brandService.findBySlug(req.brand().name())
                .orElseGet(() ->
                        brandService.createInternal(
                                req.brand().name(),
                                req.brand().logoUrl(),
                                req.brand().description(),
                                req.brand().displayOrder()
                        )
                );

        InventoryItemType itemType = req.category().itemType();

        InventoryCategory category = Arrays.stream(InventoryCategory.values())
                .filter(c -> c.getSlug().equalsIgnoreCase(req.category().slug()))
                .filter(c -> c.getItemType() == itemType)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "INVALID_CATEGORY",
                        "Invalid inventory category"
                ));

        InventorySubcategory subcategory = Arrays.stream(InventorySubcategory.values())
                .filter(s -> s.getSlug().equalsIgnoreCase(req.subcategory().slug()))
                .filter(s -> s.getParentCategory() == category)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "INVALID_SUBCATEGORY",
                        "Invalid subcategory for the selected category"
                ));

        Supplier supplier = product.defaultSupplierId() != null
                ? getSupplier(product.defaultSupplierId())
                : null;

        // Track duplicate color + size combinations.
        Set<String> generatedVariants = new HashSet<>();
        Set<String> generatedSkus = new HashSet<>();

        List<InventoryDtos.InventoryItemResponse> createdItems =
                new ArrayList<>();

        for (InventoryDtos.CreateInventoryVariantsRequest.VariantRequest variant
                : req.variants()) {

            // Normalize color.
            String color = variant.color().trim();

            String colorSuffix = color.toUpperCase(Locale.ROOT)
                    .replaceAll("[^A-Z0-9]+", "-")
                    .replaceAll("^-|-$", "");

            if (colorSuffix.isEmpty()) {
                throw new BusinessException(
                        "INVALID_VARIANT_COLOR",
                        "Color must contain letters or numbers"
                );
            }

            // Normalize size (optional).
            String size = variant.size() != null && !variant.size().isBlank()
                    ? variant.size().trim().toUpperCase(Locale.ROOT)
                    : null;

            String sizeSuffix = "";

            if (size != null) {
                sizeSuffix = size
                        .replaceAll("[^A-Z0-9]+", "-")
                        .replaceAll("^-|-$", "");

                if (sizeSuffix.isEmpty()) {
                    throw new BusinessException(
                            "INVALID_VARIANT_SIZE",
                            "Size must contain letters or numbers"
                    );
                }

                sizeSuffix = "-" + sizeSuffix;
            }

            // Prevent duplicate color + size combinations.
            String variantKey = colorSuffix + sizeSuffix;

            if (!generatedVariants.add(variantKey.toLowerCase(Locale.ROOT))) {
                throw new BusinessException(
                        "DUPLICATE_VARIANT",
                        "Duplicate color and size combination: "
                                + color + (size != null ? " - " + size : "")
                );
            }

            // Generate SKU using color and size.
            String sku = skuPrefix + "-" + colorSuffix + sizeSuffix;

            if (sku.length() > 48) {
                throw new BusinessException(
                        "VARIANT_SKU_TOO_LONG",
                        "Generated SKU exceeds 48 characters: " + sku
                );
            }

            if (!generatedSkus.add(sku.toLowerCase(Locale.ROOT))
                    || itemRepo.findBySkuAndDeletedAtIsNull(sku).isPresent()) {
                throw new BusinessException(
                        "DUPLICATE_SKU",
                        "SKU already exists: " + sku
                );
            }

            // Validate barcode uniqueness.
            if (variant.barcode() != null
                    && !variant.barcode().isBlank()
                    && itemRepo.existsByBarcode(variant.barcode())) {
                throw new BusinessException(
                        "DUPLICATE_BARCODE",
                        "Barcode already exists: " + variant.barcode()
                );
            }

            validatePrices(
                    variant.costPrice(),
                    variant.sellingPrice(),
                    variant.minPrice()
            );

            // Generate item name.
            String itemName = product.name().trim() + " - " + color;

            if (size != null) {
                itemName += " - " + size;
            }

            if (itemName.length() > 200) {
                throw new BusinessException(
                        "VARIANT_NAME_TOO_LONG",
                        "Generated item name exceeds 200 characters"
                );
            }

            InventoryItem item = new InventoryItem();

            item.setItemType(itemType);
            item.setCategory(category);
            item.setSubcategory(subcategory);
            item.setBrand(brand);

            item.setName(itemName);
            item.setSize(size);
            item.setSku(sku);
            item.setBarcode(variant.barcode());
            item.setManufacturerPartNo(product.manufacturerPartNo());

            item.setCostPrice(variant.costPrice());
            item.setSellingPrice(variant.sellingPrice());
            item.setMinPrice(
                    variant.minPrice() != null
                            ? variant.minPrice()
                            : variant.costPrice()
            );

            // Initial stock is recorded through stock movements.
            item.setQtyOnHand(0);

            item.setMinStock(
                    product.minStock() != null ? product.minStock() : 0
            );
            item.setMaxStock(product.maxStock());

            item.setLocation(product.location());
            item.setSecondaryLocation(product.secondaryLocation());
            item.setWarrantyMonths(product.warrantyMonths());

            item.setDescription(product.description());

            item.setDefaultSupplier(supplier);

            item.setIsPublished(
                    product.isPublished() != null
                            ? product.isPublished()
                            : true
            );

            ObjectNode attributes = objectMapper.createObjectNode();

            if (product.attributes() != null) {
                attributes.set(
                        "product",
                        objectMapper.valueToTree(product.attributes())
                );
            }

            attributes.put("color", color);

            if (variant.colorHex() != null && !variant.colorHex().isBlank()) {
                attributes.put("colorHex", variant.colorHex());
            }

            item.setAttributes(attributes.toString());

            item = itemRepo.save(item);

            // Record opening stock.
            if (variant.initialQuantity() > 0) {
                String movementDescription = "Initial stock for " + color;

                if (size != null) {
                    movementDescription += " - " + size;
                }

                recordMovement(
                        new InventoryDtos.StockMovementRequest(
                                item.getId(),
                                StockMovementType.RECEIVE,
                                variant.initialQuantity(),
                                "Initial stock",
                                null,
                                null,
                                "INITIAL_STOCK",
                                movementDescription
                        ),
                        actor
                );
            }

            // Attach model compatibility records.
            // syncCompatibilities(item, req.compatibilities());

            item = itemRepo.save(item);

            UUID itemId = item.getId();

            InventoryItem saved = itemRepo.findById(itemId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "InventoryItem",
                                    itemId
                            )
                    );

            createdItems.add(mapper.toResponse(saved));
        }

        log.info(
                "Created {} inventory variants for {} by {}",
                createdItems.size(),
                product.name(),
                actor.getUsername()
        );

        return createdItems;
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryDtos.InventoryItemResponse getById(UUID id) {
        InventoryItem inventoryItem = findById(id);
        return mapper.toResponse(inventoryItem);
    }

    @Override
    public InventoryItem findById(UUID id) {
        return itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));
    }

    @Override
    public InventoryDtos.InventoryItemResponse update(UUID id, InventoryDtos.UpdateInventoryItemRequest req, UserPrincipal actor) {
        InventoryItem item = itemRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));

        BigDecimal costPrice = req.costPrice() != null ? req.costPrice() : item.getCostPrice();
        BigDecimal sellingPrice = req.sellingPrice() != null ? req.sellingPrice() : item.getSellingPrice();
        BigDecimal minPrice = Boolean.TRUE.equals(req.clearMinPrice())
                ? null
                : req.minPrice() != null ? req.minPrice() : item.getMinPrice();
        validatePrices(costPrice, sellingPrice, minPrice);

        if (req.qtyOnHand() != null || req.location() != null) {
            int requestedQuantity = req.qtyOnHand() != null ? req.qtyOnHand() : item.getQtyOnHand();
            String location = req.location() == null
                    ? item.getLocation()
                    : req.location().trim().isEmpty() ? null : req.location().trim();
            boolean stockOrLocationChanged = !Objects.equals(requestedQuantity, item.getQtyOnHand())
                    || !Objects.equals(location, item.getLocation());
            if (stockOrLocationChanged) {
                if (req.stockAdjustmentReason() == null || req.stockAdjustmentReason().isBlank()) {
                    throw new BusinessException("STOCK_ADJUSTMENT_REASON_REQUIRED",
                            "A reason is required when changing stock quantity or location");
                }
                adjustStock(id, new InventoryDtos.StockAdjustmentRequest(
                        requestedQuantity, req.location(), req.stockAdjustmentReason()), actor);
                item = itemRepo.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));
            }
        }

        if (req.name() != null) item.setName(req.name().trim());
        if (req.manufacturerPartNo() != null) item.setManufacturerPartNo(req.manufacturerPartNo().trim());
        if (req.barcode() != null) item.setBarcode(req.barcode().trim().isEmpty() ? null : req.barcode().trim());
        if (req.minStock() != null) item.setMinStock(req.minStock());
        if (req.maxStock() != null) item.setMaxStock(req.maxStock());
        if (req.secondaryLocation() != null) item.setSecondaryLocation(req.secondaryLocation().trim().isEmpty() ? null : req.secondaryLocation().trim());
        if (req.warrantyMonths() != null) item.setWarrantyMonths(req.warrantyMonths());
        if (req.description() != null) item.setDescription(req.description());
        if (req.attributes() != null) item.setAttributes(req.attributes());
        if (req.defaultSupplierId() != null) item.setDefaultSupplier(getSupplier(req.defaultSupplierId()));
        if (req.isPublished() != null) item.setIsPublished(req.isPublished());
        item.setCostPrice(costPrice);
        item.setSellingPrice(sellingPrice);
        item.setMinPrice(minPrice);
        item = itemRepo.save(item);
        return mapper.toResponse(item);
    }

    @Override
    public InventoryDtos.InventoryItemResponse adjustStock(
            UUID id,
            InventoryDtos.StockAdjustmentRequest req,
            UserPrincipal actor) {
        InventoryItem item = itemRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));
        String oldLocation = item.getLocation();
        int delta;
        try {
            delta = Math.subtractExact(req.qtyOnHand(), item.getQtyOnHand());
        } catch (ArithmeticException e) {
            throw new BusinessException("STOCK_QUANTITY_OVERFLOW", "Stock adjustment exceeds the supported range");
        }
        String newLocation = req.location() == null
                ? oldLocation
                : req.location().isBlank() ? null : req.location().trim();

        if (delta != 0) {
            recordMovement(new InventoryDtos.StockMovementRequest(
                    id,
                    StockMovementType.ADJUST,
                    delta,
                    req.reason().trim(),
                    null,
                    null,
                    "MANUAL",
                    item.getSku()), actor);
        }

        if (!Objects.equals(oldLocation, newLocation)) {
            recordMovement(new InventoryDtos.StockMovementRequest(
                    id,
                    StockMovementType.TRANSFER,
                    1,
                    "loc: " + (oldLocation == null ? "unset" : oldLocation) + " -> "
                            + (newLocation == null ? "unset" : newLocation) + " | " + req.reason().trim(),
                    newLocation,
                    null,
                    "LOCATION_CHANGE",
                    item.getSku()), actor);
            item.setLocation(newLocation);
            itemRepo.save(item);
        }

        return mapper.toResponse(itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id)));
    }

    @Override
    public InventoryDtos.InventoryItemResponse updatePricing(UUID id, InventoryDtos.UpdatePricingRequest req, UserPrincipal actor) {
        InventoryItem item = itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));

        // Validate: selling price >= min price
        if (req.minPrice() != null && req.sellingPrice().compareTo(req.minPrice()) < 0) {
            throw new BusinessException("BELOW_MIN_PRICE", "Selling price cannot be below minimum price");
        }

        item.setSellingPrice(req.sellingPrice());
        if (req.minPrice() != null) item.setMinPrice(req.minPrice());
        item = itemRepo.save(item);

        // TODO: Audit log with reason
        log.info("Pricing updated for {}: selling={} by {}", item.getSku(), req.sellingPrice(), actor.getUsername());
        return mapper.toResponse(item);
    }

    @Override
    public InventoryDtos.InventoryItemResponse updateCostPrice(UUID id, InventoryDtos.UpdateCostPriceRequest req, UserPrincipal actor) {
        InventoryItem item = itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));

        item.setCostPrice(req.costPrice());
        item = itemRepo.save(item);
        // TODO: Audit log (cost price changes are sensitive)
        log.info("Cost price updated for {}: {} by {}", item.getSku(), req.costPrice(), actor.getUsername());
        return mapper.toResponse(item);
    }

    @Override
    public void delete(UUID id, UserPrincipal actor) {
        InventoryItem item = itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));
        item.setDeletedAt(Instant.now());
        itemRepo.save(item);
    }
    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InventoryDtos.InventoryItemListResponse> list(
            InventoryItemType itemType,
            String categorySlug,
            String subcategorySlug,
            String brand,
            UUID supplierId,
            String search,
            boolean lowStockOnly,
            boolean inStockOnly,
            boolean outOfStockOnly,
            int page,
            int size
    ) {
        InventoryCategory category = null;
        InventorySubcategory subcategory = null;

        if (categorySlug != null && !categorySlug.isBlank()) {
            category = Arrays.stream(InventoryCategory.values())
                    .filter(c -> c.getSlug().equalsIgnoreCase(categorySlug))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            "INVALID_CATEGORY",
                            "Invalid inventory category"
                    ));
        }

        if (subcategorySlug != null && !subcategorySlug.isBlank()) {
            subcategory = Arrays.stream(InventorySubcategory.values())
                    .filter(s -> s.getSlug().equalsIgnoreCase(subcategorySlug))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(
                            "INVALID_SUBCATEGORY",
                            "Invalid inventory subcategory"
                    ));

            if (category != null && subcategory.getParentCategory() != category) {
                throw new BusinessException(
                        "INVALID_SUBCATEGORY",
                        "Subcategory does not belong to the selected category"
                );
            }

            category = category != null ? category : subcategory.getParentCategory();
        }

        Page<InventoryItem> result = itemRepo.findByFilters(
                itemType,
                category,
                subcategory,
                brand,
                supplierId,
                search,
                lowStockOnly,
                inStockOnly,
                outOfStockOnly,
                PageRequest.of(page, size)
        );

        List<InventoryDtos.InventoryItemListResponse> content =
                result.getContent().stream()
                        .map(mapper::toListResponse)
                        .toList();

        return PagedResponse.of(content, page, size, result.getTotalElements());
    }
    @Override
    @Transactional(readOnly = true)
    public List<InventoryDtos.LowStockAlert> getLowStockAlerts() {
        return itemRepo.findLowStockItems().stream()
                .map(mapper::toLowStockAlert)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryDtos.PublicInventoryItemResponse> listPublic(InventoryItemType itemType) {
        return itemRepo.findPublishedInStock(itemType).stream()
                .map(mapper::toPublicResponse)
                .toList();
    }


    @Override
    public InventoryDtos.StockMovementResponse recordMovement(InventoryDtos.StockMovementRequest req, UserPrincipal actor) {
        InventoryItem item = itemRepo.findByIdForUpdate(req.itemId())
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", req.itemId()));

        if (req.movementType() == StockMovementType.ADJUST && req.qty() == 0) {
            throw new BusinessException("INVALID_ADJUSTMENT", "Stock adjustment quantity must not be zero");
        }
        if (req.movementType() != StockMovementType.ADJUST && req.qty() <= 0) {
            throw new BusinessException("INVALID_MOVEMENT_QUANTITY", "Movement quantity must be greater than zero");
        }

        int delta = switch (req.movementType()) {
            case RECEIVE, RETURN -> req.qty();           // positive
            case ISSUE, SALE, DAMAGE -> -req.qty();     // negative
            case ADJUST -> req.qty();                   // signed (caller decides)
            case TRANSFER -> 0;                          // no qty change
        };

        int newQty;
        try {
            newQty = Math.addExact(item.getQtyOnHand(), delta);
        } catch (ArithmeticException e) {
            throw new BusinessException("STOCK_QUANTITY_OVERFLOW", "Stock quantity exceeds the supported range");
        }
        if (newQty < 0) {
            throw new BusinessException("INSUFFICIENT_STOCK",
                    "Insufficient stock for " + item.getSku() + ": have " + item.getQtyOnHand() + ", need " + req.qty());
        }

        StockMovement movement = new StockMovement();
        movement.setItem(item);
        movement.setMovementType(req.movementType());
        movement.setQtyDelta(delta);
        movement.setQtyAfter(newQty);
        movement.setRefType(req.refType());
        movement.setRefId(req.refId());
        movement.setRefDisplay(req.refDisplay());
        movement.setUserId(actor.getId());
        movement.setReason(req.reason());
        movement.setUnitCost(item.getCostPrice());
        movement = movementRepo.save(movement);

        // Update qty_on_hand cache
        item.setQtyOnHand(newQty);
        if (req.toLocation() != null) item.setLocation(req.toLocation());
        itemRepo.save(item);

        log.info("Stock movement: {} {} {} (now {}) by {}",
                req.movementType(), delta, item.getSku(), newQty, actor.getUsername());
        return mapper.toMovementResponse(movement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryDtos.StockMovementResponse> getMovements(UUID itemId) {
        return movementRepo.findByItemIdOrderByCreatedAtDesc(itemId).stream()
                .map(mapper::toMovementResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryDtos.StatisticsResponse getStatistics(InventoryItemType itemType) {

        PagedResponse<InventoryDtos.InventoryItemListResponse> items = list(
                itemType,
                null, // categorySlug
                null, // subcategorySlug
                null, // brand
                null, // supplierId
                null, // search
                false,
                false,
                false,
                0,
                Integer.MAX_VALUE
        );

        long totalUnits = items.getContent().stream()
                .mapToLong(item -> item.qtyOnHand() != null ? item.qtyOnHand() : 0)
                .sum();

        BigDecimal stockValue = items.getContent().stream()
                .map(item -> item.stockValue() != null
                        ? item.stockValue()
                        : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long low = items.getContent().stream()
                .filter(item -> item.qtyOnHand() != null
                        && item.minStock() != null
                        && item.qtyOnHand() > 0
                        && item.qtyOnHand() <= item.minStock())
                .count();

        long out = items.getContent().stream()
                .filter(item -> item.qtyOnHand() != null && item.qtyOnHand() <= 0)
                .count();

        return new InventoryDtos.StatisticsResponse(
                totalUnits,
                stockValue,
                low,
                out
        );
    }

    // helpers
    private InventoryItem findActive(UUID id) {
        return itemRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", "id", id));
    }

    private Supplier getSupplier(UUID id) {
        return supplierRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
    }

    private Brand resolveBrand(String brandName) {
        return brandRepo.findBySlugAndDeletedAtIsNull(helper.convertToSlug(brandName))
                .orElseThrow(() -> new ResourceNotFoundException("Brand", "name", brandName));
    }

    private void validatePrices(BigDecimal cost, BigDecimal selling, BigDecimal min) {
        if (min != null && min.compareTo(selling) > 0) {
            throw new BusinessException("INVALID_PRICE", "Min price cannot exceed selling price");
        }
        if (min != null && min.compareTo(cost) < 0) {
            throw new BusinessException("INVALID_PRICE", "Min price is below cost price");
        }
    }

    private void syncCompatibilities(InventoryItem item, List<UUID> modelIds) {
        if (modelIds == null) return; // null = no change

        Set<UUID> wanted = new HashSet<>(modelIds);
        List<InventoryItemCompatibility> existing = compatibilityRepository.findByItemId(item.getId());

        // remove ones no longer wanted
        List<InventoryItemCompatibility> toRemove = existing.stream()
                .filter(c -> !wanted.contains(c.getModel().getId()))
                .toList();
        compatibilityRepository.deleteAll(toRemove);

        // add new ones
        Set<UUID> have = existing.stream().map(c -> c.getModel().getId()).collect(Collectors.toSet());
        for (UUID modelId : wanted) {
            if (have.contains(modelId)) continue;
            MotorcycleModel model = modelRepo.findByIdAndDeletedAtIsNull(modelId)
                    .orElseThrow(() -> new ResourceNotFoundException("MotorcycleModel", "id", modelId));
            InventoryItemCompatibility c = new InventoryItemCompatibility();
            c.setItem(item);
            c.setModel(model);
            compatibilityRepository.save(c);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<InventoryDtos.StockMovementResponse> listStockMovement(String type, String search, int page, int size) {
        // Normalize filters
        type = (type == null || type.isBlank())
                ? null
                : type.trim().toUpperCase();

        search = (search == null || search.isBlank())
                ? null
                : search.trim();

        StockMovementType movementType = type == null
                ? null
                : StockMovementType.valueOf(type);

        // Fetch paginated stock movements
        Page<StockMovement> result = stockMovementRepository.findByFilters(
                movementType,
                search,
                PageRequest.of(page, size)
        );

        // Map entities to response DTOs
        List<InventoryDtos.StockMovementResponse> content = result.getContent()
                .stream()
                .map(mapper::toMovementResponse)
                .toList();

        // Return paginated response
        return PagedResponse.of(
                content,
                page,
                size,
                result.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getAllBrands(InventoryItemType itemType) {
        return itemRepo.findDistinctBrandsByItemType(itemType)
                .stream()
                .collect(Collectors.toMap(
                        Brand::getSlug,
                        Brand::getName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }

    String jsonNodeToString(ObjectNode node) {
        return node == null ? null : node.toString();
    }

}
