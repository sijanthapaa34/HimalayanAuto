package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Motorcycle unit lifecycle.
 *
 * Each transition is recorded as an immutable MotorcycleEvent row.
 * Financial states (SOLD, DELIVERED, WRITTEN_OFF) are irreversible —
 * corrections happen via credit notes, never by mutating the original event.
 *
 */
public enum MotorcycleStatus {

    /** PO created, supplier + cost recorded. Not yet received. */
    PURCHASED,

    /** Goods received note posted; engine/chassis verified. */
    RECEIVED,

    /** Pre-delivery inspection checklist completed. */
    INSPECTED,

    /** Public listing; sellable. */
    AVAILABLE,

    /** Held for a customer against a deposit (default 72h). */
    RESERVED,

    /** Invoice + VAT recorded; payment received. IRREVERSIBLE. */
    SOLD,

    /** Delivery note signed; ownership transferred. IRREVERSIBLE. */
    DELIVERED,

    /** QC fail or in-store damage; insurance claim may follow. */
    DAMAGED,

    /** Customer return within policy; restock fee may apply. */
    RETURNED,

//    Outsider is for the motorcycle which was not purchased from  us but came for services
    OUTSIDER,

    /** Model end-of-life; delisted from public site. */
    DISCONTINUED,

    /** Loss recorded; terminal state. IRREVERSIBLE. */
    WRITTEN_OFF
}
