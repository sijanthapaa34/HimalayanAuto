package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.PurchaseOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Purchase order controller — PO lifecycle.
 *
 * Flow: create (DRAFT) → approve → order → receive goods (GRN) → close.
 * Receiving goods auto-updates: stock + cost price + supplier balance.
 */
@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<PurchasingDtos.PurchaseOrderListResponse>>> list(
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.list(supplierId, status, search, page, size)));
    }

    @GetMapping("/{id:[0-9a-fA-F-]{36}}")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> create(
            @Valid @RequestBody PurchasingDtos.CreatePurchaseOrderRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(purchaseOrderService.create(request, actor)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> approve(
            @PathVariable UUID id,
            @Valid @RequestBody PurchasingDtos.ApprovePurchaseOrderRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.approve(id, request, actor)));
    }

    @PostMapping("/{id}/order")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> order(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.order(id, actor)));
    }

    @PostMapping("/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> receiveGoods(
            @PathVariable UUID id,
            @Valid @RequestBody PurchasingDtos.ReceiveGoodsRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.receiveGoods(id, request, actor)));
    }

    @PostMapping("/{id}/items/{itemId}/register-bike")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> registerBike(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @Valid @RequestBody PurchasingDtos.RegisterBikeRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(purchaseOrderService.registerBike(id, itemId, req, actor)));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>> close(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(purchaseOrderService.close(id, actor)));
    }

    @PatchMapping("/{id}/payment-status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE')")
    public ResponseEntity<ApiResponse<PurchasingDtos.PurchaseOrderResponse>>
    updatePaymentStatus(
            @PathVariable UUID id,
            @Valid @RequestBody PurchasingDtos.UpdatePaymentStatusRequest request,
            @AuthenticationPrincipal UserPrincipal actor
    ) {
        return ResponseEntity.ok(
                ApiResponse.ok(
                        purchaseOrderService.updatePaymentStatus(
                                id,
                                request,
                                actor
                        )
                )
        );
    }
}
