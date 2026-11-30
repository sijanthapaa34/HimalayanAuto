package com.HimalayanAuto.CFMoto.repository.service;

import com.HimalayanAuto.CFMoto.model.service.Technician;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface TechnicianRepository extends JpaRepository<Technician, UUID> {
    @Query("""
        select t from Technician t
        where t.deletedAt is null
          and (lower(t.fullName) like lower(concat('%', :q, '%'))
               or t.phone like concat('%', :q, '%'))
        """)
    Page<Technician> search(@Param("q") String q, Pageable pageable);

    Optional<Technician> findByIdAndDeletedAtIsNull(UUID id);
}
