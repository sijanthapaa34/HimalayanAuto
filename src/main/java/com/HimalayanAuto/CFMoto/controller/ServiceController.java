package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * Service controller — service module overview + dashboard.
 *
 * Provides the service performance report; job-card operations are handled
 * by the job-card controller.
 */
@RestController
@RequestMapping("/api/service")
@RequiredArgsConstructor
public class ServiceController {

    private final ReportService reportService;

    /** GET /api/service/performance?start=&end= — service performance report. */
    @GetMapping("/performance")
    public ResponseEntity<ApiResponse<ReportDtos.ServicePerformanceReport>> performance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getServicePerformance(start, end)));
    }
}
