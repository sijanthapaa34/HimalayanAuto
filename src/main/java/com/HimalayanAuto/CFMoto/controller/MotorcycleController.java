package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.MotorcycleModelService;
import com.HimalayanAuto.CFMoto.service.MotorcycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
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
    private final MotorcycleModelService modelService;

    // ===== Public endpoints (no auth) =====

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<MotorcycleDtos.PublicMotorcycleResponse>>> listPublic() {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.listPublic()));
    }

    @GetMapping("/brands")
    public ResponseEntity<ApiResponse<Map<String, String>>> getAllBrands() {
        return ResponseEntity.ok(
                ApiResponse.ok(modelService.getAllBrands())
        );
    }

    @GetMapping("/brands/{slug}/models")
    public ResponseEntity<ApiResponse<Map<String, String>>> getModelsByBrandSlug(
            @PathVariable String slug) {
        return ResponseEntity.ok(
                ApiResponse.ok(modelService.getModelsByBrandSlug(slug))
        );
    }

    @GetMapping("/models/{slug}/variants")
    public ResponseEntity<ApiResponse<Map<String, String>>> getVariantsByModelSlug(
            @PathVariable String slug) {
        return ResponseEntity.ok(
                ApiResponse.ok(modelService.getVariantsByModelSlug(slug))
        );
    }

    @GetMapping("/public/models/{slug}")
    public ResponseEntity<ApiResponse<MotorcycleDtos.ModelDetailResponse>> getModelBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(modelService.getModelBySlug(slug)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<MotorcycleDtos.MotorcycleListResponse>>> list(
            @RequestParam(required = false) MotorcycleStatus status,
            @RequestParam(required = false) UUID variantId,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean forJobCard,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        motorcycleService.list(
                                status, variantId, brand, search, forJobCard, page, size
                        )
                )
        );
    }
    @GetMapping("/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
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
