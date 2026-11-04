package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Distinguishes spare parts from accessories in the unified inventory_items table.
 *
 * SPARE_PART  — consumables/components for repair & maintenance
 *               (brake pads, oil filters, chain kits, spark plugs, gaskets)
 *               Typically model-specific; linked to MotorcycleModel via compatibilities.
 *
 * ACCESSORY   — rider gear + bike add-ons
 *               (helmets, gloves, jackets, boots, crash guards, windscreens, tank bags)
 *               May be universal (helmets) or model-specific (crash guards).
 *
 * Both types share the same stock management logic (qty_on_hand, min/max,
 * stock_movements). The distinction drives:
 *   - UI grouping (Parts catalog vs Accessories shop)
 *   - Filtering on the public website
 *   - Reporting (parts revenue vs accessories revenue)
 *   - Compatibility lookup (parts always model-specific; accessories sometimes)
 */
public enum InventoryItemType {
    SPARE_PART,
    ACCESSORY
}
