package com.HimalayanAuto.CFMoto.repository.sales;

import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.sales.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :id AND p.deletedAt IS NULL")
    Optional<Payment> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.sale.id = :saleId
              AND p.deletedAt IS NULL
              AND p.status = com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus.CLEARED
            """)
    BigDecimal sumClearedBySaleId(@Param("saleId") UUID saleId);

    @Query("""
            SELECT p FROM Payment p
            WHERE p.deletedAt IS NULL
              AND (:method IS NULL OR p.method = :method)
              AND (:start IS NULL OR COALESCE(p.clearedAt, p.createdAt) >= :start)
              AND (:end IS NULL OR COALESCE(p.clearedAt, p.createdAt) < :end)
            ORDER BY p.createdAt DESC
            """)
    Page<Payment> findByFilters(
            @Param("method") PaymentMethod method,
            @Param("start") Instant start,
            @Param("end") Instant end,
            Pageable pageable
    );

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.deletedAt IS NULL " +
           "AND p.status = 'CLEARED' AND p.clearedAt >= :start AND p.clearedAt < :end")
    BigDecimal totalCleared(Instant start, Instant end);

    @Query("SELECT p FROM Payment p WHERE p.deletedAt IS NULL AND p.status = 'PENDING' " +
           "ORDER BY p.createdAt ASC")
    List<Payment> findPendingCheques();

    long countByStatus(PaymentStatus status);

    long countByMethodAndStatus(PaymentMethod method, PaymentStatus status);

    @Query("SELECT p FROM Payment p WHERE p.sale.id = :saleId AND p.deletedAt IS NULL ORDER BY p.createdAt ASC")
    List<Payment> findBySaleId(@Param("saleId") UUID saleId);
}
