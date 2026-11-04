package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.entity.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.entity.inventory.InventoryItemCategory;
import com.HimalayanAuto.CFMoto.entity.inventory.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * Maps between InventoryItem (parts + accessories) entities and DTOs.
 */
@Mapper(componentModel = "spring")
public interface InventoryMapper {

    InventoryMapper INSTANCE = Mappers.getMapper(InventoryMapper.class);

    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "defaultSupplierName", source = "defaultSupplier.name")
    @Mapping(target = "compatibilities", ignore = true)
    InventoryDtos.InventoryItemResponse toResponse(InventoryItem item);

    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "inStock", expression = "java(item.getQtyOnHand() > 0)")
    InventoryDtos.PublicInventoryItemResponse toPublicResponse(InventoryItem item);

    @Mapping(target = "itemSku", source = "item.sku")
    @Mapping(target = "itemName", source = "item.name")
    @Mapping(target = "userName", ignore = true)
    InventoryDtos.StockMovementResponse toMovementResponse(StockMovement movement);

    InventoryDtos.CategoryResponse toCategoryResponse(InventoryItemCategory category);

    @Mapping(target = "suggestedReorderQty", expression = "java(item.getMaxStock() != null ? item.getMaxStock() - item.getQtyOnHand() : 0)")
    InventoryDtos.LowStockAlert toLowStockAlert(InventoryItem item);
}
