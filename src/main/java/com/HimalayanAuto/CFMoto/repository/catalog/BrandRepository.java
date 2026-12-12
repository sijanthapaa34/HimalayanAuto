package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {
    Optional<Brand> findBySlugAndDeletedAtIsNull(String slug);

    boolean existsBySlugAndIdNot(String newSlug, UUID id);

    List<Brand> findAllByDeletedAtIsNull();

    Optional<Brand> findBySlug(@NotBlank @Size(max = 40) String slug);

    boolean existsBySlugAndDeletedAtIsNull(String slug);
}
