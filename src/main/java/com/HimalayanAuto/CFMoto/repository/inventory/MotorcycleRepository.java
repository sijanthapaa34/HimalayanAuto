package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MotorcycleRepository extends JpaRepository<Motorcycle, UUID> {

    boolean existsByEngineNo(String engineNo);
    @Query("SELECT m FROM Motorcycle m " +
           "LEFT JOIN m.variant v " +
           "LEFT JOIN v.model model " +
           "WHERE m.deletedAt IS NULL " +
           "AND (:status IS NULL OR m.status = :status) " +
           "AND (:variantId IS NULL OR m.variant.id = :variantId) " +
           "AND (:brand IS NULL OR LOWER(model.brand.name) LIKE LOWER(CONCAT('%', :brand, '%'))) " +
           "AND (:search IS NULL OR " +
           "     LOWER(m.stockId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(m.engineNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(m.vin) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(m.regNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(model.name) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY m.createdAt DESC")
    Page<Motorcycle> findByFilters(@Param("status")MotorcycleStatus status,
                                   @Param("variantId") UUID variantId,
                                   @Param("brand") String brand,
                                   @Param("search") String search,
                                   Pageable pageable);

    @Query("SELECT m FROM Motorcycle m WHERE m.deletedAt IS NULL AND m.status = 'AVAILABLE' " +
           "AND m.isPricePublished = TRUE ORDER BY m.createdAt DESC")
    List<Motorcycle> findAvailablePublic();

    long countByStatusAndDeletedAtIsNull(MotorcycleStatus status);

    boolean existsByVin(@NotBlank @Size(max = 17) String vin);
}
