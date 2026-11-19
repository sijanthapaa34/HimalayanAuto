package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.motorcycle.BrandDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.service.BrandService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {
    private final BrandRepository brandRepository;
    private final Helper helper;
    private final MotorcycleMapper motorcycleMapper;

    @Override
    public Brand createInternal(String brandName) {
        Brand brand=new Brand();
        brand.setName(brandName);
        brand.setSlug(helper.convertToSlug(brandName));
        return brandRepository.save(brand);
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
