package com.HimalayanAuto.CFMoto.repository.sales;

import com.HimalayanAuto.CFMoto.model.common.enums.PaymentMethod;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.sales.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.deletedAt IS NULL " +
           "AND p.status = 'CLEARED' AND p.clearedAt >= :start AND p.clearedAt < :end")
    BigDecimal totalCleared(Instant start, Instant end);

    @Query("SELECT p FROM Payment p WHERE p.deletedAt IS NULL AND p.status = 'PENDING' " +
           "ORDER BY p.createdAt ASC")
    List<Payment> findPendingCheques();

    long countByStatus(PaymentStatus status);

    long countByMethodAndStatus(PaymentMethod method, PaymentStatus status);
}
