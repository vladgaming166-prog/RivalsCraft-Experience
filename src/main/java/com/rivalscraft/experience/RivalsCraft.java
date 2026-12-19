package com.rivalscraft.experience;

import net.minecraft.resources.ResourceLocation;

public final class RivalsCraft {
    public static final String MOD_ID = "rivalscraft";
    public static final String TACZ_MOD_ID = "tacz";

    public static final String GUN_ASSAULT = "assault_rifle";
    public static final String GUN_SNIPER = "sniper_rifle";
    public static final String GUN_HANDGUN = "handgun";

    public static final int HOTBAR_PRIMARY = 0;
    public static final int HOTBAR_SECONDARY = 1;
    public static final int HOTBAR_MELEE = 2;
    public static final int HOTBAR_UTILITY = 3;

    public static final String SAVED_INVENTORY_KEY = "RivalsCraftSavedInventory";
    public static final String SAVED_SLOT_KEY = "RivalsCraftSavedSlot";
    public static final String SAVED_GAMEMODE_KEY = "RivalsCraftSavedGameType";
    public static final String IN_MATCH_KEY = "RivalsCraftInMatch";
    public static final String PRIMARY_CHOICE_KEY = "RivalsCraftPrimary";

    private RivalsCraft() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public static ResourceLocation taczGunId(String gun) {
        return new ResourceLocation(MOD_ID, gun);
    }
}
