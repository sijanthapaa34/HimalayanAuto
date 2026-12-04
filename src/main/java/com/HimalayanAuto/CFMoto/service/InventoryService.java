package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface InventoryService {
    List<InventoryDtos.InventoryItemResponse> createVariants(
            InventoryDtos.CreateInventoryVariantsRequest req, UserPrincipal actor);
    InventoryDtos.InventoryItemResponse getById(UUID id);
    InventoryItem findById(UUID id);
    InventoryDtos.InventoryItemResponse update(UUID id, InventoryDtos.UpdateInventoryItemRequest req, UserPrincipal actor);
    InventoryDtos.InventoryItemResponse adjustStock(UUID id, InventoryDtos.StockAdjustmentRequest req, UserPrincipal actor);
    InventoryDtos.InventoryItemResponse updatePricing(UUID id, InventoryDtos.UpdatePricingRequest req, UserPrincipal actor);
    InventoryDtos.InventoryItemResponse updateCostPrice(UUID id, InventoryDtos.UpdateCostPriceRequest req, UserPrincipal actor);
    void delete(UUID id, UserPrincipal actor);
    PagedResponse<InventoryDtos.InventoryItemListResponse> list(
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
    );
    List<InventoryDtos.LowStockAlert> getLowStockAlerts();

    // Public
    List<InventoryDtos.PublicInventoryItemResponse> listPublic(InventoryItemType itemType);

    // Stock movements
    InventoryDtos.StockMovementResponse recordMovement(InventoryDtos.StockMovementRequest req, UserPrincipal actor);
    List<InventoryDtos.StockMovementResponse> getMovements(UUID itemId);

    InventoryDtos.StatisticsResponse getStatistics(InventoryItemType itemType);

    PagedResponse<InventoryDtos.StockMovementResponse> listStockMovement(String type, String search, int page, int size);

    Map<String, String> getAllBrands(InventoryItemType itemType);

    Map<String, String> getAllCategories(InventoryItemType itemType);

    Map<String, String> getSubCategoriesByCategory(InventoryItemType itemType, String categorySlug);
}
