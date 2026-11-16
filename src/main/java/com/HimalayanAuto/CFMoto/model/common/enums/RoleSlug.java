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

}
