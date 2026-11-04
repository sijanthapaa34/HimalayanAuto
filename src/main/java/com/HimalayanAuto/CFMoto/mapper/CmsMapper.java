package com.HimalayanAuto.CFMoto.mapper;


import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.model.content.CmsPage;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * Maps between CmsPage entity and DTO.
 * Renders Markdown body to HTML in the response (handled in service layer).
 */
@Mapper(componentModel = "spring")
public interface CmsMapper {

    CmsMapper INSTANCE = Mappers.getMapper(CmsMapper.class);

    @Mapping(target = "bodyHtml", source = "bodyMarkdown")
    MiscDtos.CmsPageResponse toResponse(CmsPage page);
}
