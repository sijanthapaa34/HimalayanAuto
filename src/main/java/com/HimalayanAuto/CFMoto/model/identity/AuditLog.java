package com.HimalayanAuto.CFMoto.model.identity;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Append-only audit log. Records every sensitive action.
 *
 * Rules:
 *  - No UPDATE or DELETE permission granted to any role.
 *  - Retained for minimum 7 years (Nepal tax record retention).
 *  - Exported monthly to cold storage.
 *
 * The `diff` column captures before/after state as JSONB.
 * Example: {"before": {"sell_price": 1200000}, "after": {"sell_price": 1150000}}
 */

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
public class AuditLog extends BaseEntity {

    @Column(name = "user_id")
    private UUID userId;

    /**
     * e.g. 'motorcycle.update', 'sale.refund', 'customer.export'.
     */
    @Column(nullable = false, length = 80)
    private String action;

    /**
     * e.g. 'Motorcycle', 'Sale', 'Customer'.
     */
    @Column(name = "entity_type", nullable = false, length = 40)
    private String entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    /**
     * JSON containing before/after state.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "diff")
    private String diff;

    @Column(length = 45)
    private String ip;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    /**
     * Optional free-text reason.
     */
    @Column(length = 500)
    private String reason;
}
