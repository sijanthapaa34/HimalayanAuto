package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.repository.catalog.VariantRepository;
import com.HimalayanAuto.CFMoto.service.VariantService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VariantServiceImpl implements VariantService {

    private final VariantRepository variantRepo;
    private final Helper helper;

    @Override
    public Optional<Variant> findByModel_IdAndName(UUID id, String name) {
        return variantRepo.findByModel_IdAndName(id, name);
    }

    @Override
    public Variant createInternal(MotorcycleModel model, String name, String color, String colorHex, BigDecimal priceNpr, Boolean isPublished, Integer displayOrder) {
        Variant variant = new Variant();

        variant.setModel(model);
        variant.setName(name);
        variant.setSlug(helper.convertToSlug(name));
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
    public Map<String, String> getVariantsByModelSlug(String slug) {
        return variantRepo.findByModel_Slug(slug)
                .stream()
                .collect(Collectors.toMap(
                        Variant::getSlug,
                        Variant::getName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }
}
