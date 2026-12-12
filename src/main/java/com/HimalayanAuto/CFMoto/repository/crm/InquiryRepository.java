package com.HimalayanAuto.CFMoto.repository.crm;

import com.HimalayanAuto.CFMoto.model.crm.Inquiry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface InquiryRepository extends JpaRepository<Inquiry, UUID> {

    @Query("SELECT i FROM Inquiry i WHERE i.deletedAt IS NULL " +
           "AND (:assignedTo IS NULL OR i.assignedTo = :assignedTo) " +
           "AND (:status IS NULL OR i.status = :status) " +
           "ORDER BY CASE WHEN i.status = 'NEW' THEN 0 ELSE 1 END, i.createdAt DESC")
    Page<Inquiry> findByFilters(@Param("assignedTo") UUID assignedTo,
                                @Param("status") String status,
                                Pageable pageable);

    @Query("SELECT i FROM Inquiry i WHERE i.deletedAt IS NULL " +
           "AND i.followUpAt IS NOT NULL AND i.followUpAt <= CURRENT_TIMESTAMP " +
           "AND i.status NOT IN ('CONVERTED','LOST','LOST_TO_COMPETITOR','INVALID','DUPLICATE') " +
           "ORDER BY i.followUpAt ASC")
    List<Inquiry> findPendingFollowUps();

    @Query("SELECT i FROM Inquiry i WHERE i.deletedAt IS NULL ORDER BY i.createdAt DESC")
    List<Inquiry> findAllByDeletedAtIsNull();
}
