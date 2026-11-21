package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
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
                           Boolean isPublished,
                           @Min(0) Integer intedisplayOrderger);

    Map<String, String> getVariantsByModelSlug(String slug);
}
