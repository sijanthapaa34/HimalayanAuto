package com.HimalayanAuto.CFMoto.repository.service;

import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

/**
 * Job card queries.
 *
 * The old findByFilters @Query used the "(:x IS NULL OR j.x = :x)" pattern
 * for three optional filters — Hibernate 7 fails BOOT on that (parameter
 * nullability can't be determined during query validation), so filtering now
 * goes through JpaSpecificationExecutor: the service composes predicates
 * with plain null checks, which boots fine and pages for free.
 */
public interface JobCardRepository extends JpaRepository<JobCard, UUID>, JpaSpecificationExecutor<JobCard> {

    /** Workshop view: every card not yet in a terminal state. */
    List<JobCard> findByStatusInAndDeletedAtIsNullOrderByCreatedAtDesc(List<JobCardStatus> statuses);

    /** Sequence base for 'JC-<year>-####' numbering (the unique constraint on job_card_no is the hard safety net). */
    long countByJobCardNoStartingWith(String prefix);
}
