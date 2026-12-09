package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VariantRepository extends JpaRepository<Variant, UUID> {
    List<Variant> findByModelIdAndIsPublishedTrueAndDeletedAtIsNullOrderByDisplayOrder(UUID modelId);
    Optional<Variant> findByModel_IdAndName(UUID id, @NotBlank @Size(max = 80) String name);
    Collection<Variant> findByModel_Slug(String slug);

    Optional<Variant> findByIdAndDeletedAtIsNull(UUID uuid);

    boolean existsByModel_IdAndDeletedAtIsNull(UUID modelId);

    boolean existsByModel_IdAndNameIgnoreCaseAndColorIgnoreCaseAndDeletedAtIsNull(UUID id, @NotBlank String name, @NotBlank String color);
}
