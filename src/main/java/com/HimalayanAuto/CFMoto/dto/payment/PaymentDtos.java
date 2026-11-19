package com.HimalayanAuto.CFMoto.dto.payment;

import java.math.BigDecimal;

public record PaymentDtos() {

    // Statistics response
    public record StatisticsResponse(
            long totalPayments,
            BigDecimal totalAmount,
            long pendingCheques,
            long clearedPayments,
            long bouncedCheques
    ) {}
}
