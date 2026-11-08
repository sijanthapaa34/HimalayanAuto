package com.HimalayanAuto.CFMoto.model.operations;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import com.HimalayanAuto.CFMoto.model.common.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * In-app notification driving the admin bell icon.
 *
 * One row = one notification for one routing target. Polling endpoint
 * GET /api/notifications?unread=true returns the bell badge count and list;
 * rows are never deleted, only marked read (readAt + isRead).
 *
 * ROUTING (role-based, evaluated server-side):
 *   - userId set                    → bell of that user only
 *   - userId NULL + targetRoleSlug  → every ACTIVE user holding that role
 *     ('OWNER', 'MANAGER', 'SALESPERSON', 'SERVICEPERSON')
 *   - userId NULL + targetRoleSlug='ALL' → every active staff user
 *
 * De-duplication is the emitter's duty: LOW_STOCK re-arms only after the
 * item goes back above minStock; FOLLOWUP_DUE fires once per inquiry per
 * day. The DB does not enforce this.
 *
 * Click-through: entityType/entityId point at the screen to open
 * ('JobCard', 'Inquiry', 'InventoryItem', ...), matching AuditLog.entityType.
 */
@Entity
@Table(name = "notifications", indexes = {
    @Index(name = "idx_notifications_user_unread", columnList = "user_id, is_read"),
    @Index(name = "idx_notifications_role_unread", columnList = "target_role_slug, is_read"),
    @Index(name = "idx_notifications_created_at", columnList = "created_at")
})
@Getter
@Setter
public class Notification extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    /** Short headline shown in the bell dropdown: 'Low stock: Brake Pad Front'. */
    @Column(nullable = false, length = 120)
    private String title;

    /** Optional longer body: 'Qty 2 left, min stock 5 (SKU BRKP-FF800)'. */
    @Column(length = 500)
    private String message;

    /**
     * Role this notification routes to: 'OWNER', 'MANAGER', 'SALESPERSON',
     * 'SERVICEPERSON' or 'ALL'. Used only when userId is NULL.
     */
    @Column(name = "target_role_slug", nullable = false, length = 20)
    private String targetRoleSlug = "ALL";

    /** Specific recipient (overrides role routing when set). */
    @Column(name = "user_id", columnDefinition = "UUID")
    private UUID userId;

    /** Screen to open on click: 'JobCard', 'Inquiry', 'InventoryItem', ... */
    @Column(name = "entity_type", length = 40)
    private String entityType;

    /** ID of the entity behind the notification (click-through target). */
    @Column(name = "entity_id", columnDefinition = "UUID")
    private UUID entityId;

    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    /** Set when any recipient with this routing target marks it read (shared state per row). */
    @Column(name = "read_at", columnDefinition = "TIMESTAMPTZ")
    private Instant readAt;
}
