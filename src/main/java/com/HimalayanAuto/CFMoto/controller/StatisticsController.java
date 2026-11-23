package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.customer.CustomerDtos;
import com.HimalayanAuto.CFMoto.dto.dashboard.DashboardDtos;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.dto.payment.PaymentDtos;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.dto.workshop.WorkshopDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Statistics controller — provides aggregated statistics for various modules
 * used in the dashboard and analytics views.
 *
 * Authorization: All endpoints require authentication.
 * Role-specific filtering is applied at the service layer based on UserPrincipal.
 */

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final DashboardService dashboardService;
    private final MotorcycleService motorcycleService;
    private final InventoryService inventoryService;
    private final PurchaseOrderService purchaseOrderService;
    private final SaleService saleService;
    private final ServiceAppointmentService appointmentService;
    private final PaymentService paymentService;
    private final CustomerService customerService;
    private final ReportService reportService;
    private final JobCardService jobCardService;


    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardDtos.DashboardPayload>> getDashboard(
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.get(actor)));
    }

    @GetMapping("/motorcycle")
    public ResponseEntity<ApiResponse<MotorcycleDtos.StatisticsResponse>> getMotorcycleStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(motorcycleService.getStatistics()));
    }

    @GetMapping("/inventory")
    public ResponseEntity<ApiResponse<InventoryDtos.StatisticsResponse>> getInventoryStatistics(
            @RequestParam(required = false) InventoryItemType itemType) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getStatistics(itemType)));
    }

    @GetMapping("/workshop")
    public ResponseEntity<ApiResponse<WorkshopDtos.StatisticsResponse>> getWorkshopStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(jobCardService.getStatistics()));
    }


    @GetMapping("/appointment")
    public ResponseEntity<ApiResponse<ServiceDtos.StatisticsResponse>> getServiceAppointmentStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(appointmentService.getStatistics()));
    }

    @GetMapping("/purchase")
    public ResponseEntity<ApiResponse<PurchasingDtos.StatisticsResponse>> getPurchaseStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.getStatistics()));
    }

    @GetMapping("/sales")
    public ResponseEntity<ApiResponse<SaleDtos.StatisticsResponse>> getSalesStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(saleService.getStatistics()));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<PaymentDtos.StatisticsResponse>> getPaymentStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.getStatistics()));
    }

    @GetMapping("/customer")
    public ResponseEntity<ApiResponse<CustomerDtos.StatisticsResponse>> getCustomersStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getStatistics()));
    }

    @GetMapping("/report")
    public ResponseEntity<ApiResponse<ReportDtos.StatisticsResponse>> getReportStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getStatistics()));
    }

    //  this is for website
//    @GetMapping("/website")
//    public ResponseEntity<ApiResponse<InventoryDtos.StatisticsResponse>> getSuppliersStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(su.getStatistics()));
//    }
//
//    @GetMapping("/motorcycleListing")
//    public ResponseEntity<ApiResponse<InventoryDtos.StatisticsResponse>> getSuppliersStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(su.getStatistics()));
//    }
}
