
package com.HimalayanAuto.CFMoto.repository.service;

import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface JobCardRepository extends JpaRepository<JobCard, UUID> {

    @Query("""
        SELECT j FROM JobCard j
        WHERE j.deletedAt IS NULL
        AND (:technicianId IS NULL OR j.technicianId = :technicianId)
        AND (:advisorId IS NULL OR j.serviceAdvisorId = :advisorId)
        AND (:status IS NULL OR j.status = :status)
        ORDER BY j.createdAt DESC
        """)
    Page<JobCard> findByFilters(
            @Param("technicianId") UUID technicianId,
            @Param("advisorId") UUID advisorId,
            @Param("status") JobCardStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT j FROM JobCard j
        WHERE j.deletedAt IS NULL
        AND j.status IN (
            'CREATED',
            'DIAGNOSING',
            'AWAITING_APPROVAL',
            'APPROVED',
            'IN_PROGRESS',
            'QUALITY_CHECK'
        )
        ORDER BY j.createdAt DESC
        """)
    List<JobCard> findActive();
}
