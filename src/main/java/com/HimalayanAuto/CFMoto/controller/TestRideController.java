package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.TestRideStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.TestRideService;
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
 * Test ride controller — test ride bookings.
 *
 * Public: POST /api/test-rides/public (book from website)
 * Admin: GET list by date range, PUT update (confirm, complete, cancel)
 */
@RestController
@RequestMapping("/api/test-rides")
@RequiredArgsConstructor
public class TestRideController {

    private final TestRideService testRideService;

    /** POST /api/test-rides/public — public booking (no auth). */
    @PostMapping("/public")
    public ResponseEntity<ApiResponse<ServiceDtos.TestRideResponse>> bookPublic(
            @Valid @RequestBody ServiceDtos.PublicTestRideRequest request) {
        return ResponseEntity.ok(ApiResponse.created(testRideService.submitPublic(request)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('test_rides.read')")
    public ResponseEntity<ApiResponse<List<ServiceDtos.TestRideResponse>>> list(
            @RequestParam(required = false) UUID salespersonId,
            @RequestParam(required = false) TestRideStatus status,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(
            testRideService.listByDateRange(salespersonId, status, start, end)));
    }

    @GetMapping("/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    @PreAuthorize("hasAuthority('test_rides.read')")
    public ResponseEntity<ApiResponse<ServiceDtos.TestRideResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(testRideService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('test_rides.write')")
    public ResponseEntity<ApiResponse<ServiceDtos.TestRideResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody ServiceDtos.UpdateTestRideRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(testRideService.update(id, request, actor)));
    }
}
