package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InventoryMapper {

    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "categoryName", source = "category.displayName")
    @Mapping(target = "subcategorySlug", source = "subcategory.slug")
    @Mapping(target = "subcategoryName", source = "subcategory.displayName")
    @Mapping(target = "defaultSupplierName", source = "defaultSupplier.name")
    @Mapping(target = "brandName", source = "brand.name")
    @Mapping(target = "compatibilities", ignore = true)
    InventoryDtos.InventoryItemResponse toResponse(InventoryItem item);


    @Mapping(target = "categorySlug", source = "category.slug")
    @Mapping(target = "categoryName", source = "category.displayName")
    @Mapping(target = "subcategorySlug", source = "subcategory.slug")
    @Mapping(target = "subcategoryName", source = "subcategory.displayName")
    @Mapping(target = "brandName", source = "brand.name")
    @Mapping(target = "inStock", expression = "java(item.getQtyOnHand() != null && item.getQtyOnHand() > 0)")
    InventoryDtos.PublicInventoryItemResponse toPublicResponse(InventoryItem item);


    @Mapping(target = "itemSku", source = "item.sku")
    @Mapping(target = "itemName", source = "item.name")
    @Mapping(target = "userName", ignore = true)
    InventoryDtos.StockMovementResponse toMovementResponse(StockMovement movement);


    @Mapping(
            target = "suggestedReorderQty",
            expression = "java(item.getMaxStock() != null ? Math.max(0, item.getMaxStock() - item.getQtyOnHand()) : 0)"
    )
    InventoryDtos.LowStockAlert toLowStockAlert(InventoryItem item);
}