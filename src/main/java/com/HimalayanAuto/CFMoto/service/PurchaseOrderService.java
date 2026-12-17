package com.HimalayanAuto.CFMoto.service;

import com.HimalayanAuto.CFMoto.dto.api.PagedResponse;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public interface PurchaseOrderService {
    PurchasingDtos.PurchaseOrderResponse create(PurchasingDtos.CreatePurchaseOrderRequest req, UserPrincipal actor);
    PurchasingDtos.PurchaseOrderResponse getById(UUID id);
    PurchasingDtos.PurchaseOrderResponse approve(UUID id, PurchasingDtos.ApprovePurchaseOrderRequest req, UserPrincipal actor);
    PurchasingDtos.PurchaseOrderResponse order(UUID id, UserPrincipal actor);
    PurchasingDtos.PurchaseOrderResponse receiveGoods(UUID id, PurchasingDtos.ReceiveGoodsRequest req, UserPrincipal actor);

    @Transactional
    PurchasingDtos.PurchaseOrderResponse registerBike(UUID poId, UUID poItemId,
                                                      PurchasingDtos.RegisterBikeRequest req, UserPrincipal actor);

    PurchasingDtos.PurchaseOrderResponse close(UUID id, UserPrincipal actor);
    PurchasingDtos.StatisticsResponse getStatistics();
    PagedResponse<PurchasingDtos.PurchaseOrderListResponse> list(
            UUID supplierId, String status, String search, int page, int size);

    PurchasingDtos.PurchaseOrderResponse updatePaymentStatus(UUID id, PurchasingDtos.@Valid UpdatePaymentStatusRequest request, UserPrincipal actor);
}
