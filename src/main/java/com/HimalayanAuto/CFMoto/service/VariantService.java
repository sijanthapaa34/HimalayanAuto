package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.constraints.*;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface VariantService {
    Optional<Variant> findByModel_IdAndName(UUID id, @NotBlank @Size(max = 80) String name);

    Variant createInternal(MotorcycleModel model, String name, String color, String colorHex, BigDecimal priceNpr, BigDecimal sellingPrice, Boolean isPublished, Integer displayOrder);

    List<CatalogDtos.VariantResponse> getVariantsByModelSlug(String slug);

    CatalogDtos.VariantResponse create(CatalogDtos.CreateVariantRequest req);

    List<CatalogDtos.VariantResponse> list();

    @Transactional
    CatalogDtos.VariantResponse update(CatalogDtos.UpdateVariantRequest variantRequest, UUID variantId);
}
