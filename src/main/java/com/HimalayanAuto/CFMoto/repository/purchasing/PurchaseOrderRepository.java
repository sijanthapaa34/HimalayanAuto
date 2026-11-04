package com.HimalayanAuto.CFMoto.repository.purchasing;

import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    @Query("SELECT p FROM PurchaseOrder p WHERE p.deletedAt IS NULL " +
           "AND (:supplierId IS NULL OR p.supplier.id = :supplierId) " +
           "AND (:status IS NULL OR p.status = :status) " +
           "ORDER BY p.poDate DESC")
    Page<PurchaseOrder> findByFilters(@Param("supplierId") UUID supplierId,
                                      @Param("status") String status,
                                      Pageable pageable);
}
