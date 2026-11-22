package com.HimalayanAuto.CFMoto.model.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum InventoryCategory {

    // Spare Parts
    BRAKE_SYSTEM("Brake System", InventoryItemType.SPARE_PART),
    ENGINE("Engine", InventoryItemType.SPARE_PART),
    ELECTRICAL("Electrical", InventoryItemType.SPARE_PART),
    FUEL_SYSTEM("Fuel System", InventoryItemType.SPARE_PART),
    TRANSMISSION("Transmission", InventoryItemType.SPARE_PART),
    BODY("Body", InventoryItemType.SPARE_PART),
    CONSUMABLES("Consumables", InventoryItemType.SPARE_PART),

    // Accessories
    HELMETS("Helmets", InventoryItemType.ACCESSORY),
    GLOVES("Gloves", InventoryItemType.ACCESSORY),
    JACKETS("Jackets", InventoryItemType.ACCESSORY),
    BOOTS("Boots", InventoryItemType.ACCESSORY),
    RIDING_PANTS("Riding Pants", InventoryItemType.ACCESSORY),
    CRASH_GUARDS("Crash Guards", InventoryItemType.ACCESSORY),
    LUGGAGE("Luggage", InventoryItemType.ACCESSORY),
    LIGHTING("Lighting", InventoryItemType.ACCESSORY);

    private final String displayName;
    private final InventoryItemType itemType;

    public String getSlug() {
        return name().toLowerCase().replace('_', '-');
    }
}
