package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Service appointment lifecycle.
 *
 * A service appointment is the customer-facing booking. When the customer
 * arrives, the service advisor converts the appointment into a JobCard.
 *
 * REQUESTED → CONFIRMED → (customer arrives) → JobCard CREATED → appointment COMPLETED
 *                      ↘ CANCELLED_BY_CUSTOMER or CANCELLED_BY_SHOWROOM
 */
public enum ServiceAppointmentStatus {

    /** Customer submitted booking; awaiting service advisor confirmation. */
    REQUESTED,

    /** Advisor confirmed slot + technician availability. */
    CONFIRMED,

    /** Customer arrived; job card created; appointment fulfilled. */
    COMPLETED,

    /** Customer cancelled before scheduled time. */
    CANCELLED_BY_CUSTOMER,

    /** Showroom cancelled (technician sick, bay unavailable, etc.). */
    CANCELLED_BY_SHOWROOM,

    /** Customer did not show within 30 min of scheduled time. */
    NO_SHOW
}
