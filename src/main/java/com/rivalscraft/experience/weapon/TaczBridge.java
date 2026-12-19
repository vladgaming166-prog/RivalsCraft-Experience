package com.rivalscraft.experience.weapon;

import com.rivalscraft.experience.RivalsCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * Optional TaCZ integration. Uses only documented item ids and NBT keys
 * ({@code tacz:modern_kinetic_gun} + {@code GunId}) rather than compile-time API calls.
 */
public final class TaczBridge {
    public static final String GUN_ITEM_ID = "tacz:modern_kinetic_gun";
    public static final String AMMO_ITEM_ID = "tacz:ammo";
    public static final String TAG_GUN_ID = "GunId";
    public static final String TAG_FIRE_MODE = "GunFireMode";
    public static final String TAG_AMMO_COUNT = "GunCurrentAmmoCount";
    public static final String TAG_BULLET_IN_BARREL = "HasBulletInBarrel";
    public static final String TAG_AMMO_ID = "AmmoId";

    private TaczBridge() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(RivalsCraft.TACZ_MOD_ID);
    }

    @Nullable
    public static Item gunItem() {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
    }

    @Nullable
    public static Item ammoItem() {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo"));
    }

    public static boolean isTaczGun(ItemStack stack) {
        if (stack.isEmpty() || !isLoaded()) {
            return false;
        }
        Item item = gunItem();
        return item != null && stack.is(item);
    }

    public static ItemStack createGun(WeaponKind kind) {
        if (!isLoaded()) {
            return ItemStack.EMPTY;
        }
        Item item = gunItem();
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_GUN_ID, RivalsCraft.MOD_ID + ":" + kind.id());
        tag.putString(TAG_FIRE_MODE, kind == WeaponKind.ASSAULT ? "AUTO" : "SEMI");
        tag.putInt(TAG_AMMO_COUNT, kind.magazineSize());
        tag.putBoolean(TAG_BULLET_IN_BARREL, true);
        return stack;
    }

    public static ItemStack createAmmo(WeaponKind kind, int count) {
        if (!isLoaded()) {
            return ItemStack.EMPTY;
        }
        Item item = ammoItem();
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item, Math.min(64, Math.max(1, count)));
        String ammoId = switch (kind) {
            case SNIPER -> "tacz:338";
            case HANDGUN -> "tacz:9mm";
            default -> "tacz:556x45";
        };
        stack.getOrCreateTag().putString(TAG_AMMO_ID, ammoId);
        return stack;
    }

    public static String gunId(ItemStack stack) {
        if (stack.isEmpty() || stack.getTag() == null) {
            return "";
        }
        return stack.getTag().getString(TAG_GUN_ID);
    }

    public static boolean isRivalsGun(ItemStack stack, WeaponKind kind) {
        return isTaczGun(stack) && (RivalsCraft.MOD_ID + ":" + kind.id()).equals(gunId(stack));
    }

    public static int ammoCount(ItemStack stack) {
        if (stack.getTag() == null) {
            return 0;
        }
        return stack.getTag().getInt(TAG_AMMO_COUNT);
    }
}
