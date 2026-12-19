package com.rivalscraft.experience.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class RivalsCraftConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Common COMMON;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        COMMON = new Common(common);
        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        CLIENT = new Client(client);
        CLIENT_SPEC = client.build();
    }

    public static final class Common {
        public final ForgeConfigSpec.DoubleValue slideSpeed;
        public final ForgeConfigSpec.DoubleValue slideDuration;
        public final ForgeConfigSpec.DoubleValue slideCooldown;
        public final ForgeConfigSpec.DoubleValue slideMinSpeed;
        public final ForgeConfigSpec.DoubleValue fistsDamage;
        public final ForgeConfigSpec.DoubleValue fistsRange;
        public final ForgeConfigSpec.IntValue fistsCooldownTicks;
        public final ForgeConfigSpec.DoubleValue grenadeDamage;
        public final ForgeConfigSpec.DoubleValue grenadeRadius;
        public final ForgeConfigSpec.IntValue grenadeFuseTicks;
        public final ForgeConfigSpec.IntValue grenadeCount;
        public final ForgeConfigSpec.BooleanValue grenadeBreakBlocks;
        public final ForgeConfigSpec.DoubleValue assaultDamage;
        public final ForgeConfigSpec.IntValue assaultRpm;
        public final ForgeConfigSpec.IntValue assaultMagazine;
        public final ForgeConfigSpec.DoubleValue sniperDamage;
        public final ForgeConfigSpec.IntValue sniperMagazine;
        public final ForgeConfigSpec.DoubleValue handgunDamage;
        public final ForgeConfigSpec.IntValue handgunMagazine;
        public final ForgeConfigSpec.IntValue reloadTicksAssault;
        public final ForgeConfigSpec.IntValue reloadTicksSniper;
        public final ForgeConfigSpec.IntValue reloadTicksHandgun;
        public final ForgeConfigSpec.IntValue scoreLimit;
        public final ForgeConfigSpec.IntValue roundCountdownTicks;
        public final ForgeConfigSpec.IntValue roundResetDelayTicks;
        public final ForgeConfigSpec.BooleanValue preventBlockBreakInMatch;
        public final ForgeConfigSpec.BooleanValue adventureDuringMatch;

        Common(ForgeConfigSpec.Builder b) {
            b.push("slide");
            slideSpeed = b.comment("Horizontal slide speed in blocks per tick at peak.").defineInRange("speed", 1.15D, 0.2D, 3.0D);
            slideDuration = b.comment("Slide duration in seconds.").defineInRange("duration", 0.72D, 0.2D, 2.5D);
            slideCooldown = b.comment("Cooldown after a slide in seconds.").defineInRange("cooldown", 0.85D, 0.0D, 5.0D);
            slideMinSpeed = b.comment("Minimum movement speed required to start a slide.").defineInRange("minSpeed", 0.08D, 0.01D, 0.5D);
            b.pop();

            b.push("weapons");
            fistsDamage = b.defineInRange("fistsDamage", 5.0D, 0.5D, 40.0D);
            fistsRange = b.defineInRange("fistsRange", 3.2D, 1.0D, 8.0D);
            fistsCooldownTicks = b.defineInRange("fistsCooldownTicks", 8, 1, 40);
            grenadeDamage = b.defineInRange("grenadeDamage", 12.0D, 1.0D, 80.0D);
            grenadeRadius = b.defineInRange("grenadeRadius", 3.5D, 1.0D, 12.0D);
            grenadeFuseTicks = b.defineInRange("grenadeFuseTicks", 40, 10, 200);
            grenadeCount = b.defineInRange("grenadeCount", 2, 1, 16);
            grenadeBreakBlocks = b.comment("If true, grenades may break blocks outside matches. Matches always keep blocks.")
                    .define("grenadeBreakBlocks", false);
            assaultDamage = b.defineInRange("assaultDamage", 6.0D, 0.5D, 40.0D);
            assaultRpm = b.defineInRange("assaultRpm", 700, 60, 1200);
            assaultMagazine = b.defineInRange("assaultMagazine", 30, 1, 90);
            sniperDamage = b.defineInRange("sniperDamage", 18.0D, 1.0D, 80.0D);
            sniperMagazine = b.defineInRange("sniperMagazine", 5, 1, 20);
            handgunDamage = b.defineInRange("handgunDamage", 5.0D, 0.5D, 40.0D);
            handgunMagazine = b.defineInRange("handgunMagazine", 12, 1, 40);
            reloadTicksAssault = b.defineInRange("reloadTicksAssault", 36, 5, 200);
            reloadTicksSniper = b.defineInRange("reloadTicksSniper", 48, 5, 200);
            reloadTicksHandgun = b.defineInRange("reloadTicksHandgun", 28, 5, 200);
            b.pop();

            b.push("match");
            scoreLimit = b.comment("First player to this score wins.").defineInRange("scoreLimit", 5, 1, 50);
            roundCountdownTicks = b.defineInRange("roundCountdownTicks", 60, 0, 400);
            roundResetDelayTicks = b.defineInRange("roundResetDelayTicks", 40, 0, 400);
            preventBlockBreakInMatch = b.define("preventBlockBreakInMatch", true);
            adventureDuringMatch = b.comment("Switch players to adventure while in a match and restore afterwards.")
                    .define("adventureDuringMatch", true);
            b.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue hudVisible;
        public final ForgeConfigSpec.DoubleValue soundVolume;
        public final ForgeConfigSpec.DoubleValue slideTilt;
        public final ForgeConfigSpec.DoubleValue slideFovBoost;
        public final ForgeConfigSpec.BooleanValue hideVanillaHotbar;

        Client(ForgeConfigSpec.Builder b) {
            b.push("hud");
            hudVisible = b.define("visible", true);
            hideVanillaHotbar = b.define("hideVanillaHotbar", true);
            b.pop();
            b.push("audio");
            soundVolume = b.comment("Master volume for RivalsCraft custom sounds.").defineInRange("volume", 1.0D, 0.0D, 2.0D);
            b.pop();
            b.push("slide");
            slideTilt = b.defineInRange("cameraTilt", 8.0D, 0.0D, 25.0D);
            slideFovBoost = b.defineInRange("fovBoost", 6.0D, 0.0D, 30.0D);
            b.pop();
        }
    }

    private RivalsCraftConfig() {
    }
}
