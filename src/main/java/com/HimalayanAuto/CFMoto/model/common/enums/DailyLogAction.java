package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Action types recorded in the DailyActivityLog.
 *
 * The DailyActivityLog is the admin's "what happened today" feed. Every
 * significant dealership event emits a row here, so the admin dashboard can
 * show a single chronological feed without joining 8+ tables.
 *
 * Categories:
 *   - SALE_*       — sales transactions (motorcycles, accessories, parts)
 *   - PAYMENT_*    — money in (payments cleared, deposits received)
 *   - INVENTORY_*  — stock movements (received, issued, adjusted, damaged)
 *   - MOTORCYCLE_* — motorcycle lifecycle events (reserved, sold, delivered)
 *   - SERVICE_*    — job cards
 *   - CRM_*        — inquiries, test rides, customer registrations
 *   - USER_*       — staff actions (login, role change, price edit)
 */
public enum DailyLogAction {

    // Sales
    SALE_CREATED,
    SALE_INVOICED,
    SALE_PAID,
    SALE_REFUNDED,
    SALE_CANCELLED,

    // Payments
    PAYMENT_RECEIVED,
    PAYMENT_CLEARED,
    PAYMENT_BOUNCED,

    // Inventory
    INVENTORY_RECEIVED,
    INVENTORY_ISSUED,
    INVENTORY_SOLD,
    INVENTORY_ADJUSTED,
    INVENTORY_DAMAGED,
    INVENTORY_TRANSFERRED,

    // Motorcycle lifecycle
    MOTORCYCLE_RECEIVED,
    MOTORCYCLE_AVAILABLE,
    MOTORCYCLE_RESERVED,
    MOTORCYCLE_SOLD,
    MOTORCYCLE_DELIVERED,

    // Service
    // Legacy persisted actions retained for historical activity rows.
    SERVICE_APPOINTMENT_BOOKED,
    SERVICE_APPOINTMENT_COMPLETED,
    JOB_CARD_CREATED,
    JOB_CARD_COMPLETED,
    JOB_CARD_CANCELLED,

    // CRM
    INQUIRY_RECEIVED,
    INQUIRY_CONVERTED,
    TEST_RIDE_BOOKED,
    TEST_RIDE_COMPLETED,
    CUSTOMER_REGISTERED,

    // User/staff
    USER_LOGIN,
    USER_CREATED,
    PRICE_UPDATED,
    STOCK_ADJUSTED
}
