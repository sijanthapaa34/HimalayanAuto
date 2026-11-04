package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Job card lifecycle in the service workshop.
 *
 * Flow:
 *   CREATED → DIAGNOSING → AWAITING_APPROVAL → APPROVED → IN_PROGRESS
 *          → QUALITY_CHECK → READY_FOR_DELIVERY → DELIVERED
 *
 * Branches:
 *   - At AWAITING_APPROVAL: customer may decline → CANCELLED_BY_CUSTOMER
 *   - At any pre-IN_PROGRESS stage: service advisor may cancel → CANCELLED_BY_SHOWROOM
 *   - At QUALITY_CHECK: fail → back to IN_PROGRESS for rework
 */
public enum JobCardStatus {

    /** Job card created; customer complaint recorded; not yet assigned to technician. */
    CREATED,

    /** Technician assigned and diagnosing the issue. */
    DIAGNOSING,

    /** Diagnosis complete; estimate sent to customer; awaiting approval. */
    AWAITING_APPROVAL,

    /** Customer approved the estimate; work can begin. */
    APPROVED,

    /** Technician performing the repair/service. Parts being consumed. */
    IN_PROGRESS,

    /** Work complete; quality check in progress. */
    QUALITY_CHECK,

    /** QC passed; ready for customer pickup. Invoice generated. */
    READY_FOR_DELIVERY,

    /** Customer collected the vehicle. Terminal state. */
    DELIVERED,

    /** Customer declined the estimate. Terminal. */
    CANCELLED_BY_CUSTOMER,

    /** Showroom cancelled (parts unavailable, scheduling conflict, etc.). Terminal. */
    CANCELLED_BY_SHOWROOM
}
