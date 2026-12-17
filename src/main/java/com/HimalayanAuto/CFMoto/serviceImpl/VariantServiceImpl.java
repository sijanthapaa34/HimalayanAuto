package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Specification;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.service.SpecsService;
import com.HimalayanAuto.CFMoto.service.VariantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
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
    public Variant createInternal(MotorcycleModel model, String name, String color, String colorHex, BigDecimal priceNpr, BigDecimal sellingPrice, Boolean isPublished, Integer displayOrder) {
        Variant variant = new Variant();

        variant.setModel(model);
        variant.setName(name);
        variant.setSlug(helper.convertToSlug(name + " " + color));
        variant.setColor(color);
        variant.setColorHex(colorHex);
        variant.setPriceNpr(priceNpr);
        variant.setSellingPrice(sellingPrice);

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
        return variantRepo.findByModel_SlugAndDeletedAtIsNull(slug)
                .stream()
                .map(motorcycleMapper::toVariantResponse)
                .toList();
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
                req.priceNpr(), req.sellingPrice() ,Boolean.TRUE.equals(req.isPublished()), req.displayOrder());

        specsService.replaceForVariant(v, req.specifications());

        return motorcycleMapper.toVariantResponse(v);
    }

    @Override
    public List<CatalogDtos.VariantResponse> list() {
        return variantRepo.findAllByDeletedAtIsNull().stream().map(motorcycleMapper::toVariantResponse).toList();
    }
    @Transactional
    public CatalogDtos.VariantResponse update(
            UUID id,
            CatalogDtos.UpdateVariantRequest req
    ) {
        Variant variant = variantRepo.findByIdWithSpecifications(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Variant not found"));

        // Update variant fields only when provided
        if (req.name() != null) {variant.setName(req.name());}
        if (req.color() != null) {variant.setColor(req.color());}
        if (req.colorHex() != null) {variant.setColorHex(req.colorHex());}
        if (req.priceNpr() != null) {variant.setPriceNpr(req.priceNpr());}
        if (req.sellingPrice() != null) {variant.setSellingPrice(req.sellingPrice());}
        if (req.isPublished() != null) {variant.setIsPublished(req.isPublished());}
        if (req.displayOrder() != null) {variant.setDisplayOrder(req.displayOrder());}
        // Update specifications only when supplied
        if (req.specifications() != null) {
            Map<String, Specification> existingSpecs =
                    variant.getSpecifications().stream()
                            .collect(Collectors.toMap(
                                    Specification::getKey,
                                    Function.identity()
                            ));

            Set<String> requestKeys = new HashSet<>();
            for (CatalogDtos.SpecRequest specReq : req.specifications()) {
                if (!requestKeys.add(specReq.key())) {
                    throw new IllegalArgumentException(
                            "Duplicate specification key: " + specReq.key());
                }
                Specification specification =
                        existingSpecs.get(specReq.key());
                // Create if key doesn't exist
                if (specification == null) {
                    specification = new Specification();
                    specification.setVariant(variant);
                    specification.setKey(specReq.key());
                    specification.setDisplayOrder(
                            specReq.displayOrder() != null
                                    ? specReq.displayOrder()
                                    : 0
                    );
                    variant.getSpecifications().add(specification);
                }
                // Update specification fields
                specification.setValue(specReq.value());
                specification.setUnit(specReq.unit());
                specification.setGroup(specReq.group());

                if (specReq.displayOrder() != null) {
                    specification.setDisplayOrder(specReq.displayOrder());
                }
            }
        }
        variantRepo.save(variant);
        return motorcycleMapper.toVariantResponse(variant);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Variant variant = variantRepo.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Variant not found"));

        if (variant.getDeletedAt() != null) {
            throw new IllegalStateException("Variant is already deleted");
        }

        variant.setDeletedAt(LocalDateTime.now()
                .atZone(ZoneId.of("Asia/Kathmandu"))
                .toInstant());
        variantRepo.save(variant);
    }
}
