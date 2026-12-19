package com.rivalscraft.experience.client;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.client.hud.FpsHud;
import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.network.NetworkHandler;
import com.rivalscraft.experience.network.ReloadPacket;
import com.rivalscraft.experience.network.SelectSlotPacket;
import com.rivalscraft.experience.network.SlideStartPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RivalsCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean slideHeld;
    private static int lastSlot = 0;
    private static float tilt;
    private static float fovBonus;

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ClientMatchState.tick();
        ClientRecoil.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            slideHeld = false;
            return;
        }
        if (!ClientMatchState.inMatch()) {
            slideHeld = false;
            tilt = Mth.lerp(0.2f, tilt, 0f);
            fovBonus = Mth.lerp(0.2f, fovBonus, 0f);
            return;
        }
        if (mc.screen instanceof InventoryScreen) {
            mc.setScreen(new LoadoutScreen());
        }
        handleWeaponKeys(mc);
        handleSlide(mc);
        ClientSlideState.Slide slide = ClientSlideState.of(mc.player.getUUID());
        float targetTilt = slide.active() ? (float) (double) RivalsCraftConfig.CLIENT.slideTilt.get() : 0f;
        float targetFov = slide.active() ? (float) (double) RivalsCraftConfig.CLIENT.slideFovBoost.get() : 0f;
        tilt = Mth.lerp(0.22f, tilt, targetTilt * (1f - Math.abs(slide.progress() - 0.4f)));
        fovBonus = Mth.lerp(0.18f, fovBonus, targetFov);
        if (mc.player.getInventory().selected != lastSlot) {
            if (mc.player.getInventory().selected > 3) {
                mc.player.getInventory().selected = lastSlot;
            } else {
                lastSlot = mc.player.getInventory().selected;
                NetworkHandler.sendToServer(new SelectSlotPacket(lastSlot));
            }
        }
    }

    private static void handleWeaponKeys(Minecraft mc) {
        if (ModKeyMappings.SLOT_PRIMARY != null && ModKeyMappings.SLOT_PRIMARY.consumeClick()) {
            select(mc, 0);
        }
        if (ModKeyMappings.SLOT_SECONDARY != null && ModKeyMappings.SLOT_SECONDARY.consumeClick()) {
            select(mc, 1);
        }
        if (ModKeyMappings.SLOT_MELEE != null && ModKeyMappings.SLOT_MELEE.consumeClick()) {
            select(mc, 2);
        }
        if (ModKeyMappings.SLOT_UTILITY != null && ModKeyMappings.SLOT_UTILITY.consumeClick()) {
            select(mc, 3);
        }
        if (ModKeyMappings.RELOAD != null && ModKeyMappings.RELOAD.consumeClick()) {
            NetworkHandler.sendToServer(new ReloadPacket());
        }
        if (ModKeyMappings.LOADOUT != null && ModKeyMappings.LOADOUT.consumeClick()) {
            mc.setScreen(new LoadoutScreen());
        }
    }

    private static void select(Minecraft mc, int slot) {
        mc.player.getInventory().selected = slot;
        lastSlot = slot;
        NetworkHandler.sendToServer(new SelectSlotPacket(slot));
    }

    private static void handleSlide(Minecraft mc) {
        boolean down = (ModKeyMappings.SLIDE != null && ModKeyMappings.SLIDE.isDown())
                || (ModKeyMappings.SLIDE_ALT != null && ModKeyMappings.SLIDE_ALT.isDown())
                || mc.options.keyShift.isDown();
        if (down && !slideHeld) {
            Vec3 wish = wishDir(mc);
            NetworkHandler.sendToServer(new SlideStartPacket((float) wish.x, (float) wish.z));
        }
        slideHeld = down;
    }

    private static Vec3 wishDir(Minecraft mc) {
        float fwd = 0;
        float strafe = 0;
        if (mc.options.keyUp.isDown()) {
            fwd += 1;
        }
        if (mc.options.keyDown.isDown()) {
            fwd -= 1;
        }
        if (mc.options.keyLeft.isDown()) {
            strafe += 1;
        }
        if (mc.options.keyRight.isDown()) {
            strafe -= 1;
        }
        float yaw = mc.player.getYRot() * ((float) Math.PI / 180f);
        double x = -Math.sin(yaw) * fwd + Math.cos(yaw) * strafe;
        double z = Math.cos(yaw) * fwd + Math.sin(yaw) * strafe;
        Vec3 v = new Vec3(x, 0, z);
        if (v.lengthSqr() < 1.0E-4) {
            v = new Vec3(mc.player.getLookAngle().x, 0, mc.player.getLookAngle().z);
        }
        return v.normalize();
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        if (ClientMatchState.inMatch()) {
            event.getInput().shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (!ClientMatchState.inMatch()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        event.setCanceled(true);
        int next = lastSlot + (event.getScrollDelta() < 0 ? 1 : -1);
        if (next < 0) {
            next = 3;
        }
        if (next > 3) {
            next = 0;
        }
        select(mc, next);
    }

    @SubscribeEvent
    public static void overlay(RenderGuiOverlayEvent.Pre event) {
        if (!ClientMatchState.inMatch() || !RivalsCraftConfig.CLIENT.hideVanillaHotbar.get()) {
            return;
        }
        if (event.getOverlay() == VanillaGuiOverlay.HOTBAR.type()
                || event.getOverlay() == VanillaGuiOverlay.ITEM_NAME.type()
                || event.getOverlay() == VanillaGuiOverlay.EXPERIENCE_BAR.type()
                || event.getOverlay() == VanillaGuiOverlay.CROSSHAIR.type()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void gui(RenderGuiEvent.Post event) {
        FpsHud.render(event.getGuiGraphics(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if (Math.abs(tilt) > 0.01f) {
            event.setRoll(event.getRoll() + tilt);
        }
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        if (Math.abs(fovBonus) > 0.01f) {
            event.setFOV(event.getFOV() + fovBonus);
        }
    }

    @Mod.EventBusSubscriber(modid = RivalsCraft.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            ModKeyMappings.register(event);
        }
    }
}
