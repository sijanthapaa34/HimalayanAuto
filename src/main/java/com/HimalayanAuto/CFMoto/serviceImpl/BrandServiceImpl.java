package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.motorcycle.BrandDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.service.BrandService;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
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
        return brandRepository.findAll()
                .stream()
                .collect(Collectors.toMap(
                        Brand::getSlug,
                        Brand::getName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }

    @Transactional
    public BrandDtos.BrandResponse update(String slug, BrandDtos.BrandUpdateRequest req) {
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
}
