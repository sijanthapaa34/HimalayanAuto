package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.customer.CustomerDtos;
import com.HimalayanAuto.CFMoto.dto.dashboard.DashboardDtos;
import com.HimalayanAuto.CFMoto.dto.inventory.InventoryDtos;
import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.dto.report.ReportDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;


/**
 * Dashboard controller — one call feeds all three role views of the admin
 * frontend (ADMIN / SERVICE / SALES read the same payload shape; the
 * frontend picks the view from the logged-in role).
 *
 * Authorization uses the supported role slugs. UserPrincipal also exposes
 * their canonical authorities for accounts that still have legacy role slugs.
 */

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final DashboardService dashboardService;
    private final MotorcycleService motorcycleService;
    private final InventoryService inventoryService;
    private final SupplierService supplierService;
    private final SaleService saleService;
    private final ServiceAppointmentService appointmentService;
    private final PaymentService paymentService;
    private final CustomerService customerService;
    private final ReportService reportService;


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
 // need to make service
//    @GetMapping("/stockMovements")
//    public ResponseEntity<ApiResponse<InventoryDtos.StatisticsResponse>> getStockMovementsStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(.getStatistics()));
//    }

    //figuring out if suppliers need statistics
//    @GetMapping("/suppliers")
//    public ResponseEntity<ApiResponse<SupplierD.StatisticsResponse>> getSuppliersStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(supplierService.getStatistics()));
//    }


    //need to make workshopService
//    @GetMapping("/workshop")
//    public ResponseEntity<ApiResponse<InventoryDtos.StatisticsResponse>> getWorkshopStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(workshopService.getStatistics()));
//    }


    //need to make ServiceAppointmentDtos
//    @GetMapping("/appointment")
//    public ResponseEntity<ApiResponse<ServiceAppointmentDtos.StatisticsResponse>> getServiceAppointmentStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(appointmentService.getStatistics()));
//    }

    //need to make SalesDtos
//    @GetMapping("/sales")
//    public ResponseEntity<ApiResponse<SalesDtos.StatisticsResponse>> getSalesStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(saleService.getStatistics()));
//    }

    //need to make PaymentDtos
//    @GetMapping("/payments")
//    public ResponseEntity<ApiResponse<PaymentDtos.StatisticsResponse>> getSuppliersStatistics() {
//        return ResponseEntity.ok(ApiResponse.ok(paymentService.getStatistics()));
//    }

    @GetMapping("/customer")
    public ResponseEntity<ApiResponse<CustomerDtos.StatisticsResponse>> getCustomersStatistics() {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getStatistics()));
    }

    @GetMapping("/report")
    public ResponseEntity<ApiResponse<ReportDtos.StatisticsResponse>> getSuppliersStatistics() {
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
