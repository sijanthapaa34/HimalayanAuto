package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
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
import java.util.Locale;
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
public class SaleController {

    private final SaleService saleService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<SaleDtos.SaleSummary>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        SaleStatus saleStatus = parseEnum(status, SaleStatus.class);
        PaymentStatus parsedPaymentStatus = parseEnum(paymentStatus, PaymentStatus.class);
        InventoryItemType parsedType = parseEnum(type, InventoryItemType.class);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        saleService.list(saleStatus, parsedPaymentStatus, parsedType, search, start, end, page, size)
                )
        );
    }

    private <E extends Enum<E>> E parseEnum(String value, Class<E> enumClass) {

        if (value == null || value.isBlank() || "ALL".equalsIgnoreCase(value)) {
            return null;
        }

        try {
            return Enum.valueOf(enumClass, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid " + enumClass.getSimpleName() + ": " + value
            );
        }
    }

    @GetMapping("/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> create(
            @Valid @RequestBody SaleDtos.CreateSaleRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(saleService.create(request, actor)));
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<SaleDtos.PosCheckoutResponse>> checkout(
            @Valid @RequestBody SaleDtos.PosCheckoutRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(saleService.checkout(request, actor)));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> addItem(
            @PathVariable UUID id,
            @Valid @RequestBody SaleDtos.AddSaleItemRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.addItem(id, request, actor)));
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> removeItem(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.removeItem(id, itemId, actor)));
    }

    @PostMapping("/{id}/finalize")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> finalize(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.finalize(id, actor)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody SaleDtos.ChangeSaleStatusRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.changeStatus(id, request, actor)));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> refund(
            @PathVariable UUID id,
            @Valid @RequestBody SaleDtos.RefundRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.refund(id, request, actor)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<SaleDtos.SaleResponse>> cancel(
            @PathVariable UUID id,
            @RequestParam String reason,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(saleService.cancel(id, reason, actor)));
    }
}
