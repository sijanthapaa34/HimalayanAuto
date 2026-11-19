package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.payment.PaymentDtos;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.util.UUID;

public interface PaymentService {
    SaleDtos.PaymentResponse record(UUID saleId, SaleDtos.RecordPaymentRequest req, UserPrincipal actor);
    SaleDtos.PaymentResponse clearCheque(UUID paymentId, UserPrincipal actor);
    SaleDtos.PaymentResponse bounceCheque(UUID paymentId, String reason, UserPrincipal actor);
    
    // Statistics
    PaymentDtos.StatisticsResponse getStatistics();
}
