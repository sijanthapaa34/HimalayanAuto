package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.MotorcycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Motorbike controller — motorcycle unit inventory management.
 *
 * Handles: CRUD for individual motorcycle units, lifecycle transitions
 * (reserve, sell, deliver), sell price updates.
 *
 * Public GET endpoints (no auth) for the website inventory listing.
 * Admin endpoints (JWT + RBAC) for staff dashboard.
 */
@RestController
@RequestMapping("/api/motorcycles")
@RequiredArgsConstructor
public class MotorcycleController {

    private final MotorcycleService motorcycleService;

    // ===== Public endpoints (no auth) =====

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<MotorcycleDtos.PublicMotorcycleResponse>>> listPublic() {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.listPublic()));
    }

    @GetMapping("/public/models/{slug}")
    public ResponseEntity<ApiResponse<MotorcycleDtos.ModelDetailResponse>> getModelBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.getModelBySlug(slug)));
    }

    // ===== Admin endpoints (JWT + RBAC) =====

    @GetMapping("/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE', 'SALES')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.StatisticsResponse>> getStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.getStatistics()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE', 'SALES')")
    public ResponseEntity<ApiResponse<PagedResponse<MotorcycleDtos.MotorcycleResponse>>> list(
            @RequestParam(required = false) MotorcycleStatus status,
            @RequestParam(required = false) UUID variantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.list(status, variantId, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE', 'SALES')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> create(
            @Valid @RequestBody MotorcycleDtos.CreateMotorcycleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(motorcycleService.create(request, actor)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.UpdateMotorcycleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.update(id, request, actor)));
    }

    @PatchMapping("/{id}/sell-price")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> updateSellPrice(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.UpdateSellPriceRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.updateSellPrice(id, request, actor)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.MotorcycleStatusUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.updateStatus(id, request, actor)));
    }

    @PostMapping("/{id}/reserve")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> reserve(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.ReserveMotorcycleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.reserve(id, request, actor)));
    }

    @DeleteMapping("/{id}/reservation")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> releaseReservation(
            @PathVariable UUID id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.releaseReservation(id, reason, actor)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        motorcycleService.delete(id, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
