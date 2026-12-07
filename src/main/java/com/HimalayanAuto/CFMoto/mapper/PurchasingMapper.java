package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * Maps between Purchasing entities (Supplier, PurchaseOrder, PurchaseOrderItem) and DTOs.
 */
@Mapper(componentModel = "spring")
public interface PurchasingMapper {

    PurchasingMapper INSTANCE = Mappers.getMapper(PurchasingMapper.class);

    PurchasingDtos.SupplierResponse toSupplierResponse(Supplier supplier);

    PurchasingDtos.SupplierListResponse toSupplierListResponse(Supplier supplier);

    @Mapping(target = "supplierName", source = "supplier.name")
    @Mapping(target = "createdByName", ignore = true)
    @Mapping(target = "items", ignore = true)
    PurchasingDtos.PurchaseOrderResponse toPoResponse(PurchaseOrder po);


    @Mapping(target = "supplierName", source = "supplier.name")
    @Mapping(target = "invoiceNo", source = "invoiceNo")
    PurchasingDtos.PurchaseOrderListResponse toListPoResponse(PurchaseOrder po);

    @Mapping(target = "itemSku", source = "inventoryItem.sku")
    @Mapping(target = "itemName", source = "inventoryItem.name")
    @Mapping(target="registeredCount", source="registered")
    PurchasingDtos.PurchaseOrderItemResponse toPoItemResponse(PurchaseOrderItem item, int registered);
}
