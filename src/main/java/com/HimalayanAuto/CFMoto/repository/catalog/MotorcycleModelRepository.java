package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MotorcycleModelRepository extends JpaRepository<MotorcycleModel, UUID> {
    Optional<MotorcycleModel> findBySlugAndDeletedAtIsNull(String slug);

    boolean existsByVin(@Size(max = 17) String vin);

    Optional<MotorcycleModel> findByIdAndDeletedAtIsNull(UUID modelId);
}
