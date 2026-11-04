package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;

import java.util.List;

public interface CmsService {
    MiscDtos.CmsPageResponse getPublicPage(String slug);
    MiscDtos.CmsPageResponse getPage(String slug);
    List<MiscDtos.CmsPageResponse> listFooterPages();
}
