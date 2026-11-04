package com.HimalayanAuto.CFMoto.repository.service;

import com.HimalayanAuto.CFMoto.model.service.TestRide;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TestRideRepository extends JpaRepository<TestRide, UUID> {

    @Query("SELECT t FROM TestRide t WHERE t.deletedAt IS NULL " +
           "AND (:salespersonId IS NULL OR t.salespersonId = :salespersonId) " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND t.scheduledAt >= :start AND t.scheduledAt < :end " +
           "ORDER BY t.scheduledAt ASC")
    List<TestRide> findByDateRange(@Param("salespersonId") UUID salespersonId,
                                   @Param("status") String status,
                                   @Param("start") Instant start,
                                   @Param("end") Instant end);
}
