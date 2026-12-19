package com.rivalscraft.experience.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.client.ClientMatchState;
import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModItems;
import com.rivalscraft.experience.match.MatchPhase;
import com.rivalscraft.experience.weapon.FallbackGunItem;
import com.rivalscraft.experience.weapon.TaczBridge;
import com.rivalscraft.experience.weapon.WeaponKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class FpsHud {
    private static final ResourceLocation SCOREBOARD = RivalsCraft.id("textures/hud/scoreboard.png");
    private static final ResourceLocation CHIP = RivalsCraft.id("textures/hud/score_chip.png");
    private static final ResourceLocation FRAME = RivalsCraft.id("textures/hud/head_frame.png");
    private static final ResourceLocation SLOT = RivalsCraft.id("textures/hud/slot.png");
    private static final ResourceLocation SLOT_SEL = RivalsCraft.id("textures/hud/slot_selected.png");
    private static final ResourceLocation AMMO = RivalsCraft.id("textures/hud/ammo.png");
    private static final ResourceLocation VICTORY = RivalsCraft.id("textures/hud/victory.png");
    private static final ResourceLocation DEFEAT = RivalsCraft.id("textures/hud/defeat.png");
    private static final ResourceLocation COUNTDOWN = RivalsCraft.id("textures/hud/countdown.png");
    private static final ResourceLocation CROSSHAIR = RivalsCraft.id("textures/hud/crosshair.png");

    private static final ResourceLocation[] ICONS = {
            RivalsCraft.id("textures/gun/hud/assault_rifle.png"),
            RivalsCraft.id("textures/gun/hud/sniper_rifle.png"),
            RivalsCraft.id("textures/gun/hud/handgun.png"),
            RivalsCraft.id("textures/gun/hud/fists.png"),
            RivalsCraft.id("textures/gun/hud/grenade.png")
    };

    private FpsHud() {
    }

    public static void render(GuiGraphics gui, float partialTick) {
        if (!RivalsCraftConfig.CLIENT.hudVisible.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        if (ClientMatchState.inMatch()) {
            if (ClientMatchState.scoredMatch()) {
                renderScoreboard(gui, mc, sw);
                renderCountdown(gui, mc, sw, sh);
                renderResult(gui, mc, sw, sh);
            }
            renderHotbar(gui, mc, sw, sh);
            renderAmmo(gui, mc, sw, sh);
            renderCrosshair(gui, sw, sh);
        }
    }

    private static void renderScoreboard(GuiGraphics gui, Minecraft mc, int sw) {
        int center = sw / 2;
        int top = 6;
        int chipW = 86;
        int chipH = 28;
        int gap = 18;
        int leftX = center - gap - chipW;
        int rightX = center + gap;
        RenderSystem.enableBlend();
        blit(gui, CHIP, leftX, top, chipW, chipH);
        blit(gui, CHIP, rightX, top, chipW, chipH);

        drawHead(gui, mc, ClientMatchState.playerA, leftX + 6, top + 4, 20);
        drawHead(gui, mc, ClientMatchState.playerB, rightX + chipW - 26, top + 4, 20);

        float scaleA = 1f + ClientMatchState.punchA * 0.35f;
        float scaleB = 1f + ClientMatchState.punchB * 0.35f;
        drawScore(gui, mc, leftX + 48, top + 8, Math.round(ClientMatchState.displayScoreA), scaleA);
        drawScore(gui, mc, rightX + 22, top + 8, Math.round(ClientMatchState.displayScoreB), scaleB);

        String sep = "—";
        int sepW = mc.font.width(sep);
        gui.drawString(mc.font, sep, center - sepW / 2, top + 10, 0xFFD8DEE6, false);
    }

    private static void drawScore(GuiGraphics gui, Minecraft mc, int x, int y, int score, float scale) {
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(scale, scale, 1f);
        String text = Integer.toString(Mth.clamp(score, 0, ClientMatchState.scoreLimit));
        gui.drawString(mc.font, text, 0, 0, 0xFFF5F7FA, false);
        gui.pose().popPose();
    }

    private static void drawHead(GuiGraphics gui, Minecraft mc, UUID uuid, int x, int y, int size) {
        blit(gui, FRAME, x - 2, y - 2, size + 4, size + 4);
        ResourceLocation skin = DefaultPlayerSkin.getDefaultSkin(uuid);
        if (mc.level != null) {
            Player p = mc.level.getPlayerByUUID(uuid);
            if (p instanceof AbstractClientPlayer acp) {
                skin = acp.getSkinTextureLocation();
            }
        }
        gui.blit(skin, x, y, size, size, 8.0F, 8.0F, 8, 8, 64, 64);
        gui.blit(skin, x, y, size, size, 40.0F, 8.0F, 8, 8, 64, 64);
    }

    private static void renderHotbar(GuiGraphics gui, Minecraft mc, int sw, int sh) {
        int selected = mc.player.getInventory().selected;
        int slot = 40;
        int total = slot * 4 + 6 * 3;
        int x0 = sw / 2 - total / 2;
        int y = sh - 48;
        String[] labels = {"PRIMARY", "SECONDARY", "MELEE", "UTILITY"};
        for (int i = 0; i < 4; i++) {
            int x = x0 + i * (slot + 6);
            boolean sel = selected == i;
            blit(gui, sel ? SLOT_SEL : SLOT, x, y, slot, slot);
            ResourceLocation icon = iconForSlot(mc, i);
            gui.blit(icon, x + 4, y + 4, 32, 32, 0, 0, 128, 128, 128, 128);
            int color = sel ? 0xFFE8C45C : 0xFFA0A8B2;
            String label = labels[i];
            int lw = mc.font.width(label);
            gui.drawString(mc.font, label, x + (slot - lw) / 2, y - 10, color, false);
        }
    }

    private static ResourceLocation iconForSlot(Minecraft mc, int slot) {
        ItemStack stack = mc.player.getInventory().getItem(slot);
        if (slot == 0) {
            if (TaczBridge.isTaczGun(stack) && TaczBridge.gunId(stack).contains("sniper")) {
                return ICONS[1];
            }
            if (stack.is(ModItems.SNIPER_RIFLE.get())) {
                return ICONS[1];
            }
            return ICONS[0];
        }
        if (slot == 1) {
            return ICONS[2];
        }
        if (slot == 2) {
            return ICONS[3];
        }
        return ICONS[4];
    }

    private static void renderAmmo(GuiGraphics gui, Minecraft mc, int sw, int sh) {
        ItemStack stack = mc.player.getMainHandItem();
        String text;
        if (stack.getItem() instanceof FallbackGunItem gun) {
            text = FallbackGunItem.ammo(stack) + " / " + gun.kind().magazineSize();
        } else if (TaczBridge.isTaczGun(stack)) {
            WeaponKind kind = WeaponKind.fromGunId(TaczBridge.gunId(stack));
            text = TaczBridge.ammoCount(stack) + " / " + kind.magazineSize();
        } else if (stack.is(ModItems.GRENADE.get())) {
            text = "GRENADES  " + stack.getCount();
        } else if (stack.is(ModItems.FISTS.get())) {
            text = "MELEE";
        } else {
            return;
        }
        int w = 120;
        int x = sw / 2 - w / 2;
        int y = sh - 72;
        blit(gui, AMMO, x, y, w, 18);
        int tw = mc.font.width(text);
        gui.drawString(mc.font, text, sw / 2 - tw / 2, y + 5, 0xFFF5F7FA, false);
    }

    private static void renderCountdown(GuiGraphics gui, Minecraft mc, int sw, int sh) {
        if (ClientMatchState.phase != MatchPhase.COUNTDOWN) {
            return;
        }
        int n = ClientMatchState.countdownNumber();
        String text = n <= 0 ? Component.translatable("rivalscraft.hud.fight").getString() : Integer.toString(n);
        float pulse = 1.15f + 0.15f * Mth.sin((mc.level != null ? mc.level.getGameTime() : 0) * 0.4f);
        int y = sh / 3;
        gui.pose().pushPose();
        gui.pose().translate(sw / 2.0, y, 0);
        gui.pose().scale(pulse, pulse, 1f);
        int tw = mc.font.width(text);
        gui.drawString(mc.font, text, -tw / 2, -4, 0xFFE8C45C, false);
        gui.pose().popPose();
        String round = Component.translatable("rivalscraft.hud.round").getString() + " " + ClientMatchState.round;
        gui.drawString(mc.font, round, sw / 2 - mc.font.width(round) / 2, y + 18, 0xFFD8DEE6, false);
    }

    private static void renderResult(GuiGraphics gui, Minecraft mc, int sw, int sh) {
        if (ClientMatchState.resultAlpha < 0.02f) {
            return;
        }
        boolean win = mc.player != null && mc.player.getUUID().equals(ClientMatchState.winner);
        ResourceLocation tex = win ? VICTORY : DEFEAT;
        int alpha = Mth.clamp((int) (ClientMatchState.resultAlpha * 255), 0, 255);
        RenderSystem.setShaderColor(1f, 1f, 1f, ClientMatchState.resultAlpha);
        blit(gui, tex, sw / 2 - 128, sh / 2 - 40, 256, 64);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        String sub = ClientMatchState.scoreA + "  —  " + ClientMatchState.scoreB;
        gui.drawString(mc.font, sub, sw / 2 - mc.font.width(sub) / 2, sh / 2 + 28, 0x00FFFFFF | (alpha << 24), false);
    }

    private static void renderCrosshair(GuiGraphics gui, int sw, int sh) {
        blit(gui, CROSSHAIR, sw / 2 - 8, sh / 2 - 8, 16, 16);
    }

    private static void blit(GuiGraphics gui, ResourceLocation tex, int x, int y, int w, int h) {
        gui.blit(tex, x, y, 0, 0, w, h, w, h);
    }
}
