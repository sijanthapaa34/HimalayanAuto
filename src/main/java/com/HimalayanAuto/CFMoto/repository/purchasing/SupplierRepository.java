package com.HimalayanAuto.CFMoto.repository.purchasing;

import com.HimalayanAuto.CFMoto.model.purchasing.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {
    List<Supplier> findByIsActiveTrueAndDeletedAtIsNull();
}
