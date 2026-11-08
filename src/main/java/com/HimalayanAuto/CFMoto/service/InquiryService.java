package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.inquiry.InquiryDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InquiryStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.List;
import java.util.UUID;

public interface InquiryService {
    InquiryDtos.InquiryResponse submitPublic(InquiryDtos.PublicInquiryRequest req);
    InquiryDtos.InquiryResponse getById(UUID id);
    InquiryDtos.InquiryResponse update(UUID id, InquiryDtos.UpdateInquiryRequest req, UserPrincipal actor);
    InquiryDtos.InquiryResponse assign(UUID id, InquiryDtos.AssignInquiryRequest req, UserPrincipal actor);
    PagedResponse<InquiryDtos.InquiryResponse> list(UUID assignedTo, InquiryStatus status, int page, int size);
    List<InquiryDtos.InquirySummary> getPendingFollowUps(UserPrincipal actor);
}
