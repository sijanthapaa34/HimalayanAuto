package com.HimalayanAuto.CFMoto.repository.purchasing;

import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, UUID> {
    List<PurchaseOrderItem> findByPurchaseOrderId(UUID poId);

    long countByPurchaseOrder_Id(UUID purchaseOrderId);
}
