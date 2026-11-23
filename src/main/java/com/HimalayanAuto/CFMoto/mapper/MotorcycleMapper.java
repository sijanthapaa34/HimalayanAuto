package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.motorcycle.BrandDtos;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.model.catalog.Brand;
import com.HimalayanAuto.CFMoto.model.catalog.MotorcycleModel;
import com.HimalayanAuto.CFMoto.model.catalog.Specification;
import com.HimalayanAuto.CFMoto.model.catalog.Variant;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.inventory.MotorcycleEvent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * Maps between Motorcycle entities and DTOs.
 *
 * MapStruct generates the implementation at compile time — no manual
 * field-by-field copying needed. Add custom mappings here when field
 * names don't match or transformations are required.
 *
 * Usage in service:
 *   MotorcycleMapper mapper = MotorcycleMapper.INSTANCE;
 *   MotorcycleDtos.MotorcycleResponse dto = mapper.toResponse(entity);
 */
@Mapper(componentModel = "spring")
public interface MotorcycleMapper {

    MotorcycleMapper INSTANCE = Mappers.getMapper(MotorcycleMapper.class);

    // ===== Entity → Response DTOs =====

    @Mapping(target = "modelName", source = "variant.model.name")
    @Mapping(target = "variantName", source = "variant.name")
    @Mapping(target = "brandName", source = "variant.model.brand.name")
    @Mapping(target = "variantId", source = "variant.id")
    @Mapping(target = "color", source = "variant.color")
    @Mapping(target = "colorHex", source = "variant.colorHex")
    @Mapping(target = "displacement", source = "variant.model.displacement")
    @Mapping(target = "warranty", source = "variant.model.warranty")
    @Mapping(target = "description", source = "variant.model.description")
    @Mapping(target = "events", ignore = true)
    MotorcycleDtos.MotorcycleResponse toResponse(Motorcycle motorcycle);

    @Mapping(target = "modelName", source = "variant.model.name")
    @Mapping(target = "variantName", source = "variant.name")
    @Mapping(target = "brandName", source = "variant.model.brand.name")
    @Mapping(target = "modelSlug", source = "variant.model.slug")
    @Mapping(target = "color", source = "variant.color")
    @Mapping(target = "variantSlug", ignore = true)
    @Mapping(target = "imageUrl", source = "variant.model.heroImageUrl")
    MotorcycleDtos.PublicMotorcycleResponse toPublicResponse(Motorcycle motorcycle);

    MotorcycleDtos.MotorcycleEventResponse toEventResponse(MotorcycleEvent event);

    // ===== Catalog =====

    MotorcycleDtos.VariantResponse toVariantResponse(Variant variant);

    MotorcycleDtos.SpecificationResponse toSpecResponse(Specification spec);

    @Mapping(target = "brandName", source = "brand.name")
    @Mapping(target = "brandSlug", source = "brand.slug")
    @Mapping(target = "variants", ignore = true)
    @Mapping(target = "specifications", ignore = true)
    MotorcycleDtos.ModelDetailResponse toModelDetail(MotorcycleModel model);

    BrandDtos.BrandResponse toBrandResponse(Brand brand);

    @Mapping(target = "modelName", source = "variant.model.name")
    @Mapping(target = "color", source = "variant.color")
    MotorcycleDtos.MotorcycleListResponse toListResponse(Motorcycle motorcycle);
}
