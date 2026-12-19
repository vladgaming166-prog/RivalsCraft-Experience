package com.rivalscraft.experience.weapon;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Fully functional firearm used when TaCZ is not installed. Hitscan, server-authoritative.
 */
public class FallbackGunItem extends Item {
    public static final String TAG_AMMO = "RivalsAmmo";
    public static final String TAG_RELOAD = "RivalsReload";
    public static final String TAG_ADS = "RivalsAds";

    private final WeaponKind kind;

    public FallbackGunItem(WeaponKind kind) {
        super(new Properties().stacksTo(1));
        this.kind = kind;
    }

    public WeaponKind kind() {
        return kind;
    }

    public static int ammo(ItemStack stack) {
        return stack.getOrCreateTag().getInt(TAG_AMMO);
    }

    public static void setAmmo(ItemStack stack, int ammo) {
        stack.getOrCreateTag().putInt(TAG_AMMO, Math.max(0, ammo));
    }

    public void fillMagazine(ItemStack stack) {
        setAmmo(stack, kind.magazineSize());
        stack.getOrCreateTag().putInt(TAG_RELOAD, 0);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind.scoped() ? UseAnim.BOW : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind.scoped()) {
            player.startUsingItem(hand);
            stack.getOrCreateTag().putBoolean(TAG_ADS, true);
        }
        if (!level.isClientSide) {
            tryFire(player, stack);
        }
        return kind.scoped() ? InteractionResultHolder.consume(stack) : InteractionResultHolder.pass(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        if (kind == WeaponKind.ASSAULT) {
            tryFire(player, stack);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        stack.getOrCreateTag().putBoolean(TAG_ADS, false);
    }

    public void tryFire(Player player, ItemStack stack) {
        if (player.getCooldowns().isOnCooldown(this)) {
            return;
        }
        CompoundTag tag = stack.getOrCreateTag();
        if (tag.getInt(TAG_RELOAD) > 0) {
            return;
        }
        if (ammo(stack) <= 0) {
            startReload(player, stack);
            return;
        }
        setAmmo(stack, ammo(stack) - 1);
        player.getCooldowns().addCooldown(this, kind.fireDelayTicks());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), kind.shootSound().get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        hitscan(player, stack);
        if (ammo(stack) <= 0) {
            startReload(player, stack);
        }
    }

    public void startReload(Player player, ItemStack stack) {
        if (ammo(stack) >= kind.magazineSize()) {
            return;
        }
        stack.getOrCreateTag().putInt(TAG_RELOAD, kind.reloadTicks());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), kind.reloadSound().get(), SoundSource.PLAYERS, 0.7f, 1.0f);
        player.getCooldowns().addCooldown(this, kind.reloadTicks());
    }

    public static void tickReload(ItemStack stack) {
        if (!(stack.getItem() instanceof FallbackGunItem gun)) {
            return;
        }
        int reload = stack.getOrCreateTag().getInt(TAG_RELOAD);
        if (reload > 0) {
            reload--;
            stack.getOrCreateTag().putInt(TAG_RELOAD, reload);
            if (reload == 0) {
                gun.fillMagazine(stack);
            }
        }
    }

    private void hitscan(Player player, ItemStack stack) {
        Level level = player.level();
        double range = kind == WeaponKind.SNIPER ? 140 : kind == WeaponKind.ASSAULT ? 90 : 48;
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(range));
        HitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 clipEnd = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        AABB box = player.getBoundingBox().expandTowards(clipEnd.subtract(start)).inflate(0.4);
        LivingEntity target = null;
        double best = start.distanceToSqr(clipEnd);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isSpectator())) {
            var opt = entity.getBoundingBox().inflate(0.2).clip(start, clipEnd);
            if (opt.isPresent()) {
                double d = start.distanceToSqr(opt.get());
                if (d < best) {
                    best = d;
                    target = entity;
                }
            }
        }
        if (target != null) {
            float dmg = kind.damage();
            boolean head = target.getEyePosition().distanceToSqr(start.add(look.scale(Math.sqrt(best)))) < 0.45;
            if (head) {
                dmg *= kind == WeaponKind.SNIPER ? 2.0f : 1.5f;
            }
            target.hurt(player.damageSources().playerAttack(player), dmg);
            if (level instanceof ServerLevel server) {
                Vec3 p = start.add(look.scale(Math.sqrt(best)));
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, p.x, p.y, p.z, 4, 0.05, 0.05, 0.05, 0.01);
            }
        }
        if (player instanceof ServerPlayer serverPlayer) {
            com.rivalscraft.experience.network.NetworkHandler.recoil(serverPlayer, kind == WeaponKind.SNIPER ? 2.4f : kind == WeaponKind.HANDGUN ? 0.9f : 0.55f);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(ammo(stack) + " / " + kind.magazineSize()));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * ammo(stack) / (float) Math.max(1, kind.magazineSize()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE8C45C;
    }
}
