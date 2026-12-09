package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface BrandService {
    Brand createInternal(String brandName, String logoUrl,
                         String description,Integer displayOrder);

    Optional<Brand> findBySlug(@NotBlank @Size(max = 60) String name);

    Map<String, String> getAllBrands();

    CatalogDtos.BrandResponse create(CatalogDtos.CreateBrandRequest req);

    List<CatalogDtos.BrandResponse> list();

    CatalogDtos.BrandResponse update(String slug, CatalogDtos.UpdateBrandRequest req);

    void softDelete(String slug);
}
