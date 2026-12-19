package com.rivalscraft.experience.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.rivalscraft.experience.RivalsCraft;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    public static KeyMapping SLIDE;
    public static KeyMapping SLIDE_ALT;
    public static KeyMapping SLOT_PRIMARY;
    public static KeyMapping SLOT_SECONDARY;
    public static KeyMapping SLOT_MELEE;
    public static KeyMapping SLOT_UTILITY;
    public static KeyMapping RELOAD;
    public static KeyMapping LOADOUT;

    private ModKeyMappings() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        SLIDE = mapping("slide", GLFW.GLFW_KEY_LEFT_SHIFT);
        SLIDE_ALT = mapping("slide_alt", GLFW.GLFW_KEY_LEFT_CONTROL);
        SLOT_PRIMARY = mapping("slot_primary", GLFW.GLFW_KEY_1);
        SLOT_SECONDARY = mapping("slot_secondary", GLFW.GLFW_KEY_2);
        SLOT_MELEE = mapping("slot_melee", GLFW.GLFW_KEY_3);
        SLOT_UTILITY = mapping("slot_utility", GLFW.GLFW_KEY_4);
        RELOAD = mapping("reload", GLFW.GLFW_KEY_R);
        LOADOUT = mapping("loadout", GLFW.GLFW_KEY_B);
        event.register(SLIDE);
        event.register(SLIDE_ALT);
        event.register(SLOT_PRIMARY);
        event.register(SLOT_SECONDARY);
        event.register(SLOT_MELEE);
        event.register(SLOT_UTILITY);
        event.register(RELOAD);
        event.register(LOADOUT);
    }

    private static KeyMapping mapping(String name, int key) {
        return new KeyMapping(
                "key.rivalscraft." + name,
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                key,
                "key.categories.rivalscraft"
        );
    }
}
