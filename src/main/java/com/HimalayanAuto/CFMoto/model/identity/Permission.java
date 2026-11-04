package com.HimalayanAuto.CFMoto.model.identity;

import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * Atomic permission. Stored as a hierarchical code: "<domain>.<action>[.<target>]".
 *
 * Examples:
 *   motorcycles.read           — view any motorcycle (including cost)
 *   motorcycles.read_public    — view public fields only (no cost)
 *   motorcycles.create
 *   motorcycles.update
 *   motorcycles.delete         — soft-delete only; never hard
 *   sales.create
 *   sales.refund               — issue credit note
 *   customers.export           — bulk export (audit-logged)
 *   reports.view_financial     — see revenue/profit reports
 *
 * The full permission catalog is seeded via Flyway migration.
 * New permissions can only be added by a code release, never via UI.
 */
@Entity
@Table(name = "permissions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_permissions_code", columnNames = "code")
})
@Getter
@Setter
public class Permission extends BaseEntity {

    @Column(nullable = false, unique = true, length = 80)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 255)
    private String description;

    /** Grouping for admin UI: 'inventory', 'sales', 'crm', 'reports', 'admin'. */
    @Column(nullable = false, length = 30)
    private String domain;
}
