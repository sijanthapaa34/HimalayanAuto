package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Type of service work performed on a job card.
 *
 * Drives:
 *  - Default labor pricing templates in the workshop view
 *  - Warranty flow: WARRANTY_SERVICE job cards require warrantyClaim = true
 *    and parts consumed are flagged isWarrantyPart on JobCardPart (not billed)
 *  - Reporting: service revenue split (maintenance vs repair vs accident)
 */
public enum ServiceType {

    /** Scheduled periodic maintenance (1st/2nd/3rd... service, oil change). */
    REGULAR_SERVICE,

    /** Unscheduled repair of a specific fault (engine, brake, suspension...). */
    REPAIR,

    /** Work performed under manufacturer warranty; not billed to customer. */
    WARRANTY_SERVICE,

    /** Collision / accident damage restoration (usually insurance-backed). */
    ACCIDENT_REPAIR,

    /** Pre-delivery inspection and setup before handing over a new unit. */
    PRE_DELIVERY_INSPECTION,

    /** Fitting of accessories or spare parts purchased over the counter. */
    PARTS_FITTING,

    /** Electrical / diagnostics-only work (ECU, wiring, lights, battery). */
    ELECTRICAL_WORK,

    /** Anything that does not fit the categories above. */
    OTHER
}
