package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.config.Helper;
import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.exception.BusinessException;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.MotorcycleMapper;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.repository.catalog.BrandRepository;
import com.HimalayanAuto.CFMoto.repository.catalog.MotorcycleModelRepository;
import com.HimalayanAuto.CFMoto.service.BrandService;
import com.HimalayanAuto.CFMoto.service.MotorcycleModelService;
import com.HimalayanAuto.CFMoto.service.VariantService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MotorcycleModelServiceImpl implements MotorcycleModelService {

    private final Helper helper;
    private final MotorcycleModelRepository modelRepo;
    private final BrandService brandService;
    private final VariantService variantService;
    private final MotorcycleMapper mapper;
    private final BrandRepository brandRepository;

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

    @Transactional
    @Override
    public CatalogDtos.ModelResponse create(CatalogDtos.CreateModelRequest req) {
        Brand brand = brandRepository.findBySlugAndDeletedAtIsNull(req.brandSlug())
                .orElseThrow(() -> new ResourceNotFoundException("Brand", req.brandSlug()));
        String slug = helper.convertToSlug(req.name());
        if (modelRepo.existsByBrand_IdAndSlugAndDeletedAtIsNull(brand.getId(), slug))
            throw new BusinessException("DUPLICATE_MODEL", "Model already exists for this brand");
        MotorcycleModel m = createInternal(brand, req.name(), req.modelYear(), req.displacement(),
                req.category(), req.warranty(), req.description(), req.websiteDescription(),
                null, req.isActive(), req.isPublished());
        return mapper.toModelResponse(m);
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogDtos.ModelResponse getModelBySlug(String slug) {
        MotorcycleModel model = modelRepo.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("MotorcycleModel", "slug", slug));

        return mapper.toModelDetail(model);
    }

    @Override
    public Map<String, String> getModelsByBrandSlug(String slug) {
        return modelRepo.findByBrand_SlugAndDeletedAtIsNull(slug)
                .stream()
                .collect(Collectors.toMap(
                        MotorcycleModel::getSlug,
                        MotorcycleModel::getName,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
    }

    @Override
    public List<CatalogDtos.ModelResponse> list() {
        return modelRepo.findAll().stream().map(mapper::toModelResponse).toList();
    }

}
