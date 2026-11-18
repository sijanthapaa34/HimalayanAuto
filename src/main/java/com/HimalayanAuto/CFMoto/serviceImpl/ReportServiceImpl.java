package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.repository.crm.CustomerRepository;
import com.HimalayanAuto.CFMoto.repository.crm.InquiryRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.InventoryItemRepository;
import com.HimalayanAuto.CFMoto.repository.inventory.MotorcycleRepository;
import com.HimalayanAuto.CFMoto.repository.sales.PaymentRepository;
import com.HimalayanAuto.CFMoto.repository.sales.SaleRepository;
import com.HimalayanAuto.CFMoto.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final SaleRepository saleRepo;
    private final MotorcycleRepository motorcycleRepo;
    private final InventoryItemRepository inventoryRepo;
    private final InquiryRepository inquiryRepo;
    private final CustomerRepository customerRepo;
    private final PaymentRepository paymentRepo;

    @Override
    public ReportDtos.DashboardResponse getDashboard() {
        Instant todayStart = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant tomorrowStart = todayStart.plusSeconds(86400);

        // Inventory
        ReportDtos.InventorySummary inventory = new ReportDtos.InventorySummary(
                motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.AVAILABLE),
                motorcycleRepo.countByStatusAndDeletedAtIsNull(MotorcycleStatus.RESERVED),
                saleRepo.countSince(monthStart),
                inventoryRepo.count(),
                inventoryRepo.findLowStockItems().size(),
                inventoryRepo.getTotalStockValue()
        );

        // Sales
        ReportDtos.SalesSummary sales = new ReportDtos.SalesSummary(
                saleRepo.countSince(todayStart),
                saleRepo.countSince(monthStart),
                saleRepo.totalRevenue(todayStart, tomorrowStart),
                saleRepo.totalRevenue(monthStart, Instant.now()),
                BigDecimal.ZERO // TODO: gross profit = revenue - COGS
        );

        // CRM
        ReportDtos.CrmSummary crm = new ReportDtos.CrmSummary(
                inquiryRepo.findByFilters(null, "NEW", org.springframework.data.domain.PageRequest.of(0, 1)).getTotalElements(),
                inquiryRepo.findPendingFollowUps().size(),
                0L, // TODO: test rides today
                0L
        );

        // Service
        ReportDtos.ServiceSummary service = new ReportDtos.ServiceSummary(0L, 0L, 0L);
        // TODO: Query service appointment + job card repos

        // Financial
        ReportDtos.FinancialSummary financial = new ReportDtos.FinancialSummary(
                BigDecimal.ZERO, // TODO: outstanding = SUM(grand_total - paid_amount)
                paymentRepo.findPendingCheques().size(),
                BigDecimal.ZERO // TODO: supplier payables
        );

        // Alerts
        List<ReportDtos.AlertItem> alerts = new ArrayList<>();
        // TODO: Build alerts from low-stock + pending follow-ups + overdue payments

        return new ReportDtos.DashboardResponse(inventory, sales, crm, service, financial, alerts);
    }

    @Override
    public ReportDtos.SalesReport getSalesReport(Instant start, Instant end) {
        // TODO: Build full sales report with breakdowns
        return new ReportDtos.SalesReport(start, end, 0, BigDecimal.ZERO, BigDecimal.ZERO,
                List.of(), List.of(), List.of(), List.of());
    }

    @Override
    public ReportDtos.InventoryValuationReport getInventoryValuation() {
        // TODO: Build valuation report
        return new ReportDtos.InventoryValuationReport(
                inventoryRepo.getTotalStockValue(), 0L, List.of(), List.of());
    }

    @Override
    public ReportDtos.OutstandingPaymentsReport getOutstandingPayments() {
        // TODO: Query sales with status INVOICED or PARTIAL
        return new ReportDtos.OutstandingPaymentsReport(BigDecimal.ZERO, List.of());
    }

    @Override
    public ReportDtos.ServicePerformanceReport getServicePerformance(Instant start, Instant end) {
        // TODO: Build service performance report
        return new ReportDtos.ServicePerformanceReport(0, 0, 0, BigDecimal.ZERO, List.of(), List.of());
    }

    @Override
    public ReportDtos.CustomerAcquisitionReport getCustomerAcquisition() {
        // TODO: Build customer acquisition report
        return new ReportDtos.CustomerAcquisitionReport(0, customerRepo.count(), List.of());
    }

    @Override
    public ReportDtos.StatisticsResponse getStatistics() {
        // TODO: Build statistics
        return null;
    }
}
