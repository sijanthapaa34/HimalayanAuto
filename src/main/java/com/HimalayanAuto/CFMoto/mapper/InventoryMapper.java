
package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = "spring")
public interface InventoryMapper {

    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "categoryName", source = "category.displayName")
    @Mapping(target = "subcategorySlug", source = "subcategory.slug")
    @Mapping(target = "subcategoryName", source = "subcategory.displayName")
    @Mapping(target = "defaultSupplierName", source = "defaultSupplier.name")
    @Mapping(target = "brandName", source = "brand.name")
    @Mapping(target = "size", source = "size")
    @Mapping(target = "compatibilities", ignore = true)
    InventoryDtos.InventoryItemResponse toResponse(InventoryItem item);

    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "categoryName", source = "category.displayName")
    @Mapping(target = "subcategorySlug", source = "subcategory.slug")
    @Mapping(target = "subcategoryName", source = "subcategory.displayName")
    @Mapping(target = "brandName", source = "brand.name")
    @Mapping(target = "inStock",
            expression = "java(item.getQtyOnHand() != null && item.getQtyOnHand() > 0)")
    InventoryDtos.PublicInventoryItemResponse toPublicResponse(InventoryItem item);

    // Inventory table response
    @Mapping(target = "brandName", source = "brand.name")
    @Mapping(target = "stockValue", expression = "java(calculateStockValue(item))")
    @Mapping(target = "statusCategories", expression = "java(getStatusCategories(item))")
    @Mapping(target = "size", source = "size")
    InventoryDtos.InventoryItemListResponse toListResponse(InventoryItem item);

    @Mapping(target = "itemSku", source = "item.sku")
    @Mapping(target = "itemName", source = "item.name")
    @Mapping(target = "userName", ignore = true)
    InventoryDtos.StockMovementResponse toMovementResponse(StockMovement movement);

    @Mapping(
            target = "suggestedReorderQty",
            expression = "java(item.getMaxStock() != null ? Math.max(0, item.getMaxStock() - item.getQtyOnHand()) : 0)"
    )
    InventoryDtos.LowStockAlert toLowStockAlert(InventoryItem item);

    default BigDecimal calculateStockValue(InventoryItem item) {
        if (item.getCostPrice() == null || item.getQtyOnHand() == null) {
            return BigDecimal.ZERO;
        }

        return item.getCostPrice()
                .multiply(BigDecimal.valueOf(item.getQtyOnHand()));
    }

    default List<String> getStatusCategories(InventoryItem item) {
        List<String> statuses = new ArrayList<>();

        int quantity = item.getQtyOnHand() != null
                ? item.getQtyOnHand()
                : 0;

        int minimum = item.getMinStock() != null
                ? item.getMinStock()
                : 0;

        if (quantity <= 0) {
            statuses.add("OUT_OF_STOCK");
        } else if (quantity <= minimum) {
            statuses.add("LOW_STOCK");
        } else {
            statuses.add("IN_STOCK");
        }

        return statuses;
    }
    default String getSize(InventoryItem item) {
        if (item.getAttributes() == null || item.getAttributes().isBlank()) {
            return null;
        }

        try {
            JsonNode attributes = new ObjectMapper()
                    .readTree(item.getAttributes());

            return attributes.hasNonNull("size")
                    ? attributes.get("size").asText()
                    : null;

        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
