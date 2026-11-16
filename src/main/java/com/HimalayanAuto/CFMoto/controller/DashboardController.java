package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.dashboard.DashboardDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dashboard controller — one call feeds all three role views of the admin
 * frontend (ADMIN / SERVICE / SALES read the same payload shape; the
 * frontend picks the view from the logged-in role).
 *
 * Authorization: hasAnyRole (NOT hasAuthority) on purpose. Authority codes
 * like 'daily_log.read' can never match today because permissions are not
 * seeded and UserPrincipal only yields ROLE_* authorities — the previous
 * controller's guard therefore 403'd every SALESPERSON/SERVICEPERSON.
 * hasAnyRole works with the authorities UserPrincipal actually produces.
 * Switch to permission codes once the permission seeding lands.
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER','MANAGER','SALESPERSON','SERVICEPERSON')")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<ApiResponse<DashboardDtos.DashboardPayload>> getDashboard(
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.get(actor)));
    }
}
