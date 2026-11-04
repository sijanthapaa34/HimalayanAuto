package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.exception.ResourceNotFoundException;
import com.HimalayanAuto.CFMoto.mapper.CmsMapper;
import com.HimalayanAuto.CFMoto.model.content.CmsPage;
import com.HimalayanAuto.CFMoto.repository.content.CmsPageRepository;
import com.HimalayanAuto.CFMoto.service.CmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CmsServiceImpl implements CmsService {

    private final CmsPageRepository cmsRepo;
    private final CmsMapper mapper;

    @Override
    public MiscDtos.CmsPageResponse getPublicPage(String slug) {
        CmsPage page = cmsRepo.findBySlugAndIsPublishedTrueAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("CmsPage", "slug", slug));
        // TODO: Render Markdown to HTML (use commonmark or flexmark library)
        return mapper.toResponse(page);
    }

    @Override
    public MiscDtos.CmsPageResponse getPage(String slug) {
        // For admin: return even unpublished pages
        CmsPage page = cmsRepo.findBySlugAndIsPublishedTrueAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("CmsPage", "slug", slug));
        return mapper.toResponse(page);
    }

    @Override
    public List<MiscDtos.CmsPageResponse> listFooterPages() {
        return cmsRepo.findByDisplayInFooterTrueAndIsPublishedTrueAndDeletedAtIsNullOrderByDisplayOrder().stream()
                .map(mapper::toResponse).toList();
    }
}
