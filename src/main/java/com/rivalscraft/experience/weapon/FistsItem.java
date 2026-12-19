package com.rivalscraft.experience.weapon;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FistsItem extends Item {
    public FistsItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 8;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        player.swing(hand, true);
        if (!level.isClientSide) {
            strike(player);
            player.getCooldowns().addCooldown(this, RivalsCraftConfig.COMMON.fistsCooldownTicks.get());
        }
        return InteractionResultHolder.consume(stack);
    }

    public static void strike(Player player) {
        Level level = player.level();
        double range = RivalsCraftConfig.COMMON.fistsRange.get();
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(range));
        AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(0.6);
        LivingEntity hit = null;
        double best = range * range;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, search, e -> e != player && e.isAlive() && !e.isSpectator())) {
            AABB box = entity.getBoundingBox().inflate(0.25);
            var clip = box.clip(start, end);
            if (clip.isPresent()) {
                double dist = start.distanceToSqr(clip.get());
                if (dist < best) {
                    best = dist;
                    hit = entity;
                }
            } else if (box.contains(start) && start.distanceToSqr(entity.position()) < best) {
                best = start.distanceToSqr(entity.position());
                hit = entity;
            }
        }
        float volume = volume();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.PUNCH.get(), SoundSource.PLAYERS, volume, 0.9f + player.getRandom().nextFloat() * 0.2f);
        if (hit != null) {
            hit.hurt(player.damageSources().playerAttack(player), RivalsCraftConfig.COMMON.fistsDamage.get().floatValue());
            Vec3 kb = look.multiply(0.35, 0.0, 0.35).add(0, 0.12, 0);
            hit.push(kb.x, kb.y, kb.z);
            if (level instanceof ServerLevel server) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, hit.getX(), hit.getY() + hit.getBbHeight() * 0.6, hit.getZ(), 8, 0.2, 0.2, 0.2, 0.05);
            }
        }
    }

    private static float volume() {
        return com.rivalscraft.experience.config.RivalsCraftConfig.CLIENT != null
                ? 0.85f
                : 0.85f;
    }
}
