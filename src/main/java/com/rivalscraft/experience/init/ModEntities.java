package com.rivalscraft.experience.init;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.weapon.GrenadeEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RivalsCraft.MOD_ID);

    public static final RegistryObject<EntityType<GrenadeEntity>> GRENADE = REGISTER.register("grenade",
            () -> EntityType.Builder.<GrenadeEntity>of(GrenadeEntity::new, MobCategory.MISC)
                    .sized(0.28F, 0.28F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("grenade"));

    private ModEntities() {
    }
}
