package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.JobCardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Job card controller — service workshop job cards.
 *
 * Lifecycle: CREATED → DIAGNOSING → AWAITING_APPROVAL → APPROVED →
 * IN_PROGRESS → QUALITY_CHECK → READY_FOR_DELIVERY → DELIVERED
 * (POST /{id}/finalize jumps IN_PROGRESS|QUALITY_CHECK → READY_FOR_DELIVERY;
 * PATCH /{id}/status enforces every other legal transition, incl. rework
 * QUALITY_CHECK → IN_PROGRESS and both cancellation branches).
 *
 * POST /{id}/parts adds a part line AND deducts stock via
 * StockMovement(ISSUE) — insufficient stock rolls the whole request back.
 * POST /{id}/labours sets the card's single labor line (the entity has one
 * labor charge per card, not a labor table).
 *
 * Authorization: hasAnyRole, NOT hasAuthority — permission codes
 * ('job_cards.read', ...) are never seeded and UserPrincipal only yields
 * ROLE_* authorities, so the old guards 403'd everyone including admins.
 */
@RestController
@RequestMapping("/api/job-cards")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
public class JobCardController {

    private final JobCardService jobCardService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ServiceDtos.JobCardResponse>>> list(
            @RequestParam(required = false) UUID technicianId,
            @RequestParam(required = false) UUID advisorId,
            @RequestParam(required = false) JobCardStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.list(technicianId, advisorId, status, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> create(
            @Valid @RequestBody ServiceDtos.CreateJobCardRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(jobCardService.create(request, actor)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.UpdateJobCardRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.update(id, request, actor)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> advanceStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.AdvanceJobCardStatusRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.advanceStatus(id, request, actor)));
    }

    @PostMapping("/{id}/parts")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> addPart(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.AddJobCardPartRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.addPart(id, request, actor)));
    }

    @PostMapping("/{id}/labours")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> addLabour(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.AddJobCardLabourRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.addLabour(id, request, actor)));
    }

    @PostMapping("/{id}/finalize")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','SERVICEPERSON')")
    public ResponseEntity<ApiResponse<ServiceDtos.JobCardResponse>> finalize(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.FinalizeJobCardRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.finalize(id, request, actor)));
    }
}
