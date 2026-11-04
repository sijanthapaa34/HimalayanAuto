package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    Optional<InventoryItem> findBySkuAndDeletedAtIsNull(String sku);
    Optional<InventoryItem> findByBarcodeAndDeletedAtIsNull(String barcode);

    @Query("SELECT i FROM InventoryItem i WHERE i.deletedAt IS NULL " +
           "AND (:itemType IS NULL OR i.itemType = :itemType) " +
           "AND (:categoryId IS NULL OR i.category.id = :categoryId) " +
           "AND (:search IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(i.brand) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:lowStockOnly = FALSE OR i.qtyOnHand <= i.minStock) " +
           "ORDER BY i.name")
    Page<InventoryItem> findByFilters(@Param("itemType") String itemType,
                                      @Param("categoryId") UUID categoryId,
                                      @Param("search") String search,
                                      @Param("lowStockOnly") boolean lowStockOnly,
                                      Pageable pageable);

    @Query("SELECT i FROM InventoryItem i WHERE i.deletedAt IS NULL " +
           "AND i.itemType = :itemType AND i.isPublished = TRUE AND i.qtyOnHand > 0 " +
           "ORDER BY i.name")
    List<InventoryItem> findPublishedInStock(@Param("itemType") String itemType);

    @Query("SELECT i FROM InventoryItem i WHERE i.deletedAt IS NULL AND i.qtyOnHand <= i.minStock " +
           "ORDER BY i.qtyOnHand ASC")
    List<InventoryItem> findLowStockItems();

    @Query("SELECT COALESCE(SUM(i.costPrice * i.qtyOnHand), 0) FROM InventoryItem i " +
           "WHERE i.deletedAt IS NULL")
    java.math.BigDecimal getTotalStockValue();
}
