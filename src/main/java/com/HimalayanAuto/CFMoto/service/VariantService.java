package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface VariantService {
    Optional<Variant> findByModel_IdAndName(UUID id, @NotBlank @Size(max = 80) String name);

    Variant createInternal(MotorcycleModel model,
                           @NotBlank @Size(max = 80) String name,
                           @Size(max = 40) String color,
                           @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorHex,
                           @NotNull @Positive BigDecimal priceNpr,
                           BigDecimal sellingPrice,
                           Boolean isPublished,
                           @Min(0) Integer intedisplayOrderger);

    List<CatalogDtos.VariantResponse> getVariantsByModelSlug(String slug);

    CatalogDtos.VariantResponse create(CatalogDtos.CreateVariantRequest req);

    List<CatalogDtos.VariantResponse> list();

    CatalogDtos.VariantResponse update(UUID id, CatalogDtos.@Valid UpdateVariantRequest req);

    void delete(UUID id);
}
