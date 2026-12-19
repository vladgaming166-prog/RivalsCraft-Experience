package com.rivalscraft.experience.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class ClientRecoil {
    private static float pitch;
    private static float remaining;

    private ClientRecoil() {
    }

    public static void add(float amount) {
        pitch += amount;
        remaining += amount;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || remaining <= 0) {
            remaining = 0;
            pitch = 0;
            return;
        }
        float step = Math.min(remaining, 0.35f + remaining * 0.25f);
        mc.player.setXRot(mc.player.getXRot() - step);
        remaining -= step;
        pitch = Mth.lerp(0.4f, pitch, remaining);
    }
}
