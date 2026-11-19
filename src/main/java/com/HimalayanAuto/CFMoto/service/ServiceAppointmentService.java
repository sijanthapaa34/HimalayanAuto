package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ServiceAppointmentService {
    ServiceDtos.ServiceAppointmentResponse submitPublic(ServiceDtos.PublicServiceAppointmentRequest req);
    ServiceDtos.ServiceAppointmentResponse getById(UUID id);
    ServiceDtos.ServiceAppointmentResponse update(UUID id, ServiceDtos.UpdateServiceAppointmentRequest req, UserPrincipal actor);
    List<ServiceDtos.ServiceAppointmentResponse> listByDateRange(UUID advisorId, ServiceAppointmentStatus status,
                                                                 Instant start, Instant end);
    
    // Statistics
    ServiceDtos.StatisticsResponse getStatistics();
}
