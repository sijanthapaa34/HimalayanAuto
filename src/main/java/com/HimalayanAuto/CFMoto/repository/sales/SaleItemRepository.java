package com.HimalayanAuto.CFMoto.repository.sales;

import com.HimalayanAuto.CFMoto.model.sales.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SaleItemRepository extends JpaRepository<SaleItem, UUID> {
    List<SaleItem> findBySaleId(UUID saleId);
}
