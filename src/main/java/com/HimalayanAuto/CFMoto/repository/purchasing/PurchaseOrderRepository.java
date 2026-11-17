package com.HimalayanAuto.CFMoto.repository.purchasing;

import com.HimalayanAuto.CFMoto.model.purchasing.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    @Query("SELECT COUNT(p) FROM PurchaseOrder p WHERE p.deletedAt IS NULL")
    long countActivePurchaseOrders();

    @Query("SELECT COUNT(p) FROM PurchaseOrder p WHERE p.deletedAt IS NULL " +
           "AND p.status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'ORDERED', 'PARTIAL_RECEIVED')")
    long countPendingPurchaseOrders();

    @Query("SELECT COUNT(p) FROM PurchaseOrder p WHERE p.deletedAt IS NULL AND p.status = 'RECEIVED'")
    long countReceivedPurchaseOrders();

    @Query("SELECT COUNT(p) FROM PurchaseOrder p WHERE p.deletedAt IS NULL AND p.paidAmount < p.grandTotal")
    long countUnpaidPurchaseOrders();

    @Query("SELECT p FROM PurchaseOrder p WHERE p.deletedAt IS NULL " +
           "AND (:supplierId IS NULL OR p.supplier.id = :supplierId) " +
           "AND (:status IS NULL OR p.status = :status) " +
           "AND (:search IS NULL OR :search = '' OR " +
           "LOWER(p.poNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(p.supplier.name) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY p.poDate DESC")
    Page<PurchaseOrder> findByFilters(@Param("supplierId") UUID supplierId,
                                      @Param("status") String status,
                                      @Param("search") String search,
                                      Pageable pageable);
}
