package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.service.MotorcycleModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MotorcycleModelServiceImpl implements MotorcycleModelService {

    private final Helper helper;
    private final MotorcycleModelRepository modelRepo;
    private final MotorcycleMapper mapper;

    @Override
    public Optional<MotorcycleModel> findBySlug(String modelName) {
        String slug = helper.convertToSlug(modelName);
        return modelRepo.findBySlug(slug);
    }

    @Override
    public MotorcycleModel createInternal(Brand brand, String name, Integer modelYear,
                                          BigDecimal displacement, String category,
                                          String warranty, String description,
                                          String websiteDescription, String heroImageUrl,
                                          Boolean isActive, Boolean isPublished) {

            MotorcycleModel model = new MotorcycleModel();

            model.setBrand(brand);
            model.setName(name);
            model.setSlug(helper.convertToSlug(name));
            model.setModelYear(modelYear);
            model.setDisplacement(displacement);
            model.setCategory(category);
            model.setWarranty(warranty);
            model.setDescription(description);
            model.setWebsiteDescription(websiteDescription);
            model.setHeroImageUrl(heroImageUrl);

            model.setIsActive(
                    isActive != null
                            ? isActive
                            : true
            );

            model.setIsPublished(
                    isPublished != null
                            ? isPublished
                            : false
            );

            return modelRepo.save(model);
    }

    @Override
    @Transactional(readOnly = true)
    public MotorcycleDtos.ModelDetailResponse getModelBySlug(String slug) {
        MotorcycleModel model = modelRepo.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("MotorcycleModel", "slug", slug));

        MotorcycleDtos.ModelDetailResponse detail = mapper.toModelDetail(model);
        // TODO: Load variants + specifications
        return detail;
    }
}
