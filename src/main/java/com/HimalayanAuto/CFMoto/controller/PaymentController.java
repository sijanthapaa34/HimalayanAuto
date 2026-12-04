package com.HimalayanAuto.CFMoto.controller;


import com.HimalayanAuto.CFMoto.dto.api.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;

/**
 * Payment controller — record + clear + bounce payments.
 *
 * Payment methods: CASH, BANK_TRANSFER, CHEQUE, ESEWA, KHALTI, FONEPAY, FINANCE.
 * Cheques start PENDING → CLEARED or BOUNCED.
 * Digital wallets + cash clear immediately.
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('payments.record')")
public class PaymentController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kathmandu");

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<SaleDtos.PaymentListItem>>> list(
            @RequestParam(required = false) String method,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PaymentMethod parsedMethod = parseMethod(method);
        return ResponseEntity.ok(ApiResponse.ok(paymentService.list(
                parsedMethod,
                from == null ? null : from.atStartOfDay(BUSINESS_ZONE).toInstant(),
                to == null ? null : to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant(),
                page,
                size
        )));
    }

    @PostMapping("/sale/{saleId}")
    public ResponseEntity<ApiResponse<SaleDtos.PaymentResponse>> record(
            @PathVariable UUID saleId,
            @Valid @RequestBody SaleDtos.RecordPaymentRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.created(paymentService.record(saleId, request, actor)));
    }

    @PatchMapping("/{id}/clear")
    @PreAuthorize("hasAuthority('payments.clear')")
    public ResponseEntity<ApiResponse<SaleDtos.PaymentResponse>> clearCheque(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.clearCheque(id, actor)));
    }

    @PatchMapping("/{id}/bounce")
    @PreAuthorize("hasAuthority('payments.clear')")
    public ResponseEntity<ApiResponse<SaleDtos.PaymentResponse>> bounceCheque(
            @PathVariable UUID id,
            @RequestParam String reason,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.bounceCheque(id, reason, actor)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<SaleDtos.PaymentResponse>> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody SaleDtos.ChangePaymentStatusRequest request,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.changeStatus(id, request, actor)));
    }

    private PaymentMethod parseMethod(String value) {
        if (value == null || value.isBlank() || "ALL".equalsIgnoreCase(value)) {
            return null;
        }
        try {
            return PaymentMethod.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid PaymentMethod: " + value);
        }
    }
}
