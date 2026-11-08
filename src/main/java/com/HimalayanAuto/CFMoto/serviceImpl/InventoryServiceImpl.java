package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.InventoryMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemCategoryRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.StockMovementRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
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
    private final InventoryMapper mapper;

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
                                                                    String search, boolean lowStockOnly, int page, int size) {
        Page<InventoryItem> result = itemRepo.findByFilters(
                itemType != null ? itemType.name() : null,
                categoryId,
                search,
                lowStockOnly,
                PageRequest.of(page, size)
        );
        List<InventoryDtos.InventoryItemResponse> content = result.getContent().stream()
                .map(mapper::toResponse)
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
        return itemRepo.findPublishedInStock(itemType != null ? itemType.name() : null).stream()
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
}
