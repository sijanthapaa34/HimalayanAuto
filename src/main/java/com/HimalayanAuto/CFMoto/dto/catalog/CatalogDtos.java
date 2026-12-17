package com.HimalayanAuto.CFMoto.dto.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class CatalogDtos {

    // ---- Brand ----
    public record CreateBrandRequest(
            @NotBlank @Size(max = 100) String name,
            String logoUrl,
            String description,
            Integer displayOrder) {}

    public record UpdateBrandRequest(
            @Size(max = 100) String name, String logoUrl, String description,
            Integer displayOrder, Boolean isActive) {}

    public record BrandResponse(UUID id, String name, String slug, String logoUrl,
                                String description, Integer displayOrder, Boolean isActive) {}

    // ---- Model ----
    public record CreateModelRequest(
            @NotNull String brandSlug,
            @NotBlank String name,
            @NotNull Integer modelYear,
            @NotNull BigDecimal displacement,
            @NotBlank String category,
            String warranty,
            String description,
            String websiteDescription,
            Boolean isActive,
            Boolean isPublished) {}

    public record UpdateModelRequest(
            String name,
            Integer modelYear,
            @Positive BigDecimal displacement,
            String category,
            String warranty,
            String description,
            String websiteDescription,
            Boolean isActive,
            Boolean isPublished
    ) {}

    public record ModelResponse(UUID id, UUID brandId, String brandName, String name, String slug,
                                Integer modelYear, Integer displacement, String category,
                                String warranty, Boolean isActive, Boolean isPublished) {}

    // ---- Variant (= one sellable model+trim+color) ----
    public record CreateVariantRequest(
            @NotNull UUID modelId,
            @NotBlank String name,
            @NotBlank String color,
            String colorHex,
            @NotNull @Positive BigDecimal priceNpr,
            @Positive BigDecimal sellingPrice,
            Boolean isPublished,
            Integer displayOrder,
            @Valid List<SpecRequest> specifications) {}

    public record UpdateVariantRequest(
            String name,
            String color,
            String colorHex,
            @Positive BigDecimal priceNpr,
            @Positive BigDecimal sellingPrice,
            Boolean isPublished,
            Integer displayOrder,
            @Valid List<SpecRequest> specifications
    ) {}

    public record VariantResponse(UUID id, UUID modelId, String modelName, String name,
                                  String color, String colorHex, BigDecimal priceNpr,BigDecimal sellingPrice,
                                  Boolean isPublished, Integer displayOrder,
                                  List<SpecResponse> specifications) {}

    // ---- Specs ----
    public record SpecRequest(@NotBlank String key, @NotBlank String value,
                              String unit, String group, Integer displayOrder) {}

    public record SpecResponse(UUID id, String key, String value, String unit,
                               String group, Integer displayOrder) {}
}