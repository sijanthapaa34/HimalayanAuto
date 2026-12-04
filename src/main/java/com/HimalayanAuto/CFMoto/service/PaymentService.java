package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.payment.PaymentDtos;
import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.time.Instant;
import java.util.UUID;

public interface PaymentService {
    SaleDtos.PaymentResponse record(UUID saleId, SaleDtos.RecordPaymentRequest req, UserPrincipal actor);
    SaleDtos.PaymentResponse clearCheque(UUID paymentId, UserPrincipal actor);
    SaleDtos.PaymentResponse bounceCheque(UUID paymentId, String reason, UserPrincipal actor);
    SaleDtos.PaymentResponse changeStatus(
            UUID paymentId,
            SaleDtos.ChangePaymentStatusRequest req,
            UserPrincipal actor
    );
    PagedResponse<SaleDtos.PaymentListItem> list(
            PaymentMethod method,
            Instant start,
            Instant end,
            int page,
            int size
    );
    
    // Statistics
    PaymentDtos.StatisticsResponse getStatistics();
}
