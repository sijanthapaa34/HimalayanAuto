package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * How the inquiry arrived at the dealership.
 * Drives marketing attribution reporting.
 */
public enum InquiryChannel {

    /** Public website contact form. */
    WEBSITE_FORM,

    /** Pre-filled WhatsApp deep link from a model page. */
    WHATSAPP,

    /** Inbound phone call to the showroom. */
    PHONE_CALL,

    /** Walk-in visitor to the showroom. */
    WALK_IN,

    /** Facebook page message or lead form. */
    FACEBOOK,

    /** Instagram direct message. */
    INSTAGRAM,

    /** Referral from an existing customer. */
    REFERRAL,

    /** Third-party portal (nepalautomart, bikepricenepal). */
    PORTAL,

    /** Email to showroom inbox. */
    EMAIL
}
