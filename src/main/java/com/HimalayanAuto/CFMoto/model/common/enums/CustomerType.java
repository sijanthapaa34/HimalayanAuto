package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Customer type.
 *
 * INDIVIDUAL is the default for walk-in retail buyers.
 * CORPORATE covers fleet purchases (tour companies, delivery services).
 * FOREIGN_TOURIST is for international buyers — typically pay in cash/USD-equivalent
 * and may not have a Nepali phone number (validation rules relaxed).
 */
public enum CustomerType {

    INDIVIDUAL,
    CORPORATE,
    FOREIGN_TOURIST
}
