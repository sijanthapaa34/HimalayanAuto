package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MotorcycleModelRepository extends JpaRepository<MotorcycleModel, UUID> {
    Optional<MotorcycleModel> findBySlugAndDeletedAtIsNull(String slug);

    Optional<MotorcycleModel> findBySlug(@NotBlank @Size(max = 40) String slug);
    Optional<MotorcycleModel> findByIdAndDeletedAtIsNull(UUID modelId);
    Collection<MotorcycleModel> findByBrand_Slug(String slug);

    boolean existsByBrand_IdAndSlugAndDeletedAtIsNull(UUID id, String slug);

    List<MotorcycleModel> findByDeletedAtIsNullOrderByBrand_NameAscNameAsc();
    List<MotorcycleModel> findByBrand_IdAndDeletedAtIsNullOrderByNameAsc(UUID brandId);

    List<MotorcycleModel> findByBrand_SlugAndDeletedAtIsNull(String slug);
}
