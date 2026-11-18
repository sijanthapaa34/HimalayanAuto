package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;

import java.time.Instant;

public interface ReportService {
    ReportDtos.DashboardResponse getDashboard();
    ReportDtos.SalesReport getSalesReport(Instant start, Instant end);
    ReportDtos.InventoryValuationReport getInventoryValuation();
    ReportDtos.OutstandingPaymentsReport getOutstandingPayments();
    ReportDtos.ServicePerformanceReport getServicePerformance(Instant start, Instant end);
    ReportDtos.CustomerAcquisitionReport getCustomerAcquisition();

    ReportDtos.StatisticsResponse getStatistics();
}
