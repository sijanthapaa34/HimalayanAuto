package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Built-in role slugs. Custom roles can be added via the admin UI,
 * but these six are system-defined and cannot be deleted.
 *
 * Permission assignment is in the RolePermission join table.
 *
 * @see com.HimalayanAuto.CFMoto.identity.Permission for the permission code catalog
 */
public enum RoleSlug {

    /** Full access; can manage users and roles. */
    OWNER,

    /** All operational access except salary and owner-only financials. */
    MANAGER,

    /** Owns inquiries, test rides, customers; no cost visibility. */
    SALESPERSON,

    /** Manages motorcycle inventory; sees cost. */
    INVENTORY_MANAGER,

    /** Generates invoices; records payments; sees financial totals. */
    ACCOUNTANT,

    /** Read-only access for audit/review purposes. */
    AUDITOR
}
