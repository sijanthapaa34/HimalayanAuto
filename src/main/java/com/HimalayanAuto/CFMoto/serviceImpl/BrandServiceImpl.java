package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.service.BrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.cfg.MapperBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {
    private final BrandRepository brandRepository;
    private final Helper helper;
    private final MotorcycleMapper motorcycleMapper;

    @Override
    public Brand createInternal(
            String brandName,
            String logoUrl,
            String description,
            Integer displayOrder
    ) {
        Brand brand = new Brand();

        brand.setName(brandName);
        brand.setSlug(helper.convertToSlug(brandName));
        brand.setDescription(description);
        brand.setLogoUrl(logoUrl);

        brand.setDisplayOrder(
                displayOrder != null ? displayOrder : 0
        );

        return brandRepository.save(brand);
    }

    @Override
    public Optional<Brand> findBySlug(String brandName) {
        String slug = helper.convertToSlug(brandName);
        return brandRepository.findBySlug(slug);
    }

    @Override
    public Map<String, String> getAllBrands() {
        return brandRepository.findAllByDeletedAtIsNull()
                .stream()
                .collect(Collectors.toMap(
                        Brand::getSlug,
                        Brand::getName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }

    @Transactional
    public CatalogDtos.BrandResponse create(CatalogDtos.CreateBrandRequest req) {
        String slug = helper.convertToSlug(req.name());
        if (brandRepository.existsBySlugAndDeletedAtIsNull(slug))
            throw new BusinessException("DUPLICATE_BRAND", "Brand already exists: " + req.name());
        Brand b = createInternal(req.name(), req.logoUrl(), req.description(), req.displayOrder());
        return motorcycleMapper.toBrandResponse(b);
    }

    @Override
    public List<CatalogDtos.BrandResponse> list() {
        return brandRepository.findAllByDeletedAtIsNull().stream().map(motorcycleMapper::toBrandResponse).toList();
    }

    @Transactional
    public CatalogDtos.BrandResponse update(String slug, CatalogDtos.UpdateBrandRequest req) {
        Brand brand = brandRepository.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Brand", "slug", slug));

        if (req.name() != null) {
            String newSlug = helper.convertToSlug(req.name());

            if (!newSlug.equals(brand.getSlug())) {
                if (brandRepository.existsBySlugAndIdNot(newSlug, brand.getId())) {
                    throw new BusinessException("DUPLICATE_SLUG", "Slug already exists: " + newSlug);
                }
                brand.setSlug(newSlug);
            }
            brand.setName(req.name());
        }

        if (req.logoUrl() != null) brand.setLogoUrl(req.logoUrl());
        if (req.description() != null) brand.setDescription(req.description());
        if (req.displayOrder() != null) brand.setDisplayOrder(req.displayOrder());

        return motorcycleMapper.toBrandResponse(brandRepository.save(brand));
    }

    @Override
    public void softDelete(String slug) {
        Brand brand = brandRepository.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Brand", "slug", slug));

    }
}
