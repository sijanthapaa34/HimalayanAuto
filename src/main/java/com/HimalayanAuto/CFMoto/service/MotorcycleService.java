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
    PagedResponse<MotorcycleDtos.MotorcycleListResponse> list(MotorcycleStatus status, UUID variantId, String brand, String search, int page, int size);
    MotorcycleDtos.MotorcycleResponse updateStatus(UUID id, MotorcycleDtos.MotorcycleStatusUpdateRequest req, UserPrincipal actor);
    MotorcycleDtos.MotorcycleResponse reserve(UUID id, MotorcycleDtos.ReserveMotorcycleRequest req, UserPrincipal actor);
    MotorcycleDtos.MotorcycleResponse releaseReservation(UUID id, String reason, UserPrincipal actor);

    // Public
    java.util.List<MotorcycleDtos.PublicMotorcycleResponse> listPublic();
    // Statistics
    MotorcycleDtos.StatisticsResponse getStatistics();
}
