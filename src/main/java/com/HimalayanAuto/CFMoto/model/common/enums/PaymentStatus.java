package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Payment lifecycle.
 *
 * CHEQUE payments start PENDING and move to CLEARED on bank clearance
 * (or BOUNCED if the cheque is returned). Digital wallet payments
 * (ESEWA, KHALTI, FONEPAY) move directly to CLEARED on webhook confirmation.
 */
public enum PaymentStatus {

    UNPAID,

    /** Recorded but not yet confirmed (e.g., cheque deposited, awaiting clearance). */
    PENDING,

    PARTIAL,

    /** Funds confirmed in showroom account. */
    CLEARED,

    /** Cheque returned by bank; payment invalid. */
    BOUNCED,

    /** Refund issued to customer. */
    REFUNDED
}