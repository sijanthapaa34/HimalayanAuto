package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.model.catalog.Specification;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.repository.catalog.SpecificationRepository;
import com.HimalayanAuto.CFMoto.service.SpecsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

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

    @Override
    public void validateUniqueKeys(List<CatalogDtos.SpecRequest> specs) {
        if (specs == null) return;
        Set<String> seen = new HashSet<>();
        for (var s : specs) {
            if (!seen.add(normalizeKey(s.key()))) {
                throw new BusinessException("DUPLICATE_SPECIFICATION_KEY",
                        "Duplicate specification key: " + s.key());
            }
        }
    }

    @Override
    @Transactional
    public void replaceForVariant(Variant variant, List<CatalogDtos.SpecRequest> specs) {
        List<CatalogDtos.SpecRequest> safe = specs == null ? List.of() : specs;
        validateUniqueKeys(safe);

        specRepo.deleteByVariant_Id(variant.getId());   // no-op for a new variant
        specRepo.flush();

        for (var s : safe) {
            createInternal(variant, normalizeKey(s.key()), s.value().trim(),
                    s.unit(), s.group(), s.displayOrder());
        }
    }

    private String normalizeKey(String key) {
        return key.trim().toLowerCase(Locale.ROOT);
    }
}
