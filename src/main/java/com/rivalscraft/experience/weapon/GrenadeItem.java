package com.rivalscraft.experience.weapon;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class GrenadeItem extends Item {
    public GrenadeItem() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 10;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        player.swing(hand, true);
        if (!level.isClientSide) {
            GrenadeEntity grenade = new GrenadeEntity(level, player);
            grenade.setItem(stack.copyWithCount(1));
            grenade.setFuse(RivalsCraftConfig.COMMON.grenadeFuseTicks.get());
            grenade.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.35F, 0.4F);
            level.addFreshEntity(grenade);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.GRENADE_THROW.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(this, 16);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
