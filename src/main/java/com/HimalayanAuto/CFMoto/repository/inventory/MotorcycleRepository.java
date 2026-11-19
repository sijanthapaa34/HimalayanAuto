package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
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

    Optional<Motorcycle> findByStockIdAndDeletedAtIsNull(String stockId);

    Optional<Motorcycle> findByEngineNo(String engineNo);

    boolean existsByEngineNo(String engineNo);
    boolean existsByChassisNo(String chassisNo);
    boolean existsByStockId(String stockId);

    @Query("SELECT m FROM Motorcycle m WHERE m.deletedAt IS NULL AND m.status = 'AVAILABLE' " +
           "AND m.isPricePublished = TRUE ORDER BY m.createdAt DESC")
    List<Motorcycle> findAvailablePublic();

    long countByStatusAndDeletedAtIsNull(MotorcycleStatus status);

//    boolean existsByVin(@Size(max = 17) String vin);
}
