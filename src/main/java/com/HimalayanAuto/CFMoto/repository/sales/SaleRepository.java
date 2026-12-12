package com.HimalayanAuto.CFMoto.repository.sales;

import com.HimalayanAuto.CFMoto.model.common.enums.InventoryItemType;
import com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus;
import com.HimalayanAuto.CFMoto.model.common.enums.SaleStatus;
import com.HimalayanAuto.CFMoto.model.sales.Sale;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaleRepository extends JpaRepository<Sale, UUID> {
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT s FROM Sale s WHERE s.id = :id AND s.deletedAt IS NULL")
        Optional<Sale> findByIdForUpdate(@Param("id") UUID id);

        Optional<Sale> findByIdAndDeletedAtIsNull(UUID id);

        @Query("""
        SELECT s FROM Sale s
        WHERE s.deletedAt IS NULL
          AND s.invoicedAt >= :start
          AND s.invoicedAt < :end
        ORDER BY s.invoicedAt DESC
        """)
        List<Sale> findByInvoicedAtRange(
                @Param("start") Instant start,
                @Param("end") Instant end
        );

        @Query("""
        SELECT COUNT(s) FROM Sale s
        WHERE s.deletedAt IS NULL
          AND s.status IN ('INVOICED', 'PAID')
          AND s.invoicedAt >= :start
        """)
        long countSince(@Param("start") Instant start);

        @Query("""
        SELECT COALESCE(SUM(s.grandTotal), 0)
        FROM Sale s
        WHERE s.deletedAt IS NULL
          AND s.status IN ('INVOICED', 'PAID')
          AND s.invoicedAt >= :start
          AND s.invoicedAt < :end
        """)
        java.math.BigDecimal totalRevenue(
                @Param("start") Instant start,
                @Param("end") Instant end
        );

        long countByStatus(SaleStatus status);

        @Query(
                value = """
            SELECT s FROM Sale s
            WHERE s.deletedAt IS NULL

              AND (:status IS NULL OR s.status = :status)

              AND (
                  :paymentStatus IS NULL
                  OR (:paymentStatus = com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus.UNPAID
                      AND NOT EXISTS (
                          SELECT p.id FROM Payment p WHERE p.sale = s AND p.deletedAt IS NULL
                      ))
                  OR EXISTS (
                      SELECT p.id
                      FROM Payment p
                      WHERE p.sale = s
                        AND p.deletedAt IS NULL
                        AND p.status = :paymentStatus
                  )
              )

              AND (
                  :type IS NULL
                  OR EXISTS (
                      SELECT si.id
                      FROM SaleItem si
                      JOIN si.inventoryItem ii
                      WHERE si.sale = s
                        AND ii.itemType = :type
                  )
              )

              AND (
                  :search IS NULL
                  OR LOWER(s.invoiceNo) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(s.customerName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR EXISTS (
                      SELECT c.id
                      FROM Customer c
                      WHERE c.id = s.customerId
                        AND LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
                  OR EXISTS (
                      SELECT si.id
                      FROM SaleItem si
                      WHERE si.sale = s
                        AND (
                            LOWER(si.description) LIKE LOWER(CONCAT('%', :search, '%'))
                            OR LOWER(si.itemSku) LIKE LOWER(CONCAT('%', :search, '%'))
                        )
                  )
              )

              AND (:start IS NULL OR s.invoicedAt >= :start)
              AND (:end IS NULL OR s.invoicedAt < :end)

            ORDER BY s.invoicedAt DESC
            """,

                countQuery = """
            SELECT COUNT(s) FROM Sale s
            WHERE s.deletedAt IS NULL

              AND (:status IS NULL OR s.status = :status)

              AND (
                  :paymentStatus IS NULL
                  OR (:paymentStatus = com.HimalayanAuto.CFMoto.model.common.enums.PaymentStatus.UNPAID
                      AND NOT EXISTS (
                          SELECT p.id FROM Payment p WHERE p.sale = s AND p.deletedAt IS NULL
                      ))
                  OR EXISTS (
                      SELECT p.id
                      FROM Payment p
                      WHERE p.sale = s
                        AND p.deletedAt IS NULL
                        AND p.status = :paymentStatus
                  )
              )

              AND (
                  :type IS NULL
                  OR EXISTS (
                      SELECT si.id
                      FROM SaleItem si
                      JOIN si.inventoryItem ii
                      WHERE si.sale = s
                        AND ii.itemType = :type
                  )
              )

              AND (
                  :search IS NULL
                  OR LOWER(s.invoiceNo) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(s.customerName) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR EXISTS (
                      SELECT c.id
                      FROM Customer c
                      WHERE c.id = s.customerId
                        AND LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
                  OR EXISTS (
                      SELECT si.id
                      FROM SaleItem si
                      WHERE si.sale = s
                        AND (
                            LOWER(si.description) LIKE LOWER(CONCAT('%', :search, '%'))
                            OR LOWER(si.itemSku) LIKE LOWER(CONCAT('%', :search, '%'))
                        )
                  )
              )

              AND (:start IS NULL OR s.invoicedAt >= :start)
              AND (:end IS NULL OR s.invoicedAt < :end)
            """
        )
        Page<Sale> findByFilters(
                @Param("status") SaleStatus status,
                @Param("paymentStatus") PaymentStatus paymentStatus,
                @Param("type") InventoryItemType type,
                @Param("search") String search,
                @Param("start") Instant start,
                @Param("end") Instant end,
                Pageable pageable
        );

        List<Sale> findAllByDeletedAtIsNull();
    }
