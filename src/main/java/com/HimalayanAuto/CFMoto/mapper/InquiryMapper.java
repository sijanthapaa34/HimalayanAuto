package com.HimalayanAuto.CFMoto.mapper;

import com.HimalayanAuto.CFMoto.dto.inquiry.InquiryDtos;
import com.HimalayanAuto.CFMoto.model.crm.Inquiry;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * Maps between Inquiry entity and DTOs.
 */
@Mapper(componentModel = "spring")
public interface InquiryMapper {

    InquiryMapper INSTANCE = Mappers.getMapper(InquiryMapper.class);

    @Mapping(target = "customerName", ignore = true)
    @Mapping(target = "customerPhone", ignore = true)
    @Mapping(target = "assignedToName", ignore = true)
    @Mapping(target = "variantName", ignore = true)
    @Mapping(target = "motorcycleStockId", ignore = true)
    InquiryDtos.InquiryResponse toResponse(Inquiry inquiry);
}
