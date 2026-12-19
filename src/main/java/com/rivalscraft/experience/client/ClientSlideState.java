package com.rivalscraft.experience.client;

import com.rivalscraft.experience.network.SlideSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientSlideState {
    public static final Map<UUID, Slide> SLIDES = new ConcurrentHashMap<>();

    public record Slide(boolean active, float progress, float dirX, float dirZ) {
    }

    private ClientSlideState() {
    }

    public static void apply(SlideSyncPacket packet) {
        if (!packet.sliding) {
            SLIDES.remove(packet.player);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Player p = mc.level.getPlayerByUUID(packet.player);
                if (p != null) {
                    p.setForcedPose(null);
                }
            }
            return;
        }
        SLIDES.put(packet.player, new Slide(true, packet.progress, packet.dirX, packet.dirZ));
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Player p = mc.level.getPlayerByUUID(packet.player);
            if (p != null) {
                p.setForcedPose(Pose.SWIMMING);
            }
        }
    }

    public static Slide of(UUID id) {
        return SLIDES.getOrDefault(id, new Slide(false, 0f, 0f, 0f));
    }

    public static boolean localSliding() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        return of(mc.player.getUUID()).active();
    }
}
