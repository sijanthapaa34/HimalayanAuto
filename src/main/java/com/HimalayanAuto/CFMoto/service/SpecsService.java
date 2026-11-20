package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public interface SpecsService {
    boolean existsByVariant_IdAndKey(UUID id, @NotBlank @Size(max = 60) String key);

    void createInternal(Variant variant,
                        @NotBlank @Size(max = 60) String key,
                        @NotBlank @Size(max = 120) String value,
                        @Size(max = 30) String unit,
                        @NotBlank @Size(max = 30) String group,
                        @Min(0) Integer displayOrder);
}
