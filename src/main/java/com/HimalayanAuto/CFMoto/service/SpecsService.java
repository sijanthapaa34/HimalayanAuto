package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public interface SpecsService {
    boolean existsByVariant_IdAndKey(UUID id, String key);
    void createInternal(Variant variant, String key, String value, String unit, String group, Integer displayOrder);
    void validateUniqueKeys(List<CatalogDtos.SpecRequest> specs);
    void replaceForVariant(Variant variant, List<CatalogDtos.SpecRequest> specs);
}
