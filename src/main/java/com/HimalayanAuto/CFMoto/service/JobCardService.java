package com.HimalayanAuto.CFMoto.service;


import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.dto.workshop.WorkshopDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.UUID;

public interface JobCardService {
    ServiceDtos.JobCardResponse create(ServiceDtos.CreateJobCardRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse getById(UUID id);
    ServiceDtos.JobCardResponse update(UUID id, ServiceDtos.UpdateJobCardRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse advanceStatus(UUID id, ServiceDtos.AdvanceJobCardStatusRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse addPart(UUID id, ServiceDtos.AddJobCardPartRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse addLabour(UUID id, ServiceDtos.AddJobCardLabourRequest req, UserPrincipal actor);
    ServiceDtos.JobCardResponse finalize(UUID id, ServiceDtos.FinalizeJobCardRequest req, UserPrincipal actor);
    PagedResponse<ServiceDtos.JobCardResponse> list(UUID technicianId, UUID advisorId, JobCardStatus status, int page, int size);
    WorkshopDtos.StatisticsResponse getStatistics();
}
