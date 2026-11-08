package com.HimalayanAuto.CFMoto.controller;

import com.HimalayanAuto.CFMoto.common.dto.ApiResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

    private final PaymentService paymentService;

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
}
