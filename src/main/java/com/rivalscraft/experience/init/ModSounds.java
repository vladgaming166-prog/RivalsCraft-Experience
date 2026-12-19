package com.rivalscraft.experience.init;

import com.rivalscraft.experience.RivalsCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, RivalsCraft.MOD_ID);

    public static final RegistryObject<SoundEvent> ASSAULT_SHOOT = event("gun.assault.shoot");
    public static final RegistryObject<SoundEvent> ASSAULT_RELOAD = event("gun.assault.reload");
    public static final RegistryObject<SoundEvent> ASSAULT_DRAW = event("gun.assault.draw");
    public static final RegistryObject<SoundEvent> SNIPER_SHOOT = event("gun.sniper.shoot");
    public static final RegistryObject<SoundEvent> SNIPER_RELOAD = event("gun.sniper.reload");
    public static final RegistryObject<SoundEvent> SNIPER_DRAW = event("gun.sniper.draw");
    public static final RegistryObject<SoundEvent> HANDGUN_SHOOT = event("gun.handgun.shoot");
    public static final RegistryObject<SoundEvent> HANDGUN_RELOAD = event("gun.handgun.reload");
    public static final RegistryObject<SoundEvent> HANDGUN_DRAW = event("gun.handgun.draw");
    public static final RegistryObject<SoundEvent> SLIDE = event("slide");
    public static final RegistryObject<SoundEvent> PUNCH = event("punch");
    public static final RegistryObject<SoundEvent> GRENADE_THROW = event("grenade.throw");
    public static final RegistryObject<SoundEvent> GRENADE_EXPLODE = event("grenade.explode");
    public static final RegistryObject<SoundEvent> UI_CLICK = event("ui.click");
    public static final RegistryObject<SoundEvent> UI_SCORE = event("ui.score");
    public static final RegistryObject<SoundEvent> UI_WIN = event("ui.win");
    public static final RegistryObject<SoundEvent> UI_LOSE = event("ui.lose");
    public static final RegistryObject<SoundEvent> UI_COUNTDOWN = event("ui.countdown");

    private static RegistryObject<SoundEvent> event(String name) {
        ResourceLocation id = RivalsCraft.id(name);
        return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    private ModSounds() {
    }
}
