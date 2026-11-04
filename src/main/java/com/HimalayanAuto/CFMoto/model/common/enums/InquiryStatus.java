package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Inquiry status through the sales funnel.
 *
 * Default round-robin assignment to a salesperson on NEW.
 */
public enum InquiryStatus {

    /** New inquiry received; awaiting salesperson pickup. */
    NEW,

    /** Salesperson has acknowledged and made first contact. */
    ACKNOWLEDGED,

    /** In active conversation with customer. */
    IN_PROGRESS,

    /** Test ride scheduled from this inquiry. */
    TEST_RIDE_BOOKED,

    /** Converted to a sale. Terminal. */
    CONVERTED,

    /** Customer declined or non-responsive after 3 follow-ups. */
    LOST,

    /** Customer bought from competitor. */
    LOST_TO_COMPETITOR,

    /** Customer asked to be contacted later (e.g., after festival). */
    NURTURING,

    /** Duplicate of another inquiry. */
    DUPLICATE,

    /** Spam or invalid contact info. */
    INVALID
}
