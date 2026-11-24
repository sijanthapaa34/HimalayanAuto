package com.HimalayanAuto.CFMoto.service;


import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.dto.workshop.WorkshopDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface JobCardService {
    ServiceDtos.JobCardResponse create(ServiceDtos.CreateJobCardRequest req, UserPrincipal currentUser);
    List<ServiceDtos.JobCardSummaryResponse> recent();
    ServiceDtos.JobCardResponse getById(UUID id);
    ServiceDtos.JobCardResponse update(UUID id, ServiceDtos.UpdateJobCardRequest req, UserPrincipal actor);
//    ServiceDtos.JobCardResponse advanceStatus(UUID id, ServiceDtos.AdvanceJobCardStatusRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse addPart(UUID id, ServiceDtos.AddJobCardPartRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse addLabour(UUID id, ServiceDtos.AddJobCardLabourRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse finalize(UUID id, ServiceDtos.FinalizeJobCardRequest req, UserPrincipal actor);
    Page<ServiceDtos.JobCardSummaryResponse> list(ServiceDtos.JobCardSearchCriteria jobCardSearchCriteria, Pageable pageable);
    WorkshopDtos.StatisticsResponse getStatistics();
}
