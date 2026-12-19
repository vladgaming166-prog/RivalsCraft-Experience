package com.rivalscraft.experience.init;

import com.rivalscraft.experience.RivalsCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RivalsCraft.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = REGISTER.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rivalscraft"))
            .icon(() -> new ItemStack(ModItems.HANDGUN.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.ASSAULT_RIFLE.get());
                output.accept(ModItems.SNIPER_RIFLE.get());
                output.accept(ModItems.HANDGUN.get());
                output.accept(ModItems.FISTS.get());
                output.accept(ModItems.GRENADE.get());
            })
            .build());

    private ModCreativeTabs() {
    }
}
