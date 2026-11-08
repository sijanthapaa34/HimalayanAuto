package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.model.identity.AuditLog;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Writes authentication/admin events to the EXISTING audit_logs table
 * (AuditLog entity — no new tables, no new repository).
 *
 * REQUIRES_NEW: an audit row must survive even if the surrounding business
 * transaction rolls back (a failed login attempt IS the event; it must be
 * recorded regardless). Isolation also guarantees that an audit failure can
 * never break login/logout/user management — errors are swallowed and logged.
 *
 * Action naming follows the AuditLog convention ('motorcycle.update', …):
 *   auth.login, auth.login_failed, auth.login_locked, auth.account_disabled,
 *   auth.rate_limited, auth.token_refreshed, auth.refresh_reuse,
 *   auth.logout, auth.password_changed,
 *   user.create, user.update, user.deactivate
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthAuditLogger {

    private static final String ENTITY_AUTH = "Auth";
    private static final String ENTITY_USER = "User";

    private final EntityManager em;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void authEvent(UUID userId, String action, String reason, String ip, String userAgent) {
        persistSafely(userId, action, ENTITY_AUTH, userId, reason, ip, userAgent);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void userEvent(UUID actorId, String action, UUID targetUserId, String reason, String ip, String userAgent) {
        persistSafely(actorId, action, ENTITY_USER, targetUserId, reason, ip, userAgent);
    }

    private void persistSafely(UUID userId, String action, String entityType, UUID entityId,
                               String reason, String ip, String userAgent) {
        try {
            AuditLog row = new AuditLog();
            row.setUserId(userId);
            row.setAction(action);
            row.setEntityType(entityType);
            row.setEntityId(entityId);
            row.setIp(truncate(ip, 45));
            row.setUserAgent(truncate(userAgent, 255));
            row.setReason(truncate(reason, 500));
            em.persist(row);
            em.flush();
        } catch (Exception e) {
            // Audit must never break the main flow — but it must be visible in logs.
            log.error("Failed to write audit log for action {}: {}", action, e.getMessage());
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
