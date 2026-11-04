package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Stock movement types. Every change to qty_on_hand is one of these.
 *
 * Each movement is an immutable row in stock_movements. The qty_on_hand column
 * on inventory_items is a derived cache that can be rebuilt from movements.
 *
 * Conventions:
 *   - delta > 0 for inbound movements (RECEIVE, RETURN, ADJUST positive)
 *   - delta < 0 for outbound movements (ISSUE, SALE, DAMAGE, ADJUST negative)
 *   - TRANSFER has delta=0 (location change only, no quantity change)
 */
public enum StockMovementType {

    /** Goods received against a purchase order or direct supplier delivery. delta > 0. */
    RECEIVE,

    /** Parts issued to a job card (consumed during service). delta < 0. */
    ISSUE,

    /** Sold to a customer via a Sale. delta < 0. */
    SALE,

    /** Manual stock adjustment (stocktake correction, system error fix). delta any. */
    ADJUST,

    /** Transfer between locations (showroom → service bay). delta = 0 (no qty change). */
    TRANSFER,

    /** Customer return (refund). delta > 0. */
    RETURN,

    /** Damaged / written off in store. delta < 0. */
    DAMAGE
}
