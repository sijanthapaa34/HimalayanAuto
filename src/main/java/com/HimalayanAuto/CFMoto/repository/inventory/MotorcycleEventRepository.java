package com.HimalayanAuto.CFMoto.repository.inventory;

import com.HimalayanAuto.CFMoto.model.inventory.MotorcycleEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MotorcycleEventRepository extends JpaRepository<MotorcycleEvent, UUID> {
}
