package com.rivalscraft.experience;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModCreativeTabs;
import com.rivalscraft.experience.init.ModEntities;
import com.rivalscraft.experience.init.ModItems;
import com.rivalscraft.experience.init.ModSounds;
import com.rivalscraft.experience.integration.GunPackInstaller;
import com.rivalscraft.experience.network.NetworkHandler;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(RivalsCraft.MOD_ID)
public class RivalsCraftExperience {
    public static final Logger LOGGER = LoggerFactory.getLogger("RivalsCraft");

    public RivalsCraftExperience() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.REGISTER.register(bus);
        ModEntities.REGISTER.register(bus);
        ModSounds.REGISTER.register(bus);
        ModCreativeTabs.REGISTER.register(bus);
        bus.addListener(this::setup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RivalsCraftConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, RivalsCraftConfig.CLIENT_SPEC);
        LOGGER.info("RivalsCraft Experience initializing for Minecraft 1.20.1 / Forge 47 (NeoForge 1.20.1 compatible).");
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            NetworkHandler.register();
            GunPackInstaller.install();
            GunPackInstaller.logTacz();
        });
    }
}
