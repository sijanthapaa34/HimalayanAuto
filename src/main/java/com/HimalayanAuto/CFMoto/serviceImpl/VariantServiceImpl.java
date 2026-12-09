package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.service.SpecsService;
import com.HimalayanAuto.CFMoto.service.VariantService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VariantServiceImpl implements VariantService {

    private final VariantRepository variantRepo;
    private final MotorcycleModelRepository modelRepository;
    private final SpecsService specsService;
    private final Helper helper;
    private final MotorcycleMapper motorcycleMapper;

    @Override
    public Optional<Variant> findByModel_IdAndName(UUID id, String name) {
        return variantRepo.findByModel_IdAndName(id, name);
    }

    @Override
    public Variant createInternal(MotorcycleModel model, String name, String color, String colorHex, BigDecimal priceNpr, Boolean isPublished, Integer displayOrder) {
        Variant variant = new Variant();

        variant.setModel(model);
        variant.setName(name);
        variant.setSlug(helper.convertToSlug(name + " " + color));
        variant.setColor(color);
        variant.setColorHex(colorHex);
        variant.setPriceNpr(priceNpr);

        variant.setIsPublished(
                isPublished != null
                        ? isPublished
                        : false
        );

        variant.setDisplayOrder(
                displayOrder != null
                        ? displayOrder
                        : 0
        );

        return variantRepo.save(variant);
    }

    @Override
    public List<CatalogDtos.VariantResponse> getVariantsByModelSlug(String slug) {
        return variantRepo.findByModel_Slug(slug)
                .stream().map(motorcycleMapper::toVariantResponse).toList();
    }

    @Transactional
    @Override
    public CatalogDtos.VariantResponse create(CatalogDtos.CreateVariantRequest req) {
        MotorcycleModel model = modelRepository.findByIdAndDeletedAtIsNull(req.modelId())
                .orElseThrow(() -> new ResourceNotFoundException("MotorcycleModel", req.modelId()));

        if (variantRepo.existsByModel_IdAndNameIgnoreCaseAndColorIgnoreCaseAndDeletedAtIsNull(
                model.getId(), req.name(), req.color()))
            throw new BusinessException("DUPLICATE_VARIANT", "Variant with this name and color already exists");

        // validate specs BEFORE saving the variant, so bad input fails fast
        specsService.validateUniqueKeys(req.specifications());

        Variant v = createInternal(model, req.name(), req.color(), req.colorHex(),
                req.priceNpr(), Boolean.TRUE.equals(req.isPublished()), req.displayOrder());

        specsService.replaceForVariant(v, req.specifications());

        return motorcycleMapper.toVariantResponse(v);
    }

    @Override
    public List<CatalogDtos.VariantResponse> list() {
        return variantRepo.findAll().stream().map(motorcycleMapper::toVariantResponse).toList();
    }

}
