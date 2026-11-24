package com.HimalayanAuto.CFMoto.repository.service;

import com.HimalayanAuto.CFMoto.model.common.enums.JobCardStatus;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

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

    List<JobCard> findByStatusInAndDeletedAtIsNullOrderByCreatedAtDesc(List<JobCardStatus> statuses);

    @Override
    @EntityGraph(attributePaths = {"customer", "technician"})
    Page<JobCard> findAll(Specification<JobCard> spec, Pageable pageable);

    @Query("""
    select j from JobCard j
    join fetch j.customer
    left join fetch j.technician
    where j.deletedAt is null
    order by j.createdAt desc, j.id
    limit 10
""")
    List<JobCard> findRecent();

    long countByJobCardNoStartingWith(String prefix);

    long countByStatus(JobCardStatus status);

    boolean existsByJobCardNo(String jobCardNo);
}
