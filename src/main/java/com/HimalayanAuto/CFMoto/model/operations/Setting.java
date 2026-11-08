package com.HimalayanAuto.CFMoto.model.operations;


import com.HimalayanAuto.CFMoto.model.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Admin/store setting as a key/value pair.
 *
 * Covers operational configuration that does not belong to a domain entity:
 *  - invoice defaults      : 'invoice.default_vat_rate' = '0.13',
 *                            'invoice.footer_note' = 'Thank you ...'
 *  - service rules         : 'service.slot_capacity' = '3',
 *                            'service.labour_rate_per_hour' = '1200'
 *  - inventory rules       : 'inventory.low_stock_alert' = 'true'
 *  - reservation policy    : 'reservation.default_expiry_hours' = '72'
 *  - integration toggles   : 'ird.cbms_enabled' = 'false'
 *
 * (Site-facing identity/social/publish settings live in WebsiteSetting;
 * document numbering lives in Counter.)
 *
 * Conventions:
 *  - keys are dot.separated snake_case, read-only after first deploy for
 *    system-owned keys (prefix 'system.'); admin-editable keys have no prefix
 *  - value is TEXT; valueType tells the consumer how to parse it
 *  - caching: the service layer may cache values in memory and invalidate
 *    on save — do not read this table per request in hot paths
 */
@Entity
@Table(name = "settings", uniqueConstraints = {
    @UniqueConstraint(name = "uk_settings_key", columnNames = "setting_key")
}, indexes = {
    @Index(name = "idx_settings_group", columnList = "setting_group")
})
@Getter
@Setter
public class Setting extends BaseEntity {

    /** Dot.separated key: 'invoice.default_vat_rate', 'service.slot_capacity'. */
    @Column(name = "setting_key", nullable = false, unique = true, length = 80)
    private String settingKey;

    /** Raw value as text; parsed according to valueType. */
    @Column(name = "setting_value", columnDefinition = "TEXT")
    private String settingValue;

    /** How to parse settingValue: 'STRING', 'NUMBER', 'BOOLEAN', 'JSON'. */
    @Column(name = "value_type", nullable = false, length = 20)
    private String valueType = "STRING";

    /** Admin UI grouping: 'GENERAL', 'INVOICING', 'SERVICE', 'INVENTORY', 'INTEGRATIONS'. */
    @Column(name = "setting_group", nullable = false, length = 30)
    private String settingGroup = "GENERAL";

    /** Human description shown in the admin settings screen. */
    @Column(length = 255)
    private String description;

    /** Last staff member who changed this value. */
    @Column(name = "updated_by", columnDefinition = "UUID")
    private UUID updatedBy;
}
