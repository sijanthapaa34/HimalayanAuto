package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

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

    MotorcycleDtos.ModelDetailResponse getModelBySlug(String slug);

    Map<String, String> getAllBrands();

    Map<String, String> getModelsByBrandSlug(String slug);

    Map<String, String> getVariantsByModelSlug(String slug);
}
