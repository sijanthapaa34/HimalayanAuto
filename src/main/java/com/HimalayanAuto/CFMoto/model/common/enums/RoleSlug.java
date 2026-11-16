package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Built-in role slugs for role-based authorization.
 *
 * The system uses three primary roles:
 * - ADMIN: Full system access (owner and manager capabilities)
 * - SERVICE: Service and inventory management
 * - SALES: Sales and customer management
 * Legacy role slugs remain valid for existing assignments and map to their
 * canonical role for authorization.
 */
public enum RoleSlug {

    /** Full administrative access; can manage users, roles, and all system functions. */
    ADMIN,

    /** Service and inventory management; can manage motorcycles, parts, suppliers, and service records. */
    SERVICE,

    /** Sales and customer management; can manage sales, customers, reservations, and test rides. */
    SALES,

    // Legacy roles - maintained for backward compatibility
    /** @deprecated Use ADMIN instead. Full access; can manage users and roles. */
    @Deprecated
    OWNER,

    /** @deprecated Use ADMIN instead. All operational access except salary and owner-only financials. */
    @Deprecated
    MANAGER,

    /** @deprecated Use SALES instead. Inquiries, test rides, customers, invoices, payments. */
    @Deprecated
    SALESPERSON,

    /** @deprecated Use SERVICE instead. Manages motorcycle, inventory; sees and set cost. Can make job card. */
    @Deprecated
    SERVICEPERSON;

    /**
     * Maps persisted legacy slugs to the role names used by current API guards.
     * The original slug remains available for compatibility with existing guards.
     */
    public RoleSlug canonical() {
        return switch (this) {
            case OWNER, MANAGER -> ADMIN;
            case SALESPERSON -> SALES;
            case SERVICEPERSON -> SERVICE;
            default -> this;
        };
    }

}
