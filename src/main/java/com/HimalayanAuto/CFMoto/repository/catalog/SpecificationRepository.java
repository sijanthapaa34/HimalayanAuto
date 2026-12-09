package com.HimalayanAuto.CFMoto.repository.catalog;

import com.HimalayanAuto.CFMoto.model.catalog.Specification;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpecificationRepository extends JpaRepository<Specification, UUID> {
    List<Specification> findByVariantIdOrderByGroupAscDisplayOrderAsc(UUID variantId);

    boolean existsByVariant_IdAndKey(java.util.UUID id, @NotBlank @Size(max = 60) String key);

    void deleteByVariant_Id(UUID id);
}
