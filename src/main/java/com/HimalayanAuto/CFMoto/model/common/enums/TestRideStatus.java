package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Test ride lifecycle.
 *
 * A test ride may originate from a customer inquiry (channel = INQUIRY)
 * or be booked directly via the /test-ride page (channel = WEBSITE).
 */
public enum TestRideStatus {

    /** Customer submitted booking; awaiting salesperson confirmation. */
    REQUESTED,

    /** Salesperson confirmed time + demo bike availability. */
    CONFIRMED,

    /** Customer did not show up within 30 min of scheduled time. */
    NO_SHOW,

    /** Customer arrived; license verified; agreement signed; ride in progress. */
    IN_PROGRESS,

    /** Ride completed; feedback captured. */
    COMPLETED,

    /** Customer cancelled before scheduled time. */
    CANCELLED_BY_CUSTOMER,

    /** Showroom cancelled (weather, demo bike unavailable, etc.). */
    CANCELLED_BY_SHOWROOM
}
