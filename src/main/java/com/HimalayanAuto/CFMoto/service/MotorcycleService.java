package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.UUID;

public interface MotorcycleService {
    MotorcycleDtos.MotorcycleResponse create(MotorcycleDtos.CreateMotorcycleRequest req, UserPrincipal actor);
    MotorcycleDtos.MotorcycleResponse getById(UUID id);
    MotorcycleDtos.MotorcycleResponse update(UUID id, MotorcycleDtos.UpdateMotorcycleRequest req, UserPrincipal actor);
    MotorcycleDtos.MotorcycleResponse updateSellPrice(UUID id, MotorcycleDtos.UpdateSellPriceRequest req, UserPrincipal actor);
    void delete(UUID id, UserPrincipal actor);
    PagedResponse<MotorcycleDtos.MotorcycleResponse> list(MotorcycleStatus status, UUID variantId, int page, int size);
    MotorcycleDtos.MotorcycleResponse updateStatus(UUID id, MotorcycleDtos.MotorcycleStatusUpdateRequest req, UserPrincipal actor);
    MotorcycleDtos.MotorcycleResponse reserve(UUID id, MotorcycleDtos.ReserveMotorcycleRequest req, UserPrincipal actor);
    MotorcycleDtos.MotorcycleResponse releaseReservation(UUID id, String reason, UserPrincipal actor);

    // Public
    java.util.List<MotorcycleDtos.PublicMotorcycleResponse> listPublic();
    MotorcycleDtos.ModelDetailResponse getModelBySlug(String slug);
    
    // Statistics
    MotorcycleDtos.StatisticsResponse getStatistics();
}
