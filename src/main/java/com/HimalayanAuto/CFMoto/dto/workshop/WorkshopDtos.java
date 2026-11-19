package com.HimalayanAuto.CFMoto.dto.workshop;

import java.math.BigDecimal;

public record WorkshopDtos() {

    // Statistics response
    public record StatisticsResponse(
            long totalJobCards,
            long inProgress,
            long completed,
            long pending,
            BigDecimal totalRevenue
    ) {}
}
