package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.common.dto.PagedResponse;
import com.HimalayanAuto.CFMoto.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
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
@RequestMapping("/api/motorbikes")
@RequiredArgsConstructor
public class MotorbikeController {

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

    @GetMapping
    @PreAuthorize("hasAuthority('motorcycles.read') or hasAuthority('motorcycles.read_public')")
    public ResponseEntity<ApiResponse<PagedResponse<MotorcycleDtos.MotorcycleResponse>>> list(
            @RequestParam(required = false) MotorcycleStatus status,
            @RequestParam(required = false) UUID variantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.list(status, variantId, page, size)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('motorcycles.read') or hasAuthority('motorcycles.read_public')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('motorcycles.create')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> create(
            @Valid @RequestBody MotorcycleDtos.CreateMotorcycleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(motorcycleService.create(request, actor)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('motorcycles.update')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.UpdateMotorcycleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.update(id, request, actor)));
    }

    @PatchMapping("/{id}/sell-price")
    @PreAuthorize("hasAuthority('motorcycles.update_price')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> updateSellPrice(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.UpdateSellPriceRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.updateSellPrice(id, request, actor)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('motorcycles.update')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.MotorcycleStatusUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.updateStatus(id, request, actor)));
    }

    @PostMapping("/{id}/reserve")
    @PreAuthorize("hasAuthority('motorcycles.reserve')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> reserve(
            @PathVariable UUID id,
            @Valid @RequestBody MotorcycleDtos.ReserveMotorcycleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.reserve(id, request, actor)));
    }

    @DeleteMapping("/{id}/reservation")
    @PreAuthorize("hasAuthority('motorcycles.reserve')")
    public ResponseEntity<ApiResponse<MotorcycleDtos.MotorcycleResponse>> releaseReservation(
            @PathVariable UUID id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.releaseReservation(id, reason, actor)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('motorcycles.delete')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        motorcycleService.delete(id, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
