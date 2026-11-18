package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.InventoryMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemCategoryRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.StockMovementRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType.*;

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

    private final InventoryItemRepository itemRepo;
    private final InventoryItemCategoryRepository categoryRepo;
    private final StockMovementRepository movementRepo;
    private final SupplierRepository supplierRepo;
    private final InventoryMapper mapper;
    private final ObjectMapper objectMapper;

    @Override
    public InventoryDtos.InventoryItemResponse create(InventoryDtos.CreateInventoryItemRequest req, UserPrincipal actor) {
        if (itemRepo.findBySkuAndDeletedAtIsNull(req.sku()).isPresent()) {
            throw new BusinessException("DUPLICATE_SKU", "SKU already exists: " + req.sku());
        }

        InventoryItem item = new InventoryItem();
        item.setItemType(req.itemType());
        item.setSku(req.sku());
        item.setBarcode(req.barcode());
        item.setName(req.name());
        item.setBrand(req.brand());
        item.setManufacturerPartNo(req.manufacturerPartNo());
        item.setCostPrice(req.costPrice());
        item.setSellingPrice(req.sellingPrice());
        item.setMinPrice(req.minPrice() != null ? req.minPrice() : req.costPrice());
        item.setQtyOnHand(0); // Starts at 0; stock added via receive movement
        item.setMinStock(req.minStock() != null ? req.minStock() : 0);
        item.setMaxStock(req.maxStock());
        item.setLocation(req.location());
        item.setWarrantyMonths(req.warrantyMonths());
        item.setImageUrl(req.imageUrl());
        item.setDescription(req.description());
        item.setAttributes(req.attributes());
        item.setIsPublished(req.isPublished() != null ? req.isPublished() : true);

        // TODO: Set category + default supplier + compatibilities

        item = itemRepo.save(item);
        log.info("Inventory item created: {} ({}) by {}", item.getSku(), item.getName(), actor.getUsername());
        return mapper.toResponse(item);
    }

    @Override
    public List<InventoryDtos.InventoryItemResponse> createVariants(
            InventoryDtos.CreateInventoryVariantsRequest req, UserPrincipal actor) {
        String skuPrefix = req.skuPrefix().trim().toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9-]+", "-")
                .replaceAll("^-|-$", "");
        if (skuPrefix.isEmpty()) {
            throw new BusinessException("INVALID_SKU_PREFIX", "SKU prefix must contain letters or numbers");
        }
        Set<String> normalizedColors = new HashSet<>();
        Set<String> generatedSkus = new HashSet<>();
        List<InventoryDtos.InventoryItemResponse> createdItems = new ArrayList<>();

        for (InventoryDtos.InventoryVariantRequest variant : req.variants()) {
            String color = variant.color().trim();
            String normalizedColor = color.toLowerCase(Locale.ROOT);
            if (!normalizedColors.add(normalizedColor)) {
                throw new BusinessException("DUPLICATE_VARIANT_COLOR",
                        "Color is listed more than once: " + color);
            }

            String colorSuffix = color.toUpperCase(Locale.ROOT)
                    .replaceAll("[^A-Z0-9]+", "-")
                    .replaceAll("^-|-$", "");
            if (colorSuffix.isEmpty()) {
                throw new BusinessException("INVALID_VARIANT_COLOR",
                        "Color must contain at least one letter or number");
            }

            String sku = skuPrefix + "-" + colorSuffix;
            if (sku.length() > 48) {
                throw new BusinessException("VARIANT_SKU_TOO_LONG",
                        "Generated SKU exceeds 48 characters: " + sku);
            }
            if (!generatedSkus.add(sku.toLowerCase(Locale.ROOT))
                    || itemRepo.findBySkuAndDeletedAtIsNull(sku).isPresent()) {
                throw new BusinessException("DUPLICATE_SKU", "SKU already exists: " + sku);
            }

            String itemName = req.name().trim() + " - " + color;
            if (itemName.length() > 200) {
                throw new BusinessException("VARIANT_NAME_TOO_LONG",
                        "Generated item name exceeds 200 characters for color: " + color);
            }
            if ((variant.minPrice() != null ? variant.minPrice() : variant.costPrice())
                    .compareTo(variant.sellingPrice()) > 0) {
                throw new BusinessException("MIN_PRICE_ABOVE_SELLING_PRICE",
                        "Minimum price cannot exceed selling price for " + color);
            }

            InventoryItem item = new InventoryItem();
            item.setItemType(req.itemType());
            item.setSku(sku);
            item.setName(itemName);
            item.setBrand(req.brand());
            item.setCostPrice(variant.costPrice());
            item.setSellingPrice(variant.sellingPrice());
            item.setMinPrice(variant.minPrice() != null ? variant.minPrice() : variant.costPrice());
            item.setQtyOnHand(0);
            item.setMinStock(req.minStock() != null ? req.minStock() : 0);
            item.setLocation(req.location());
            item.setWarrantyMonths(req.warrantyMonths());
            item.setImageUrl(req.imageUrl());
            item.setDescription(req.description());
            item.setIsPublished(req.isPublished() != null ? req.isPublished() : true);

            if (req.categoryId() != null) {
                item.setCategory(categoryRepo.findById(req.categoryId())
                        .orElseThrow(() -> new ResourceNotFoundException("InventoryItemCategory", req.categoryId())));
            }
            if (req.defaultSupplierId() != null) {
                item.setDefaultSupplier(supplierRepo.findById(req.defaultSupplierId())
                        .orElseThrow(() -> new ResourceNotFoundException("Supplier", req.defaultSupplierId())));
            }

            Map<String, Object> attributes = new HashMap<>();
            if (req.attributes() != null) attributes.putAll(req.attributes());
            attributes.put("color", color);
            if (req.size() != null && !req.size().isBlank()) attributes.put("size", req.size().trim());
            if (req.material() != null && !req.material().isBlank()) attributes.put("material", req.material().trim());
            try {
                item.setAttributes(objectMapper.writeValueAsString(attributes));
            } catch (JsonProcessingException e) {
                throw new BusinessException("INVALID_ATTRIBUTES", "Could not serialize inventory attributes");
            }

            item = itemRepo.save(item);
            if (variant.quantity() > 0) {
                recordMovement(new InventoryDtos.StockMovementRequest(
                        item.getId(), RECEIVE, variant.quantity(), "Initial stock", null,
                        null, "INITIAL_STOCK", "Initial stock for " + color
                ), actor);
            }
            createdItems.add(mapper.toResponse(itemRepo.findById(item.getId()).orElseThrow()));
        }

        log.info("Created {} color variants for {} by {}",
                createdItems.size(), req.name(), actor.getUsername());
        return createdItems;
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryDtos.InventoryItemResponse getById(UUID id) {
        return mapper.toResponse(itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id)));
    }

    @Override
    public InventoryDtos.InventoryItemResponse update(UUID id, InventoryDtos.UpdateInventoryItemRequest req, UserPrincipal actor) {
        InventoryItem item = itemRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", id));

        // TODO: Apply all non-null fields from req
        item = itemRepo.save(item);
        return mapper.toResponse(item);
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
    public PagedResponse<InventoryDtos.InventoryItemResponse> list(InventoryItemType itemType, UUID categoryId,
                                                                    String brand, UUID supplierId, String search,
                                                                    boolean lowStockOnly, boolean inStockOnly,
                                                                    boolean outOfStockOnly, int page, int size) {
        Page<InventoryItem> result = itemRepo.findByFilters(
                itemType,
                categoryId,
                brand,
                supplierId,
                search,
                lowStockOnly,
                inStockOnly,
                outOfStockOnly,
                PageRequest.of(page, size)
        );
        List<InventoryDtos.InventoryItemResponse> content = result.getContent().stream()
                .map(mapper::toResponse)
                .toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getBrands(InventoryItemType itemType) {
        return itemRepo.findDistinctBrandsByItemType(itemType);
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
    @Transactional(readOnly = true)
    public List<InventoryDtos.CategoryResponse> listCategories() {
        return categoryRepo.findByDeletedAtIsNullOrderByItemTypeAscDisplayOrder().stream()
                .map(mapper::toCategoryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryDtos.CategoryResponse> listCategoriesByType(InventoryItemType itemType) {
        return categoryRepo.findByItemTypeAndDeletedAtIsNullOrderByDisplayOrder(itemType.name()).stream()
                .map(mapper::toCategoryResponse)
                .toList();
    }

    @Override
    public InventoryDtos.StockMovementResponse recordMovement(InventoryDtos.StockMovementRequest req, UserPrincipal actor) {
        InventoryItem item = itemRepo.findById(req.itemId())
                .orElseThrow(() -> new ResourceNotFoundException("InventoryItem", req.itemId()));

        int delta = switch (req.movementType()) {
            case RECEIVE, RETURN -> req.qty();           // positive
            case ISSUE, SALE, DAMAGE -> -req.qty();     // negative
            case ADJUST -> req.qty();                   // signed (caller decides)
            case TRANSFER -> 0;                          // no qty change
        };

        int newQty = item.getQtyOnHand() + delta;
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
        movement.setToLocation(req.toLocation());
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
        PagedResponse<InventoryDtos.InventoryItemResponse> items = list(
                    itemType,
                   null,
                    null,
                    null,
                    null,
                    false,
                    false,
                    false,
                    0,
                    Integer.MAX_VALUE
            );

   long totalUnits = items.getTotalElements();

    BigDecimal stockValue = items.getContent().stream()
            .map(item -> item.costPrice() != null
                    ? item.costPrice().multiply(BigDecimal.valueOf(item.qtyOnHand()))
                    : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    long low = items.getContent().stream()
            .filter(item -> item.minStock() != null
                  && item.qtyOnHand() <= item.minStock())
            .count();

    long out = items.getContent().stream()
            .filter(item -> item.qtyOnHand() == 0)
            .count();


        return new InventoryDtos.StatisticsResponse(totalUnits, stockValue, low, out);
    }

}
