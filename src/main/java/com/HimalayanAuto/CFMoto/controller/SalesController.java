package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * Sales controller — sales overview, dashboard, analytics (read-only).
 *
 * Different from SaleController (which handles individual sale CRUD).
 * This controller provides aggregated sales views: revenue, units sold,
 * breakdowns by brand/model/salesperson/day.
 */
@RestController
@RequestMapping("/api/sales-analytics")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('reports.view_operational')")
public class SalesController {

    private final ReportService reportService;

    /** GET /api/sales-analytics/report?start=&end= — full sales report. */
    @GetMapping("/report")
    public ResponseEntity<ApiResponse<ReportDtos.SalesReport>> salesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getSalesReport(start, end)));
    }

    /** GET /api/sales-analytics/outstanding — outstanding payments report. */
    @GetMapping("/outstanding")
    @PreAuthorize("hasAuthority('reports.view_financial')")
    public ResponseEntity<ApiResponse<ReportDtos.OutstandingPaymentsReport>> outstanding() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getOutstandingPayments()));
    }
}
