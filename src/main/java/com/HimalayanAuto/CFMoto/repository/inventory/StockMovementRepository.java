package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {
    Page<StockMovement> findByFilters(StockMovementType movementType, String search, PageRequest of) {}

    List<StockMovement> findByItemIdOrderByCreatedAtDesc(UUID itemId);
}
