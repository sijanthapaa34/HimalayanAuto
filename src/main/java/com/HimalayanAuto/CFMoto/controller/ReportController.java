package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.misc.MiscDtos;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.service.DailyActivityLogService;
import com.HimalayanAuto.CFMoto.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Report controller — all dealership reports.
 *
 * Reports: sales, inventory valuation, outstanding payments, service
 * performance, customer acquisition, daily activity log.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('reports.view_operational')")
public class ReportController {

    private final ReportService reportService;
    private final DailyActivityLogService dailyLogService;

    @GetMapping("/sales")
    public ResponseEntity<ApiResponse<ReportDtos.SalesReport>> salesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getSalesReport(start, end)));
    }

    @GetMapping("/inventory-valuation")
    @PreAuthorize("hasAuthority('inventory.read_cost')")
    public ResponseEntity<ApiResponse<ReportDtos.InventoryValuationReport>> inventoryValuation() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getInventoryValuation()));
    }

    @GetMapping("/outstanding-payments")
    @PreAuthorize("hasAuthority('reports.view_financial')")
    public ResponseEntity<ApiResponse<ReportDtos.OutstandingPaymentsReport>> outstandingPayments() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getOutstandingPayments()));
    }

    @GetMapping("/service-performance")
    public ResponseEntity<ApiResponse<ReportDtos.ServicePerformanceReport>> servicePerformance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getServicePerformance(start, end)));
    }

    @GetMapping("/customer-acquisition")
    public ResponseEntity<ApiResponse<ReportDtos.CustomerAcquisitionReport>> customerAcquisition() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getCustomerAcquisition()));
    }

    // ===== Daily Activity Log =====

    @GetMapping("/daily-log")
    @PreAuthorize("hasAuthority('daily_log.read')")
    public ResponseEntity<ApiResponse<List<MiscDtos.DailyLogResponse>>> dailyLog() {
        return ResponseEntity.ok(ApiResponse.ok(dailyLogService.getByDate(LocalDate.now())));
    }

    @GetMapping("/daily-log/{date}")
    @PreAuthorize("hasAuthority('daily_log.read')")
    public ResponseEntity<ApiResponse<List<MiscDtos.DailyLogResponse>>> dailyLogByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(dailyLogService.getByDate(date)));
    }

    @GetMapping("/daily-log/range")
    @PreAuthorize("hasAuthority('daily_log.read')")
    public ResponseEntity<ApiResponse<List<MiscDtos.DailyLogResponse>>> dailyLogRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.ok(dailyLogService.getByDateRange(start, end)));
    }
}
