package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Staff controller — operational staff management.
 *
 * Different from UserController (which handles account/credential CRUD).
 * This controller handles: staff on duty, workload, shifts, performance.
 *
 * Manager+ access.
 */
@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER','MANAGER')")
public class StaffController {

    private final StaffService staffService;

    /** GET /api/staff/summary — staff count by category (sales vs service). */
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<StaffService.StaffSummaryResponse>> summary() {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getStaffSummary()));
    }

    /** GET /api/staff/on-duty — list staff on duty today. */
    @GetMapping("/on-duty")
    public ResponseEntity<ApiResponse<List<StaffService.StaffResponse>>> onDuty() {
        return ResponseEntity.ok(ApiResponse.ok(staffService.listOnDutyToday()));
    }

    /** GET /api/staff?category=SALES — list staff by category. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<StaffService.StaffResponse>>> list(
            @RequestParam String category) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.listByCategory(category)));
    }

    /** GET /api/staff/{id}/workload — current workload (inquiries, test rides, job cards). */
    @GetMapping("/{id}/workload")
    public ResponseEntity<ApiResponse<StaffService.StaffWorkloadResponse>> workload(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getWorkload(id, actor)));
    }

    /** POST /api/staff/{id}/shift — assign a shift (Phase 2). */
    @PostMapping("/{id}/shift")
    public ResponseEntity<ApiResponse<Void>> assignShift(
            @PathVariable UUID id,
            @RequestParam java.time.LocalDate date,
            @RequestParam String shift,
            @AuthenticationPrincipal UserPrincipal actor) {
        staffService.assignShift(id, date, shift, actor);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
