package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Dashboard controller — main admin dashboard with KPI tiles.
 *
 * Returns: inventory summary, sales summary, CRM summary, service summary,
 * financial summary, alerts — all in one call.
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('daily_log.read') or hasRole('OWNER') or hasRole('MANAGER')")
public class DashboardController {

    private final ReportService reportService;

    @GetMapping
    public ResponseEntity<ApiResponse<ReportDtos.DashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getDashboard()));
    }
}
