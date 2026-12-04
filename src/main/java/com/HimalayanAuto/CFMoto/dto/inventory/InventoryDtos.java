package com.HimalayanAuto.CFMoto.dto.inventory;

import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.Instant;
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

            InventoryItemType itemType,

            String categoryName,
            String categorySlug,

            String subcategoryName,
            String subcategorySlug,

            String attributes,
            Integer qtyOnHand,
            Boolean inStock
    ) {}
    public record InventoryItemListResponse(
            UUID id,
            String name,
            String size,
            String sku,
            String brandName,
            Integer qtyOnHand,
            BigDecimal sellingPrice,
            BigDecimal costPrice,
            BigDecimal stockValue,
            String location,
            Integer minStock,
            Integer maxStock,
            List<String> statusCategories
    ) {}

    public record InventoryItemResponse(
            UUID id,

            InventoryItemType itemType,

            String categorySlug,
            String categoryName,

            String subcategorySlug,
            String subcategoryName,

            String sku,
            String barcode,
            String name,
            String size,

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

            Instant createdAt,
            Instant updatedAt,

            List<CompatibilityResponse> compatibilities
    ) {}
    public record CompatibilityResponse(
            UUID modelId,
            String modelName,
            String modelSlug,
            String notes,
            Boolean isOem
    ) {}

    public record CreateInventoryVariantsRequest(

            @NotNull @Valid
            BrandRequest brand,

            @NotNull @Valid
            CategoryRequest category,

            @NotNull @Valid
            SubcategoryRequest subcategory,

            @NotNull @Valid
            ProductRequest product,

            @NotEmpty
            List<@NotNull @Valid VariantRequest> variants,

            List<@Valid CompatibilityRequest> compatibilities

    ) {

        public record BrandRequest(
                @NotBlank @Size(max = 100)
                String name,

                String logoUrl,
                String description,
                Integer displayOrder
        ) {}

        public record CategoryRequest(
                @NotNull
                InventoryItemType itemType,

                @NotBlank
                String slug
        ) {}

        public record SubcategoryRequest(
                @NotBlank
                String slug
        ) {}

        public record ProductRequest(
                @NotBlank @Size(max = 200)
                String name,

                @Size(max = 60)
                String manufacturerPartNo,

                @PositiveOrZero
                Integer minStock,

                @PositiveOrZero
                Integer maxStock,
                @NotBlank
                @Size(max = 20)
                String skuPrefix,

                @Size(max = 40)
                String location,

                @Size(max = 40)
                String secondaryLocation,

                @PositiveOrZero
                Integer warrantyMonths,

                String description,

                Map<String, Object> attributes,

                UUID defaultSupplierId,

                Boolean isPublished
        ) {}

        public record VariantRequest(
                @NotBlank @Size(max = 50)
                String color,

                @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
                String colorHex,

                String size,

                @Size(max = 48)
                String barcode,

                @NotNull @PositiveOrZero
                Integer initialQuantity,

                @NotNull @PositiveOrZero
                BigDecimal costPrice,

                @NotNull @PositiveOrZero
                BigDecimal sellingPrice,

                @PositiveOrZero
                BigDecimal minPrice
        ) {}

        public record CompatibilityRequest(
                UUID modelId,

                String notes,

                Boolean isOem
        ) {}
    }


    public record InventoryVariantRequest(
            @NotBlank @Size(max = 60) String color,
            @NotNull @PositiveOrZero Integer quantity,
            @NotNull @PositiveOrZero BigDecimal costPrice,
            @NotNull @PositiveOrZero BigDecimal sellingPrice,
            BigDecimal minPrice
    ) {}

    public record UpdateInventoryItemRequest(
            UUID categoryId,
            @Size(max = 200) String name,
            @Size(max = 60) String manufacturerPartNo,
            @Size(max = 48) String barcode,
            @PositiveOrZero Integer minStock,
            @PositiveOrZero Integer maxStock,
            @Size(max = 40) String location,
            @Size(max = 40) String secondaryLocation,
            @PositiveOrZero Integer warrantyMonths,
            String description,
            String attributes,
            UUID defaultSupplierId,
            Boolean isPublished,
            @PositiveOrZero BigDecimal costPrice,
            @PositiveOrZero BigDecimal sellingPrice,
            @PositiveOrZero BigDecimal minPrice,
            Boolean clearMinPrice,
            @PositiveOrZero Integer qtyOnHand,
            @Size(max = 100) String stockAdjustmentReason
    ) {}

    public record StockAdjustmentRequest(
            @NotNull @PositiveOrZero Integer qtyOnHand,
            @Size(max = 40) String location,
            @NotBlank @Size(max = 100) String reason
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
            @NotNull Integer qty,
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
