package com.rivalscraft.experience.event;

import com.rivalscraft.experience.RivalsCraft;
import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.inventory.LoadoutManager;
import com.rivalscraft.experience.match.MatchManager;
import com.rivalscraft.experience.match.MatchPhase;
import com.rivalscraft.experience.match.MatchState;
import com.rivalscraft.experience.movement.SlideHandler;
import com.rivalscraft.experience.weapon.FallbackGunItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = RivalsCraft.MOD_ID)
public final class GameEvents {
    private GameEvents() {
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        com.rivalscraft.experience.match.MatchCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            MatchManager.tick(server);
        }
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        SlideHandler.tick(player);
        if (player instanceof ServerPlayer server) {
            LoadoutManager.enforce(server);
            ItemStack held = server.getMainHandItem();
            if (held.getItem() instanceof FallbackGunItem && server.isUsingItem() && ((FallbackGunItem) held.getItem()).kind() == com.rivalscraft.experience.weapon.WeaponKind.ASSAULT) {
                ((FallbackGunItem) held.getItem()).tryFire(server, held);
            }
        }
    }

    @SubscribeEvent
    public static void lethal(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead)) {
            return;
        }
        MatchState state = MatchManager.get(dead.level());
        if (!state.active || state.phase != MatchPhase.LIVE || !state.isParticipant(dead.getUUID())) {
            return;
        }
        if (dead.getHealth() - event.getAmount() > 0) {
            return;
        }
        event.setCanceled(true);
        dead.setHealth(dead.getMaxHealth());
        dead.invulnerableTime = 60;
        dead.removeAllEffects();
        LivingEntity src = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
        ServerPlayer killer = src instanceof ServerPlayer p ? p : null;
        MatchManager.onPlayerDeath(dead, killer);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MatchManager.handleDisconnect(player);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer now && event.getOriginal() instanceof ServerPlayer old) {
            now.getPersistentData().merge(old.getPersistentData());
        }
    }

    @SubscribeEvent
    public static void pickup(EntityItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LoadoutManager.isInMatch(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && LoadoutManager.isInMatch(player) && RivalsCraftConfig.COMMON.preventBlockBreakInMatch.get()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LoadoutManager.isInMatch(player) && RivalsCraftConfig.COMMON.preventBlockBreakInMatch.get()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void explode(ExplosionEvent.Detonate event) {
        MatchState state = MatchManager.get(event.getLevel());
        if (state.active && (state.phase == MatchPhase.LIVE || state.phase == MatchPhase.COUNTDOWN || state.phase == MatchPhase.ROUND_END)) {
            event.getAffectedBlocks().clear();
        }
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && LoadoutManager.isInMatch(player) && RivalsCraftConfig.COMMON.preventBlockBreakInMatch.get()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MatchState state = MatchManager.get(player.level());
            if (state.active && state.phase == MatchPhase.COUNTDOWN && state.isParticipant(player.getUUID())) {
                event.setCanceled(true);
            }
        }
    }
}
