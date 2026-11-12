package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.ServiceAppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service appointment controller — customer service bookings.
 *
 * Public: POST /api/service-appointments/public (book from website)
 * Admin: GET list, PUT update (confirm, cancel, complete)
 */
@RestController
@RequestMapping("/api/service-appointments")
@RequiredArgsConstructor
public class ServiceAppointmentController {

    private final ServiceAppointmentService serviceAppointmentService;

    /** POST /api/service-appointments/public — public booking (no auth). */
    @PostMapping("/public")
    public ResponseEntity<ApiResponse<ServiceDtos.ServiceAppointmentResponse>> bookPublic(
            @Valid @RequestBody ServiceDtos.PublicServiceAppointmentRequest request) {
        return ResponseEntity.ok(ApiResponse.created(serviceAppointmentService.submitPublic(request)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('service.read')")
    public ResponseEntity<ApiResponse<List<ServiceDtos.ServiceAppointmentResponse>>> list(
            @RequestParam(required = false) UUID advisorId,
            @RequestParam(required = false) ServiceAppointmentStatus status,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(
            serviceAppointmentService.listByDateRange(advisorId, status, start, end)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('service.read')")
    public ResponseEntity<ApiResponse<ServiceDtos.ServiceAppointmentResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(serviceAppointmentService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('service.write')")
    public ResponseEntity<ApiResponse<ServiceDtos.ServiceAppointmentResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.UpdateServiceAppointmentRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(serviceAppointmentService.update(id, request, actor)));
    }
}
