package com.rivalscraft.experience.weapon;

import com.rivalscraft.experience.config.RivalsCraftConfig;
import com.rivalscraft.experience.init.ModEntities;
import com.rivalscraft.experience.init.ModItems;
import com.rivalscraft.experience.init.ModSounds;
import com.rivalscraft.experience.match.MatchManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class GrenadeEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(GrenadeEntity.class, EntityDataSerializers.INT);
    private int fuse = 40;

    public GrenadeEntity(EntityType<? extends GrenadeEntity> type, Level level) {
        super(type, level);
    }

    public GrenadeEntity(Level level, LivingEntity thrower) {
        super(ModEntities.GRENADE.get(), thrower, level);
        this.fuse = RivalsCraftConfig.COMMON.grenadeFuseTicks.get();
    }

    public void setFuse(int fuse) {
        this.fuse = fuse;
        if (this.entityData != null) {
            this.entityData.set(FUSE, fuse);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FUSE, this.fuse);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.GRENADE.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        Vec3 motion = this.getDeltaMovement();
        if (result.getType() == HitResult.Type.BLOCK) {
            this.setDeltaMovement(motion.x * 0.35, Math.abs(motion.y) * 0.25, motion.z * 0.35);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.15, this.getZ(), 0, 0.01, 0);
            return;
        }
        this.fuse--;
        this.entityData.set(FUSE, this.fuse);
        if (this.fuse <= 0) {
            explode();
        }
    }

    private void explode() {
        if (this.level().isClientSide) {
            return;
        }
        float radius = RivalsCraftConfig.COMMON.grenadeRadius.get().floatValue();
        boolean inMatch = this.getOwner() instanceof LivingEntity living && MatchManager.get(this.level()).isParticipant(living.getUUID());
        boolean breakBlocks = !inMatch && RivalsCraftConfig.COMMON.grenadeBreakBlocks.get();
        this.level().explode(
                this,
                this.getX(),
                this.getY(),
                this.getZ(),
                radius,
                false,
                breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE
        );
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.GRENADE_EXPLODE.get(), SoundSource.BLOCKS, 1.1f, 0.9f);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 24, 0.6, 0.4, 0.6, 0.04);
        }
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fuse", this.fuse);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.fuse = tag.getInt("Fuse");
    }
}
