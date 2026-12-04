package com.HimalayanAuto.CFMoto.repository.purchasing;

import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {
    @Query("""
        SELECT s
        FROM Supplier s
        WHERE s.isActive = true
          AND s.deletedAt IS NULL
          AND (
              :search IS NULL
              OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(s.pan) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(s.phone) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%'))
              OR LOWER(s.contactPerson) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        """)
    Page<Supplier> searchActiveSuppliers(
            @Param("search") String search,
            Pageable pageable
    );
}
