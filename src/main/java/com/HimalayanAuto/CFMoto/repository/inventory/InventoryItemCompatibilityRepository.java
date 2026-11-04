package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.inventory.InventoryItemCompatibility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InventoryItemCompatibilityRepository extends JpaRepository<InventoryItemCompatibility, UUID> {
    List<InventoryItemCompatibility> findByItemId(UUID itemId);
    List<InventoryItemCompatibility> findByModelId(UUID modelId);
}
