package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Notification type identifiers used by the backend. Legacy values remain
 * so existing notification rows can still be read.
 *
 * Routing model (Notification entity):
 *   - notification.userId set       → bell of that specific user only
 *   - notification.userId NULL and
 *     targetRoleSlug = 'ALL'        → every active staff user
 *   - otherwise                     → every user holding that role
 *
 * Mapping to live events:
 *   LOW_STOCK              InventoryItem.qtyOnHand <= minStock (on movement or nightly check)
 *   NEW_JOB_CARD           JobCard created (from appointment or walk-in)
 *   JOB_CARD_READY         JobCard status → READY_FOR_DELIVERY
 *   NEW_INQUIRY            Website Inquiry created and unassigned
 *   FOLLOWUP_DUE           Inquiry.followUpAt reached, still not CONVERTED/LOST
 *   TEST_RIDE_REQUESTED    Public TestRide booking submitted (REQUESTED)
 *   APPOINTMENT_REQUESTED  legacy type retained for stored notification history
 *   RESERVATION_EXPIRING   Reservation.expiresAt within 24h, still ACTIVE
 *   PAYMENT_OVERDUE        Sale has outstanding balance past agreed due date
 *   DISCOUNT_APPROVAL      Sale/JobCard discount above the staff's limit → OWNER/Manager approval
 *   PURCHASE_ORDER_RECEIVED All PO lines received (status → received)
 *   SYSTEM_ANNOUNCEMENT    Manual broadcast from OWNER (policy change, holiday, etc.)
 */
public enum NotificationType {

    /** Stock of an inventory item fell to/below minStock. */
    LOW_STOCK,

    /** A new service job card was opened. */
    NEW_JOB_CARD,

    /** Job card passed quality check; vehicle ready for customer pickup. */
    JOB_CARD_READY,

    /** New customer inquiry arrived via website/portal. */
    NEW_INQUIRY,

    /** A pending inquiry has a follow-up scheduled for today. */
    FOLLOWUP_DUE,

    /** Customer requested a test ride from the public site. */
    TEST_RIDE_REQUESTED,

    /** Legacy type retained so existing notification rows remain readable. */
    APPOINTMENT_REQUESTED,

    /** A motorcycle reservation is about to expire. */
    RESERVATION_EXPIRING,

    /** A sale still has unpaid balance past its due date. */
    PAYMENT_OVERDUE,

    /** Discount exceeded staff limit; needs OWNER/Manager approval. */
    DISCOUNT_APPROVAL,

    /** Purchase order fully received; items now in stock. */
    PURCHASE_ORDER_RECEIVED,

    /** Manual announcement broadcast to staff by the owner. */
    SYSTEM_ANNOUNCEMENT
}
