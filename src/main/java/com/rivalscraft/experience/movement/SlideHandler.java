package com.rivalscraft.experience.movement;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModSounds;
import com.rivalscraft.experience.inventory.LoadoutManager;
import com.rivalscraft.experience.network.NetworkHandler;
import com.rivalscraft.experience.network.SlideSyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SlideHandler {
    private static final String TAG = "RivalsCraftSlide";

    private SlideHandler() {
    }

    public static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(TAG)) {
            root.put(TAG, new CompoundTag());
        }
        return root.getCompound(TAG);
    }

    public static boolean isSliding(Player player) {
        return data(player).getBoolean("Active");
    }

    public static float progress(Player player) {
        return data(player).getFloat("Progress");
    }

    public static void tryStart(ServerPlayer player, float dirX, float dirZ) {
        if (!LoadoutManager.isInMatch(player)) {
            return;
        }
        if (player.isSpectator() || player.getAbilities().flying || !player.onGround()) {
            return;
        }
        if (player.containerMenu != player.inventoryMenu) {
            return;
        }
        CompoundTag tag = data(player);
        long now = player.level().getGameTime();
        if (tag.getBoolean("Active")) {
            return;
        }
        if (now < tag.getLong("ReadyAt")) {
            return;
        }
        Vec3 move = player.getDeltaMovement();
        double horiz = Math.sqrt(move.x * move.x + move.z * move.z);
        Vec3 lookFlat = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        Vec3 wish = new Vec3(dirX, 0, dirZ);
        if (wish.lengthSqr() < 1.0E-4) {
            wish = horiz > 0.01 ? new Vec3(move.x, 0, move.z) : lookFlat;
        }
        if (wish.lengthSqr() < 1.0E-4) {
            return;
        }
        wish = wish.normalize();
        if (horiz < RivalsCraftConfig.COMMON.slideMinSpeed.get() && player.isSprinting() == false && player.getDeltaMovement().horizontalDistance() < 0.05) {
            // still allow if they are walking with input
            if (Math.abs(dirX) + Math.abs(dirZ) < 0.2f) {
                return;
            }
        }
        tag.putBoolean("Active", true);
        tag.putFloat("DirX", (float) wish.x);
        tag.putFloat("DirZ", (float) wish.z);
        tag.putFloat("Progress", 0f);
        tag.putFloat("Peak", 0f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SLIDE.get(), SoundSource.PLAYERS, 0.7f, 1.05f);
        player.setForcedPose(Pose.SWIMMING);
        NetworkHandler.sendToTracking(player, new SlideSyncPacket(player.getUUID(), true, 0f, (float) wish.x, (float) wish.z));
    }

    public static void tick(Player player) {
        CompoundTag tag = data(player);
        if (!tag.getBoolean("Active")) {
            if (player.getForcedPose() == Pose.SWIMMING && player instanceof ServerPlayer server && LoadoutManager.isInMatch(server)) {
                player.setForcedPose(null);
            }
            return;
        }
        float duration = RivalsCraftConfig.COMMON.slideDuration.get().floatValue();
        float progress = tag.getFloat("Progress") + (1.0f / 20.0f) / Math.max(0.05f, duration);
        tag.putFloat("Progress", progress);
        float eased = ease(progress);
        float speed = RivalsCraftConfig.COMMON.slideSpeed.get().floatValue();
        // Ease in, hold, ease out. Cap so we never accelerate beyond configured peak.
        float envelope = progress < 0.18f ? progress / 0.18f : progress > 0.72f ? Math.max(0f, 1f - (progress - 0.72f) / 0.28f) : 1f;
        envelope = envelope * envelope * (3f - 2f * envelope);
        double vx = tag.getFloat("DirX") * speed * envelope;
        double vz = tag.getFloat("DirZ") * speed * envelope;
        Vec3 current = player.getDeltaMovement();
        double cap = speed * 1.05;
        double nx = Mth.clamp(vx, -cap, cap);
        double nz = Mth.clamp(vz, -cap, cap);
        player.setDeltaMovement(nx, Math.min(current.y, 0.02), nz);
        player.hurtMarked = true;
        player.setForcedPose(Pose.SWIMMING);
        player.resetFallDistance();
        if (player instanceof ServerPlayer server) {
            if (player.tickCount % 2 == 0) {
                NetworkHandler.sendToTracking(server, new SlideSyncPacket(player.getUUID(), true, progress, tag.getFloat("DirX"), tag.getFloat("DirZ")));
            }
        }
        if (progress >= 1f || !player.onGround() && current.y > 0.25) {
            stop(player);
        }
    }

    public static void stop(Player player) {
        CompoundTag tag = data(player);
        if (!tag.getBoolean("Active")) {
            return;
        }
        tag.putBoolean("Active", false);
        tag.putFloat("Progress", 0f);
        long cooldown = Math.round(RivalsCraftConfig.COMMON.slideCooldown.get() * 20.0);
        tag.putLong("ReadyAt", player.level().getGameTime() + cooldown);
        player.setForcedPose(null);
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x * 0.35, v.y, v.z * 0.35);
        if (player instanceof ServerPlayer server) {
            NetworkHandler.sendToTracking(server, new SlideSyncPacket(player.getUUID(), false, 0f, 0f, 0f));
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
