package com.tylermessick.shinobipath.gear;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A wire strung low across a block (GDD: Ninja Wire tripwires). The first creature other than its owner (or the owner's
 * pets) to cross it is snared: rooted and weakened for 3 seconds. Lasts 10 minutes. Punch it to take it down.
 */
public class WireTrap extends Entity {
    static final int LIFE = 20 * 600;
    private static final EntityDataAccessor<Boolean> ALONG_X = SynchedEntityData.defineId(WireTrap.class, EntityDataSerializers.BOOLEAN);
    @Nullable private UUID owner;

    public WireTrap(EntityType<? extends WireTrap> type, Level level) { super(type, level); }

    public static WireTrap place(Level level, Vec3 at, Direction facing, Player owner) {
        WireTrap t = new WireTrap(GearReg.WIRE_TRAP.get(), level);
        t.setPos(at.x, at.y, at.z);
        t.owner = owner.getUUID();
        t.entityData.set(ALONG_X, facing.getAxis() == Direction.Axis.Z);
        return t;
    }

    public boolean alongX() { return entityData.get(ALONG_X); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ALONG_X, true); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > LIFE) { discard(); return; }
        if (tickCount % 2 != 0) return;
        AABB box = alongX() ? new AABB(getX() - 0.5, getY(), getZ() - 0.12, getX() + 0.5, getY() + 0.5, getZ() + 0.12)
                : new AABB(getX() - 0.12, getY(), getZ() - 0.5, getX() + 0.12, getY() + 0.5, getZ() + 0.5);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e.getUUID().equals(owner) || e.isSpectator()) continue;
            if (e instanceof OwnableEntity o && owner != null && owner.equals(o.getOwnerUUID())) continue;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6, false, true, true));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1, false, true, true));
            e.setDeltaMovement(Vec3.ZERO);
            e.hurtMarked = true;
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 1f, 0.8f);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.7f, 1.4f);
            discard();
            return;
        }
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource src, float amount) {
        if (!level().isClientSide && !isRemoved()) {
            if (src.getEntity() instanceof Player p && p.getUUID().equals(owner) && !p.getAbilities().instabuild)
                spawnAtLocation(GearReg.NINJA_WIRE.get());
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 1f, 1f);
            discard();
        }
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        if (t.hasUUID("Owner")) owner = t.getUUID("Owner");
        entityData.set(ALONG_X, t.getBoolean("AlongX"));
        tickCount = t.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        if (owner != null) t.putUUID("Owner", owner);
        t.putBoolean("AlongX", alongX());
        t.putInt("Age", tickCount);
    }
}
