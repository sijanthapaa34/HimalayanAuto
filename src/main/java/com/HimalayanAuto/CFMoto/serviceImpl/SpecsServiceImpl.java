package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.model.catalog.Specification;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.repository.catalog.SpecificationRepository;
import com.HimalayanAuto.CFMoto.service.SpecsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SpecsServiceImpl implements SpecsService {
    private final SpecificationRepository specRepo;

    @Override
    public boolean existsByVariant_IdAndKey(UUID id, String key) {
        return specRepo.existsByVariant_IdAndKey(id, key);
    }

    @Override
    public void createInternal(Variant variant,
                               String key,
                               String value,
                               String unit,
                               String group,
                               Integer displayOrder) {
        Specification specification = new Specification();

        specification.setVariant(variant);
        specification.setKey(key);
        specification.setValue(value);
        specification.setUnit(unit);
        specification.setGroup(group);

        specification.setDisplayOrder(
                displayOrder != null
                        ? displayOrder
                        : 0
        );

        specRepo.save(specification);
    }
}
