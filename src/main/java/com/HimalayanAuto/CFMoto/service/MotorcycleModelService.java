package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface MotorcycleModelService {
    Optional<MotorcycleModel> findBySlug(String modelName);

    MotorcycleModel createInternal(@NotBlank Brand brand,
                                   @NotBlank @Size(max = 60) String name,
                                   @NotNull @Min(1900) @Max(2100) Integer modelYear,
                                   @NotNull @Positive BigDecimal displacement,
                                   @NotBlank @Size(max = 30) String category,
                                   @Size(max = 100) String warranty,
                                   String description,
                                   String websiteDescription,
                                   @Size(max = 255) String heroImageUrl,
                                   Boolean isActive, Boolean isPublished);

    @Transactional
    CatalogDtos.ModelResponse create(CatalogDtos.CreateModelRequest req);

    CatalogDtos.ModelResponse getModelBySlug(String slug);

    Map<String, String> getModelsByBrandSlug(String slug);

    List<CatalogDtos.ModelResponse> list();

    CatalogDtos.ModelResponse update(UUID id, CatalogDtos.@Valid UpdateModelRequest req);

    void delete(UUID id);
}
