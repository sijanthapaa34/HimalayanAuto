package com.HimalayanAuto.CFMoto.model.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Type of service work performed on a job card.
 *
 * Drives:
 *  - Default labor pricing templates in the workshop view
 *  - Warranty flow: WARRANTY_SERVICE job cards require warrantyClaim = true
 *    and parts consumed are flagged isWarrantyPart on JobCardPart (not billed)
 *  - Reporting: service revenue split (maintenance vs repair vs accident)
 */
@Getter
@RequiredArgsConstructor
public enum ServiceType {

    /** Scheduled periodic maintenance (1st/2nd/3rd service, oil change). */
    REGULAR_SERVICE("Regular Service"),

    /** Unscheduled repair of a specific fault. */
    REPAIR("Repair"),

    /** Work performed under manufacturer warranty. */
    WARRANTY_SERVICE("Warranty Service"),

    /** Collision or accident damage restoration. */
    ACCIDENT_REPAIR("Accident Repair"),

    /** Pre-delivery inspection before handing over a new unit. */
    PRE_DELIVERY_INSPECTION("Pre-Delivery Inspection"),

    /** Fitting of accessories or spare parts. */
    PARTS_FITTING("Parts Fitting"),

    /** Electrical and diagnostics work. */
    ELECTRICAL_WORK("Electrical Work"),

    /** Work that does not fit the categories above. */
    OTHER("Other");

    private final String displayName;
}
