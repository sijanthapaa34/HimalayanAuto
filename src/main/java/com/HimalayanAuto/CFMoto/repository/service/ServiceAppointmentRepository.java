
package com.HimalayanAuto.CFMoto.repository.service;

import com.HimalayanAuto.CFMoto.model.common.enums.ServiceAppointmentStatus;
import com.HimalayanAuto.CFMoto.model.service.ServiceAppointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ServiceAppointmentRepository
        extends JpaRepository<ServiceAppointment, UUID> {

    @Query("""
        SELECT s FROM ServiceAppointment s
        WHERE s.deletedAt IS NULL
        AND (:advisorId IS NULL OR s.serviceAdvisorId = :advisorId)
        AND (:status IS NULL OR s.status = :status)
        AND s.scheduledAt >= :start
        AND s.scheduledAt < :end
        ORDER BY s.scheduledAt ASC
        """)
    List<ServiceAppointment> findByDateRange(
            @Param("advisorId") UUID advisorId,
            @Param("status") ServiceAppointmentStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    long countByStatus(ServiceAppointmentStatus status);
}
