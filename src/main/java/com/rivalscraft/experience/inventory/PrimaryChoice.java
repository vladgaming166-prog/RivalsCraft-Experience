package com.rivalscraft.experience.inventory;

import com.rivalscraft.experience.weapon.WeaponKind;

public enum PrimaryChoice {
    ASSAULT,
    SNIPER;

    public WeaponKind kind() {
        return this == SNIPER ? WeaponKind.SNIPER : WeaponKind.ASSAULT;
    }

    public static PrimaryChoice from(String value) {
        if (value == null) {
            return ASSAULT;
        }
        if (value.equalsIgnoreCase("sniper") || value.equalsIgnoreCase("sniper_rifle")) {
            return SNIPER;
        }
        return ASSAULT;
    }
}
