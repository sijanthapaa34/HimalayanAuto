package com.HimalayanAuto.CFMoto.dto.inventory;

import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import java.util.UUID;

public record InventoryDtos() {

    public record PublicInventoryItemResponse(
            UUID id,
            String sku,
            String name,
            String brandName,
            String imageUrl,
            BigDecimal sellingPrice,
            String itemType,
            String categoryName,
            String categorySlug,
            String attributes,
            Integer qtyOnHand,
            Boolean inStock
    ) {}

    public record InventoryItemResponse(
            UUID id,
            InventoryItemType itemType,
            UUID categoryId,
            String categoryName,
            String sku,
            String barcode,
            String name,
            String brandName,
            String manufacturerPartNo,
            BigDecimal costPrice,
            BigDecimal sellingPrice,
            BigDecimal minPrice,
            Integer qtyOnHand,
            Integer minStock,
            Integer maxStock,
            String location,
            String secondaryLocation,
            Integer warrantyMonths,
            String imageUrl,
            String description,
            Boolean isPublished,
            String attributes,
            UUID defaultSupplierId,
            String defaultSupplierName,
            java.time.Instant createdAt,
            java.time.Instant updatedAt,
            List<CompatibilityResponse> compatibilities
    ) {}

    public record CompatibilityResponse(
            UUID modelId,
            String modelName,
            String modelSlug,
            String notes,
            Boolean isOem
    ) {}

    public record CreateInventoryItemRequest(
            @NotNull InventoryItemType itemType,
            UUID categoryId,
            @NotBlank String sku,
            String barcode,
            @NotBlank String name,
            String brandName,
            String manufacturerPartNo,
            @NotNull @PositiveOrZero BigDecimal costPrice,
            @NotNull @PositiveOrZero BigDecimal sellingPrice,
            BigDecimal minPrice,
            Integer minStock,
            Integer maxStock,
            String location,
            Integer warrantyMonths,
            String imageUrl,
            String description,
            String attributes,
            UUID defaultSupplierId,
            Boolean isPublished,
            List<UUID> compatibleModelIds
    ) {}

    public record CreateInventoryVariantsRequest(
            @NotNull InventoryItemType itemType,
            UUID categoryId,
            @NotBlank @Size(max = 48) String skuPrefix,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 60) String brand,
            String description,
            @Size(max = 255) String imageUrl,
            UUID defaultSupplierId,
            @PositiveOrZero Integer minStock,
            @Size(max = 40) String location,
            @Size(max = 60) String size,
            @Size(max = 100) String material,
            @PositiveOrZero Integer warrantyMonths,
            Boolean isPublished,
            Map<String, Object> attributes,
            @NotNull @Size(min = 1) List<@Valid InventoryVariantRequest> variants
    ) {}

    public record InventoryVariantRequest(
            @NotBlank @Size(max = 60) String color,
            @NotNull @PositiveOrZero Integer quantity,
            @NotNull @PositiveOrZero BigDecimal costPrice,
            @NotNull @PositiveOrZero BigDecimal sellingPrice,
            BigDecimal minPrice
    ) {}

    public record UpdateInventoryItemRequest(
            UUID categoryId,
            String name,
            String brand,
            String manufacturerPartNo,
            String barcode,
            Integer minStock,
            Integer maxStock,
            String location,
            String secondaryLocation,
            Integer warrantyMonths,
            String imageUrl,
            String description,
            String attributes,
            UUID defaultSupplierId,
            Boolean isPublished
    ) {}

    public record UpdatePricingRequest(
            @NotNull @PositiveOrZero BigDecimal sellingPrice,
            BigDecimal minPrice,
            String reason
    ) {}

    public record UpdateCostPriceRequest(
            @NotNull @PositiveOrZero BigDecimal costPrice,
            String reason
    ) {}

    public record StockMovementRequest(
            @NotNull UUID itemId,
            @NotNull StockMovementType movementType,
            @NotNull @Positive Integer qty,
            String reason,
            String toLocation,
            UUID refId,
            String refType,
            String refDisplay
    ) {}

    public record StockMovementResponse(
            UUID id,
            UUID itemId,
            String itemSku,
            String itemName,
            StockMovementType movementType,
            Integer qtyDelta,
            Integer qtyAfter,
            String refType,
            String refDisplay,
            String reason,
            String toLocation,
            BigDecimal unitCost,
            UUID userId,
            String userName,
            java.time.Instant createdAt
    ) {}

    public record CategoryResponse(
            UUID id,
            String itemType,
            String name,
            String slug,
            String description,
            UUID parentId,
            Integer displayOrder
    ) {}

    public record LowStockAlert(
            UUID id,
            String sku,
            String name,
            Integer qtyOnHand,
            Integer minStock,
            Integer maxStock,
            Integer suggestedReorderQty
    ) {}

    public record StatisticsResponse(
            long totalSpareParts,
            BigDecimal stockValue,
            long lowStock,
            long outOfStock
    ) {}
}
