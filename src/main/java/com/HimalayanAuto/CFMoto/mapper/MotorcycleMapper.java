package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.catalog.CatalogDtos;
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
    @Mapping(target="sellingPrice", source="variant.sellingPrice")
    MotorcycleDtos.MotorcycleResponse toResponse(Motorcycle motorcycle);

    @Mapping(target = "modelName", source = "variant.model.name")
    @Mapping(target = "variantName", source = "variant.name")
    @Mapping(target = "brandName", source = "variant.model.brand.name")
    @Mapping(target = "modelSlug", source = "variant.model.slug")
    @Mapping(target = "color", source = "variant.color")
    @Mapping(target = "variantSlug", ignore = true)
    @Mapping(target = "imageUrl", source = "variant.model.heroImageUrl")
    @Mapping(target="sellingPrice", source="variant.sellingPrice")
    MotorcycleDtos.PublicMotorcycleResponse toPublicResponse(Motorcycle motorcycle);

    MotorcycleDtos.MotorcycleEventResponse toEventResponse(MotorcycleEvent event);

    // ===== Catalog =====

    CatalogDtos.VariantResponse toVariantResponse(Variant variant);

    CatalogDtos.SpecResponse toSpecResponse(Specification spec);

    @Mapping(target = "brandId", source = "m.brand.id")
    @Mapping(target = "brandName", source = "m.brand.name")
    CatalogDtos.ModelResponse toModelDetail(MotorcycleModel m);

    CatalogDtos.BrandResponse toBrandResponse(Brand brand);

    @Mapping(target="sellingPrice", source="motorcycle.variant.sellingPrice")
    @Mapping(target="modelName", source="motorcycle.variant.model.name")
    @Mapping(target="color", source="motorcycle.variant.color")
    MotorcycleDtos.MotorcycleListResponse toListResponse(Motorcycle motorcycle);

    @Mapping(target = "brandId", source = "m.brand.id")
    @Mapping(target = "brandName", source = "m.brand.name")
    CatalogDtos.ModelResponse toModelResponse(MotorcycleModel m);
}
