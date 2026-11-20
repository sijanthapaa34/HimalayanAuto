package com.HimalayanAuto.CFMoto.repository.sales;

import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SaleRepository extends JpaRepository<Sale, UUID> {

    @Query("SELECT s FROM Sale s WHERE s.deletedAt IS NULL " +
           "AND s.invoicedAt >= :start AND s.invoicedAt < :end " +
           "ORDER BY s.invoicedAt DESC")
    List<Sale> findByInvoicedAtRange(Instant start, Instant end);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.deletedAt IS NULL " +
           "AND s.status IN ('INVOICED','PAID') AND s.invoicedAt >= :start")
    long countSince(Instant start);

    @Query("SELECT COALESCE(SUM(s.grandTotal), 0) FROM Sale s WHERE s.deletedAt IS NULL " +
           "AND s.status IN ('INVOICED','PAID') AND s.invoicedAt >= :start AND s.invoicedAt < :end")
    java.math.BigDecimal totalRevenue(Instant start, Instant end);

    long countByStatus(SaleStatus status);
}
