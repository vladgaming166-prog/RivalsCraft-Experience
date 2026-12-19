package com.rivalscraft.experience.client;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.network.NetworkHandler;
import com.rivalscraft.experience.network.PrimaryChoicePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class LoadoutScreen extends Screen {
    private static final ResourceLocation AR = RivalsCraft.id("textures/gun/hud/assault_rifle.png");
    private static final ResourceLocation SN = RivalsCraft.id("textures/gun/hud/sniper_rifle.png");

    public LoadoutScreen() {
        super(Component.literal("Loadout"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.addRenderableWidget(Button.builder(Component.literal("Assault Rifle"), b -> {
            NetworkHandler.sendToServer(new PrimaryChoicePacket(false));
            this.minecraft.setScreen(null);
        }).bounds(cx - 160, cy + 40, 140, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Sniper Rifle"), b -> {
            NetworkHandler.sendToServer(new PrimaryChoicePacket(true));
            this.minecraft.setScreen(null);
        }).bounds(cx + 20, cy + 40, 140, 20).build());
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gui);
        gui.drawCenteredString(this.font, "PRIMARY WEAPON", this.width / 2, this.height / 2 - 90, 0xE8C45C);
        gui.drawCenteredString(this.font, "Only one primary can be equipped", this.width / 2, this.height / 2 - 76, 0xA0A8B2);
        int cx = this.width / 2;
        int cy = this.height / 2;
        gui.blit(AR, cx - 150, cy - 60, 96, 96, 0, 0, 128, 128, 128, 128);
        gui.blit(SN, cx + 54, cy - 60, 96, 96, 0, 0, 128, 128, 128, 128);
        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
