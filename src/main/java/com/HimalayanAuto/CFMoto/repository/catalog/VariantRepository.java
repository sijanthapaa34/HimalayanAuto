package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VariantRepository extends JpaRepository<Variant, UUID> {
    List<Variant> findByModelIdAndIsPublishedTrueAndDeletedAtIsNullOrderByDisplayOrder(UUID modelId);
    Optional<Variant> findByModel_IdAndName(UUID id, @NotBlank @Size(max = 80) String name);
    Optional<Variant> findByIdAndDeletedAtIsNull(UUID uuid);

    List<Variant> findAllByDeletedAtIsNull();

    boolean existsByModel_IdAndNameIgnoreCaseAndColorIgnoreCaseAndDeletedAtIsNull(UUID id, @NotBlank String name, @NotBlank String color);

    @EntityGraph(attributePaths = "specifications")
    @Query("SELECT v FROM Variant v WHERE v.id = :id")
    Optional<Variant> findByIdWithSpecifications(@Param("id") UUID id);
    Collection<Variant> findByModel_SlugAndDeletedAtIsNull(String slug);
}
