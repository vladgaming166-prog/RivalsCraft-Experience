package com.rivalscraft.experience.weapon;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.function.Supplier;

public enum WeaponKind {
    ASSAULT("assault_rifle", true, true, false),
    SNIPER("sniper_rifle", true, true, true),
    HANDGUN("handgun", false, true, false),
    FISTS("fists", false, false, false),
    GRENADE("grenade", false, false, false);

    private final String id;
    private final boolean primary;
    private final boolean firearm;
    private final boolean scoped;

    WeaponKind(String id, boolean primary, boolean firearm, boolean scoped) {
        this.id = id;
        this.primary = primary;
        this.firearm = firearm;
        this.scoped = scoped;
    }

    public String id() {
        return id;
    }

    public boolean primary() {
        return primary;
    }

    public boolean firearm() {
        return firearm;
    }

    public boolean scoped() {
        return scoped;
    }

    public int magazineSize() {
        return switch (this) {
            case ASSAULT -> RivalsCraftConfig.COMMON.assaultMagazine.get();
            case SNIPER -> RivalsCraftConfig.COMMON.sniperMagazine.get();
            case HANDGUN -> RivalsCraftConfig.COMMON.handgunMagazine.get();
            default -> 0;
        };
    }

    public int reloadTicks() {
        return switch (this) {
            case ASSAULT -> RivalsCraftConfig.COMMON.reloadTicksAssault.get();
            case SNIPER -> RivalsCraftConfig.COMMON.reloadTicksSniper.get();
            case HANDGUN -> RivalsCraftConfig.COMMON.reloadTicksHandgun.get();
            default -> 0;
        };
    }

    public float damage() {
        return switch (this) {
            case ASSAULT -> RivalsCraftConfig.COMMON.assaultDamage.get().floatValue();
            case SNIPER -> RivalsCraftConfig.COMMON.sniperDamage.get().floatValue();
            case HANDGUN -> RivalsCraftConfig.COMMON.handgunDamage.get().floatValue();
            case FISTS -> RivalsCraftConfig.COMMON.fistsDamage.get().floatValue();
            case GRENADE -> RivalsCraftConfig.COMMON.grenadeDamage.get().floatValue();
        };
    }

    public int rpm() {
        return this == ASSAULT ? RivalsCraftConfig.COMMON.assaultRpm.get() : 360;
    }

    public int fireDelayTicks() {
        if (this == SNIPER) {
            return 16;
        }
        if (this == HANDGUN) {
            return 4;
        }
        int rpm = Math.max(60, rpm());
        return Math.max(1, Math.round(1200.0f / rpm));
    }

    public Supplier<SoundEvent> shootSound() {
        return switch (this) {
            case ASSAULT -> ModSounds.ASSAULT_SHOOT;
            case SNIPER -> ModSounds.SNIPER_SHOOT;
            case HANDGUN -> ModSounds.HANDGUN_SHOOT;
            case FISTS -> ModSounds.PUNCH;
            case GRENADE -> ModSounds.GRENADE_THROW;
        };
    }

    public Supplier<SoundEvent> reloadSound() {
        return switch (this) {
            case ASSAULT -> ModSounds.ASSAULT_RELOAD;
            case SNIPER -> ModSounds.SNIPER_RELOAD;
            case HANDGUN -> ModSounds.HANDGUN_RELOAD;
            default -> ModSounds.UI_CLICK;
        };
    }

    public Supplier<SoundEvent> drawSound() {
        return switch (this) {
            case ASSAULT -> ModSounds.ASSAULT_DRAW;
            case SNIPER -> ModSounds.SNIPER_DRAW;
            case HANDGUN -> ModSounds.HANDGUN_DRAW;
            default -> ModSounds.UI_CLICK;
        };
    }

    public static WeaponKind fromGunId(String gunId) {
        if (gunId == null) {
            return HANDGUN;
        }
        String path = gunId.contains(":") ? gunId.substring(gunId.indexOf(':') + 1) : gunId;
        return switch (path.toLowerCase(Locale.ROOT)) {
            case "assault_rifle", "assault" -> ASSAULT;
            case "sniper_rifle", "sniper" -> SNIPER;
            default -> HANDGUN;
        };
    }

    public static boolean isRivalsFirearm(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Items.AIR)) {
            return false;
        }
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key != null && RivalsCraft.MOD_ID.equals(key.getNamespace())) {
            String path = key.getPath();
            return path.equals("assault_rifle") || path.equals("sniper_rifle") || path.equals("handgun");
        }
        if (stack.getTag() != null && stack.getTag().contains("GunId")) {
            String id = stack.getTag().getString("GunId");
            return id.startsWith(RivalsCraft.MOD_ID + ":");
        }
        return false;
    }
}
