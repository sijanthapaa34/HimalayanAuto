
package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryCategory;
import com.HimalayanAuto.CFMoto.model.common.enums.InventorySubcategory;
import com.HimalayanAuto.CFMoto.model.inventory.InventoryItem;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {

    Optional<InventoryItem> findBySkuAndDeletedAtIsNull(String sku);

    Optional<InventoryItem> findByBarcodeAndDeletedAtIsNull(String barcode);

    @Query("""
        SELECT i FROM InventoryItem i
        LEFT JOIN i.defaultSupplier supplier
        LEFT JOIN i.brand brand
        WHERE i.deletedAt IS NULL
          AND (:itemType IS NULL OR i.itemType = :itemType)
          AND (:category IS NULL OR i.category = :category)
          AND (:subcategory IS NULL OR i.subcategory = :subcategory)
          AND (:brand IS NULL OR LOWER(brand.name) = LOWER(:brand))
          AND (:supplierId IS NULL OR supplier.id = :supplierId)
          AND (
              :search IS NULL
              OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(brand.name) LIKE LOWER(CONCAT('%', :search, '%'))
          )
          AND (:lowStockOnly = FALSE OR (i.qtyOnHand > 0 AND i.qtyOnHand <= i.minStock))
          AND (:inStockOnly = FALSE OR i.qtyOnHand > i.minStock)
          AND (:outOfStockOnly = FALSE OR i.qtyOnHand <= 0)
        ORDER BY i.name
        """)
    Page<InventoryItem> findByFilters(
            @Param("itemType") InventoryItemType itemType,
            @Param("category") InventoryCategory category,
            @Param("subcategory") InventorySubcategory subcategory,
            @Param("brand") String brand,
            @Param("supplierId") UUID supplierId,
            @Param("search") String search,
            @Param("lowStockOnly") boolean lowStockOnly,
            @Param("inStockOnly") boolean inStockOnly,
            @Param("outOfStockOnly") boolean outOfStockOnly,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT b FROM InventoryItem i
        JOIN i.brand b
        WHERE i.deletedAt IS NULL
          AND i.itemType = :itemType
        ORDER BY b.name
        """)
    List<Brand> findDistinctBrandsByItemType(
            @Param("itemType") InventoryItemType itemType
    );

    @Query("""
        SELECT i FROM InventoryItem i
        WHERE i.deletedAt IS NULL
          AND i.itemType = :itemType
          AND i.isPublished = TRUE
          AND i.qtyOnHand > 0
        ORDER BY i.name
        """)
    List<InventoryItem> findPublishedInStock(
            @Param("itemType") InventoryItemType itemType
    );

    @Query("""
        SELECT i FROM InventoryItem i
        WHERE i.deletedAt IS NULL
          AND i.qtyOnHand <= i.minStock
        ORDER BY i.qtyOnHand ASC
        """)
    List<InventoryItem> findLowStockItems();

    @Query("""
        SELECT COALESCE(SUM(i.costPrice * i.qtyOnHand), 0)
        FROM InventoryItem i
        WHERE i.deletedAt IS NULL
        """)
    java.math.BigDecimal getTotalStockValue();

    boolean existsBySku(@NotBlank String sku);

    boolean existsByBarcode(String barcode);

    Optional<InventoryItem> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryItem i WHERE i.id = :id AND i.deletedAt IS NULL")
    Optional<InventoryItem> findByIdForUpdate(@Param("id") UUID id);
}
