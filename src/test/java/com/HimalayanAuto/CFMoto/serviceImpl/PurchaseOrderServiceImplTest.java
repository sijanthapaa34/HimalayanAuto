package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.dto.motorcycle.MotorcycleDtos;
import com.HimalayanAuto.CFMoto.dto.purchasing.PurchasingDtos;
import com.HimalayanAuto.CFMoto.mapper.PurchasingMapper;
import com.HimalayanAuto.CFMoto.model.common.enums.MotorcycleStatus;
import com.HimalayanAuto.CFMoto.model.identity.UserPrincipal;
import com.HimalayanAuto.CFMoto.model.inventory.Motorcycle;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderItemRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.PurchaseOrderRepository;
import com.HimalayanAuto.CFMoto.repository.purchasing.SupplierRepository;
import com.HimalayanAuto.CFMoto.service.InventoryService;
import com.HimalayanAuto.CFMoto.service.MotorcycleService;
import com.HimalayanAuto.CFMoto.service.UserManagementService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PurchaseOrderServiceImplTest {

    @Test
    void receivingOrderedMotorcycleRecordsTransitBeforeReceipt() {
        PurchaseOrderRepository purchaseOrders = mock(PurchaseOrderRepository.class);
        PurchaseOrderItemRepository items = mock(PurchaseOrderItemRepository.class);
        InventoryService inventoryService = mock(InventoryService.class);
        MotorcycleService motorcycleService = mock(MotorcycleService.class);
        SupplierRepository suppliers = mock(SupplierRepository.class);
        PurchasingMapper mapper = mock(PurchasingMapper.class);
        UserManagementService users = mock(UserManagementService.class);
        UserPrincipal actor = mock(UserPrincipal.class);

        UUID purchaseOrderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID motorcycleId = UUID.randomUUID();

        PurchaseOrder purchaseOrder = new PurchaseOrder();
        purchaseOrder.setId(purchaseOrderId);
        purchaseOrder.setPoNo("PO-2026-001");
        purchaseOrder.setStatus("ORDERED");

        Motorcycle motorcycle = new Motorcycle();
        motorcycle.setId(motorcycleId);
        motorcycle.setStatus(MotorcycleStatus.ORDERED);

        PurchaseOrderItem item = new PurchaseOrderItem();
        item.setId(itemId);
        item.setPurchaseOrder(purchaseOrder);
        item.setMotorcycle(motorcycle);
        item.setIsMotorcycle(true);
        item.setDescription("CFMoto unit");
        item.setQty(1);
        item.setQtyReceived(0);
        item.setUnitCost(BigDecimal.ONE);
        item.setLineTotal(BigDecimal.ONE);

        when(purchaseOrders.findById(purchaseOrderId)).thenReturn(Optional.of(purchaseOrder));
        when(purchaseOrders.save(any(PurchaseOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(items.findById(itemId)).thenReturn(Optional.of(item));
        when(items.findByPurchaseOrderId(purchaseOrderId)).thenReturn(List.of(item));
        when(motorcycleService.findById(motorcycleId)).thenReturn(motorcycle);
        when(mapper.toPoResponse(purchaseOrder)).thenReturn(new PurchasingDtos.PurchaseOrderResponse(
                purchaseOrderId, purchaseOrder.getPoNo(), null, null, null, null, null,
                Instant.now(), null, "ORDERED", "UNPAID", BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null, null, null, null,
                List.of(), Instant.now()));
        when(mapper.toPoItemResponse(item)).thenReturn(new PurchasingDtos.PurchaseOrderItemResponse(
                itemId, null, null, null, true, null, item.getDescription(), 1, 0,
                BigDecimal.ONE, BigDecimal.ONE, null));

        PurchaseOrderServiceImpl service = new PurchaseOrderServiceImpl(
                purchaseOrders, items, inventoryService, motorcycleService, suppliers, mapper, users);
        service.receiveGoods(
                purchaseOrderId,
                new PurchasingDtos.ReceiveGoodsRequest(itemId, 1),
                actor);

        var statusRequests = org.mockito.ArgumentCaptor.forClass(
                MotorcycleDtos.MotorcycleStatusUpdateRequest.class);
        verify(motorcycleService, org.mockito.Mockito.times(2))
                .updateStatus(eq(motorcycleId), statusRequests.capture(), eq(actor));
        assertEquals(MotorcycleStatus.IN_TRANSIT, statusRequests.getAllValues().get(0).newStatus());
        assertEquals(MotorcycleStatus.RECEIVED, statusRequests.getAllValues().get(1).newStatus());
        assertEquals("RECEIVED", purchaseOrder.getStatus());
        assertEquals(1, item.getQtyReceived());
    }
}
