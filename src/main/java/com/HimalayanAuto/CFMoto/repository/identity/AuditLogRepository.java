package com.HimalayanAuto.CFMoto.repository.identity;

import com.HimalayanAuto.CFMoto.model.identity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
}
