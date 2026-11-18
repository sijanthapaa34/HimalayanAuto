package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.SaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Sale controller — individual sale CRUD (create, add items, finalize, refund).
 *
 * Flow: POST create (DRAFT) → POST /{id}/items → POST /{id}/finalize
 * Finalize auto-deducts stock: motorcycles → SOLD, accessories/parts → StockMovement SALE.
 */
@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('sales.read')")
public class SaleController {

    private final SaleService saleService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<SaleDtos.SaleSummary>>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.list(start, end, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> create(
            @Valid @RequestBody SaleDtos.CreateSaleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(saleService.create(request, actor)));
    }

    @PostMapping("/checkout")
    @PreAuthorize("hasAuthority('sales.create') and hasAuthority('payments.record')")
    public ResponseEntity<ApiResponse<SaleDtos.PosCheckoutResponse>> checkout(
            @Valid @RequestBody SaleDtos.PosCheckoutRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(saleService.checkout(request, actor)));
    }

    @PostMapping("/{id}/items")
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> addItem(
            @PathVariable UUID id,
            @Valid @RequestBody SaleDtos.AddSaleItemRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.addItem(id, request, actor)));
    }

    @DeleteMapping("/{id}/items/{itemId}")
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> removeItem(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.removeItem(id, itemId, actor)));
    }

    @PostMapping("/{id}/finalize")
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> finalize(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.finalize(id, actor)));
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('sales.refund')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> refund(
            @PathVariable UUID id,
            @Valid @RequestBody SaleDtos.RefundRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.refund(id, request, actor)));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('sales.create')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> cancel(
            @PathVariable UUID id,
            @RequestParam String reason,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.cancel(id, reason, actor)));
    }
}
