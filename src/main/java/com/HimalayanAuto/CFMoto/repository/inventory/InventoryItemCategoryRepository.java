package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.inventory.InventoryItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InventoryItemCategoryRepository extends JpaRepository<InventoryItemCategory, UUID> {
    List<InventoryItemCategory> findByItemTypeAndDeletedAtIsNullOrderByDisplayOrder(String itemType);
    List<InventoryItemCategory> findByDeletedAtIsNullOrderByItemTypeAscDisplayOrder();
}
