package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.sale.SaleDtos;
import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;

import java.time.Instant;
import java.util.UUID;

public interface SaleService {
    SaleDtos.SaleResponse create(SaleDtos.CreateSaleRequest req, UserPrincipal actor);
    SaleDtos.PosCheckoutResponse checkout(SaleDtos.PosCheckoutRequest req, UserPrincipal actor);
    SaleDtos.SaleResponse getById(UUID id);
    SaleDtos.SaleResponse addItem(UUID saleId, SaleDtos.AddSaleItemRequest req, UserPrincipal actor);
    SaleDtos.SaleResponse removeItem(UUID saleId, UUID itemId, UserPrincipal actor);
    SaleDtos.SaleResponse finalize(UUID saleId, UserPrincipal actor);
    SaleDtos.SaleResponse changeStatus(UUID saleId, SaleDtos.ChangeSaleStatusRequest req, UserPrincipal actor);
    SaleDtos.SaleResponse refund(UUID saleId, SaleDtos.RefundRequest req, UserPrincipal actor);
    SaleDtos.SaleResponse cancel(UUID saleId, String reason, UserPrincipal actor);
    PagedResponse<SaleDtos.SaleSummary> list(
            SaleStatus status,
            PaymentStatus paymentStatus,
            InventoryItemType type,
            String search,
            Instant start,
            Instant end,
            int page,
            int size
    );

    // Statistics
    SaleDtos.StatisticsResponse getStatistics();
}
