package com.rivalscraft.experience.init;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.weapon.FallbackGunItem;
import com.rivalscraft.experience.weapon.FistsItem;
import com.rivalscraft.experience.weapon.GrenadeItem;
import com.rivalscraft.experience.weapon.WeaponKind;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> REGISTER = DeferredRegister.create(ForgeRegistries.ITEMS, RivalsCraft.MOD_ID);

    public static final RegistryObject<Item> FISTS = REGISTER.register("fists", FistsItem::new);
    public static final RegistryObject<Item> GRENADE = REGISTER.register("grenade", GrenadeItem::new);
    public static final RegistryObject<Item> ASSAULT_RIFLE = REGISTER.register("assault_rifle", () -> new FallbackGunItem(WeaponKind.ASSAULT));
    public static final RegistryObject<Item> SNIPER_RIFLE = REGISTER.register("sniper_rifle", () -> new FallbackGunItem(WeaponKind.SNIPER));
    public static final RegistryObject<Item> HANDGUN = REGISTER.register("handgun", () -> new FallbackGunItem(WeaponKind.HANDGUN));

    private ModItems() {
    }
}
