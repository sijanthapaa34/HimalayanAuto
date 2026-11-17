package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.PurchaseOrderService;
import com.HimalayanAuto.CFMoto.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Purchase controller — purchasing module overview + dashboard.
 *
 * Different from PurchaseOrderController (which handles individual PO CRUD).
 * This controller provides aggregated purchasing views: total outstanding POs,
 * supplier payables summary, recent receipts.
 */
@RestController
@RequestMapping("/api/purchasing")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('purchasing.read')")
public class PurchaseController {

    private final PurchaseOrderService purchaseOrderService;
    private final SupplierService supplierService;

    /** GET /api/purchasing/summary — purchasing dashboard summary. */
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> summary() {
        // TODO: Aggregate: total outstanding POs, total payables, pending receipts
        return ResponseEntity.ok(ApiResponse.ok(java.util.Map.of(
            "pendingPOs", 0,
            "partialReceivedPOs", 0,
            "totalPayables", 0
        )));
    }

    /** GET /api/purchasing/recent-receipts — recently received goods. */
    @GetMapping("/recent-receipts")
    public ResponseEntity<ApiResponse<PagedResponse<PurchasingDtos.PurchaseOrderResponse>>> recentReceipts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.list(null, "RECEIVED", null, page, size)));
    }
}
