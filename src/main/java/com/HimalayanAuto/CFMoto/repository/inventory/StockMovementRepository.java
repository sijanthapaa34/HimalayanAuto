package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.common.enums.StockMovementType;
import com.HimalayanAuto.CFMoto.model.inventory.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

    @org.springframework.data.jpa.repository.Query(
        "SELECT s FROM StockMovement s WHERE s.deletedAt IS NULL " +
        "AND (:movementType IS NULL OR s.movementType = :movementType) " +
        "AND (:search IS NULL OR LOWER(s.item.sku) LIKE LOWER(CONCAT('%', :search, '%')) " +
        "     OR LOWER(s.item.name) LIKE LOWER(CONCAT('%', :search, '%'))) " +
        "ORDER BY s.createdAt DESC")
    Page<StockMovement> findByFilters(
            @org.springframework.data.repository.query.Param("movementType") StockMovementType movementType,
            @org.springframework.data.repository.query.Param("search") String search,
            org.springframework.data.domain.Pageable pageable);

    List<StockMovement> findByItemIdOrderByCreatedAtDesc(UUID itemId);
    List<StockMovement> findByRefTypeAndRefIdAndMovementType(
            String refType,
            UUID refId,
            StockMovementType movementType
    );
}
