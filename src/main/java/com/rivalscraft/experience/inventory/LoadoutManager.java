package com.rivalscraft.experience.inventory;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModItems;
import com.rivalscraft.experience.network.LoadoutStatusPacket;
import com.rivalscraft.experience.network.NetworkHandler;
import com.rivalscraft.experience.weapon.FallbackGunItem;
import com.rivalscraft.experience.weapon.TaczBridge;
import com.rivalscraft.experience.weapon.WeaponKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.network.PacketDistributor;

public final class LoadoutManager {
    private LoadoutManager() {
    }

    public static PrimaryChoice primaryOf(ServerPlayer player) {
        String raw = player.getPersistentData().getString(RivalsCraft.PRIMARY_CHOICE_KEY);
        return PrimaryChoice.from(raw);
    }

    public static void setPrimary(ServerPlayer player, PrimaryChoice choice) {
        player.getPersistentData().putString(RivalsCraft.PRIMARY_CHOICE_KEY, choice.name().toLowerCase());
        if (isInMatch(player)) {
            applyLoadout(player, false);
        }
    }

    public static boolean isInMatch(ServerPlayer player) {
        return player.getPersistentData().getBoolean(RivalsCraft.IN_MATCH_KEY);
    }

    public static void stashAndEnter(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(RivalsCraft.IN_MATCH_KEY)) {
            return;
        }
        ListTag inv = new ListTag();
        player.getInventory().save(inv);
        data.put(RivalsCraft.SAVED_INVENTORY_KEY, inv);
        data.putInt(RivalsCraft.SAVED_SLOT_KEY, player.getInventory().selected);
        data.putString(RivalsCraft.SAVED_GAMEMODE_KEY, player.gameMode.getGameModeForPlayer().getName());
        data.putBoolean(RivalsCraft.IN_MATCH_KEY, true);
        player.getInventory().clearContent();
        if (RivalsCraftConfig.COMMON.adventureDuringMatch.get()) {
            player.setGameMode(GameType.ADVENTURE);
        }
        applyLoadout(player, true);
        player.inventoryMenu.broadcastChanges();
        NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LoadoutStatusPacket(true));
    }

    public static void restoreAndLeave(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.getBoolean(RivalsCraft.IN_MATCH_KEY)) {
            return;
        }
        player.getInventory().clearContent();
        if (data.contains(RivalsCraft.SAVED_INVENTORY_KEY)) {
            ListTag inv = data.getList(RivalsCraft.SAVED_INVENTORY_KEY, 10);
            player.getInventory().load(inv);
        }
        player.getInventory().selected = data.getInt(RivalsCraft.SAVED_SLOT_KEY);
        String mode = data.getString(RivalsCraft.SAVED_GAMEMODE_KEY);
        if (!mode.isEmpty()) {
            GameType type = GameType.byName(mode, player.gameMode.getGameModeForPlayer());
            player.setGameMode(type);
        }
        data.remove(RivalsCraft.SAVED_INVENTORY_KEY);
        data.remove(RivalsCraft.SAVED_SLOT_KEY);
        data.remove(RivalsCraft.SAVED_GAMEMODE_KEY);
        data.putBoolean(RivalsCraft.IN_MATCH_KEY, false);
        player.getAbilities().mayfly = player.isCreative();
        player.onUpdateAbilities();
        player.inventoryMenu.broadcastChanges();
        NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LoadoutStatusPacket(false));
    }

    public static void applyLoadout(ServerPlayer player, boolean resetSelection) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            inv.setItem(i, ItemStack.EMPTY);
        }
        PrimaryChoice primary = primaryOf(player);
        inv.setItem(RivalsCraft.HOTBAR_PRIMARY, createPrimary(primary));
        inv.setItem(RivalsCraft.HOTBAR_SECONDARY, createSecondary());
        inv.setItem(RivalsCraft.HOTBAR_MELEE, new ItemStack(ModItems.FISTS.get()));
        ItemStack grenades = new ItemStack(ModItems.GRENADE.get(), RivalsCraftConfig.COMMON.grenadeCount.get());
        inv.setItem(RivalsCraft.HOTBAR_UTILITY, grenades);
        if (TaczBridge.isLoaded()) {
            inv.setItem(9, TaczBridge.createAmmo(primary.kind(), 64));
            inv.setItem(10, TaczBridge.createAmmo(WeaponKind.HANDGUN, 64));
            if (primary == PrimaryChoice.SNIPER) {
                inv.setItem(11, TaczBridge.createAmmo(WeaponKind.SNIPER, 32));
            }
        }
        if (resetSelection) {
            inv.selected = RivalsCraft.HOTBAR_PRIMARY;
        } else if (inv.selected > RivalsCraft.HOTBAR_UTILITY) {
            inv.selected = RivalsCraft.HOTBAR_PRIMARY;
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    public static ItemStack createPrimary(PrimaryChoice choice) {
        WeaponKind kind = choice.kind();
        if (TaczBridge.isLoaded()) {
            ItemStack tacz = TaczBridge.createGun(kind);
            if (!tacz.isEmpty()) {
                return tacz;
            }
        }
        ItemStack fallback = new ItemStack(choice == PrimaryChoice.SNIPER ? ModItems.SNIPER_RIFLE.get() : ModItems.ASSAULT_RIFLE.get());
        if (fallback.getItem() instanceof FallbackGunItem gun) {
            gun.fillMagazine(fallback);
        }
        return fallback;
    }

    public static ItemStack createSecondary() {
        if (TaczBridge.isLoaded()) {
            ItemStack tacz = TaczBridge.createGun(WeaponKind.HANDGUN);
            if (!tacz.isEmpty()) {
                return tacz;
            }
        }
        ItemStack fallback = new ItemStack(ModItems.HANDGUN.get());
        if (fallback.getItem() instanceof FallbackGunItem gun) {
            gun.fillMagazine(fallback);
        }
        return fallback;
    }

    public static void enforce(ServerPlayer player) {
        if (!isInMatch(player)) {
            return;
        }
        Inventory inv = player.getInventory();
        if (inv.selected < 0 || inv.selected > RivalsCraft.HOTBAR_UTILITY) {
            inv.selected = RivalsCraft.HOTBAR_PRIMARY;
        }
        // Keep extra hotbar slots empty so only four weapons are usable.
        for (int i = 4; i <= 8; i++) {
            if (!inv.getItem(i).isEmpty()) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (inv.getItem(RivalsCraft.HOTBAR_MELEE).isEmpty()) {
            inv.setItem(RivalsCraft.HOTBAR_MELEE, new ItemStack(ModItems.FISTS.get()));
        }
        if (inv.getItem(RivalsCraft.HOTBAR_PRIMARY).isEmpty()) {
            inv.setItem(RivalsCraft.HOTBAR_PRIMARY, createPrimary(primaryOf(player)));
        }
        if (inv.getItem(RivalsCraft.HOTBAR_SECONDARY).isEmpty()) {
            inv.setItem(RivalsCraft.HOTBAR_SECONDARY, createSecondary());
        }
        ItemStack main = inv.getSelected();
        if (main.getItem() instanceof FallbackGunItem) {
            FallbackGunItem.tickReload(main);
        }
    }

    public static void selectSlot(ServerPlayer player, int slot) {
        if (!isInMatch(player)) {
            return;
        }
        if (slot < 0 || slot > RivalsCraft.HOTBAR_UTILITY) {
            return;
        }
        player.getInventory().selected = slot;
        player.inventoryMenu.broadcastChanges();
    }

    public static int ammoInHand(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof FallbackGunItem) {
            return FallbackGunItem.ammo(stack);
        }
        if (TaczBridge.isTaczGun(stack)) {
            return TaczBridge.ammoCount(stack);
        }
        if (stack.is(ModItems.GRENADE.get())) {
            return stack.getCount();
        }
        return -1;
    }

    public static int magazineInHand(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof FallbackGunItem gun) {
            return gun.kind().magazineSize();
        }
        if (TaczBridge.isTaczGun(stack)) {
            WeaponKind kind = WeaponKind.fromGunId(TaczBridge.gunId(stack));
            return kind.magazineSize();
        }
        return 0;
    }
}
