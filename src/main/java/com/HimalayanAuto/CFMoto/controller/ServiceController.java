package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.common.dto.PagedResponse;
import com.HimalayanAuto.CFMoto.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.JobCardService;
import com.HimalayanAuto.CFMoto.service.ReportService;
import com.HimalayanAuto.CFMoto.service.ServiceAppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

/**
 * Service controller — service module overview + dashboard.
 *
 * Aggregates: today's appointments, active job cards, service revenue,
 * technician workload. Individual CRUD is in ServiceAppointmentController
 * and JobCardController.
 */
@RestController
@RequestMapping("/api/service")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('service.read')")
public class ServiceController {

    private final ServiceAppointmentService appointmentService;
    private final JobCardService jobCardService;
    private final ReportService reportService;

    /** GET /api/service/dashboard — service module dashboard. */
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dashboard() {
        Instant todayStart = java.time.LocalDate.now()
                .atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        Instant tomorrowStart = todayStart.plusSeconds(86400);
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
            "appointmentsToday", appointmentService.listByDateRange(null, null, todayStart, tomorrowStart).size(),
            "activeJobCards", jobCardService.list(null, null, null, 0, 1000).getTotalElements()
        )));
    }

    /** GET /api/service/performance?start=&end= — service performance report. */
    @GetMapping("/performance")
    @PreAuthorize("hasAuthority('reports.view_operational')")
    public ResponseEntity<ApiResponse<ReportDtos.ServicePerformanceReport>> performance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getServicePerformance(start, end)));
    }
}
