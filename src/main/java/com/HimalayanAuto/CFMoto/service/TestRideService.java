package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TestRideService {
    ServiceDtos.TestRideResponse submitPublic(ServiceDtos.PublicTestRideRequest req);
    ServiceDtos.TestRideResponse getById(UUID id);
    ServiceDtos.TestRideResponse update(UUID id, ServiceDtos.UpdateTestRideRequest req, UserPrincipal actor);
    List<ServiceDtos.TestRideResponse> listByDateRange(UUID salespersonId, TestRideStatus status,
                                                        Instant start, Instant end);
}
