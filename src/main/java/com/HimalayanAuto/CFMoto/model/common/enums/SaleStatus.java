package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Sale lifecycle.
 *
 * DRAFT and INVOICED are reversible. PAID and PARTIAL transition to REFUNDED
 * via a credit note (separate document), not by mutating this status back.
 */
public enum SaleStatus {

    /** Salesperson building the sale; no invoice number assigned. */
    DRAFT,

    /** Invoice generated with IRD-format number; not yet submitted to CBMS. */
    INVOICED,

    /** Full payment received; invoice submitted to CBMS. */
    PAID,

    /** Partial payment received; balance outstanding. */
    PARTIAL,

    /** Credit note issued against this sale. Reference originalSaleId. */
    REFUNDED,

    /** Cancelled before invoicing; no financial impact. */
    CANCELLED
}
