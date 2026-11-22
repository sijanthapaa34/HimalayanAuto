package com.HimalayanAuto.CFMoto.model.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum InventorySubcategory {

    // Brake System
    BRAKE_PADS(InventoryCategory.BRAKE_SYSTEM, "Brake Pads"),
    BRAKE_DISCS(InventoryCategory.BRAKE_SYSTEM, "Brake Discs"),
    BRAKE_LEVERS(InventoryCategory.BRAKE_SYSTEM, "Brake Levers"),

    // Engine
    ENGINE_OIL(InventoryCategory.ENGINE, "Engine Oil"),
    OIL_FILTER(InventoryCategory.ENGINE, "Oil Filter"),
    AIR_FILTER(InventoryCategory.ENGINE, "Air Filter"),

    // Helmets
    FULL_FACE(InventoryCategory.HELMETS, "Full Face"),
    HALF_FACE(InventoryCategory.HELMETS, "Half Face"),
    MODULAR(InventoryCategory.HELMETS, "Modular"),

    // Gloves
    RIDING_GLOVES(InventoryCategory.GLOVES, "Riding Gloves"),
    WINTER_GLOVES(InventoryCategory.GLOVES, "Winter Gloves");

    private final InventoryCategory parentCategory;
    private final String displayName;

    public String getSlug() {
        return name().toLowerCase().replace('_', '-');
    }
}