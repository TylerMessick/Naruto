package com.tylermessick.shinobipath.gear;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The grappling end of Ninja Wire (GDD: Ninja Wire). Flies out, bites into the first block it reaches, then reels its
 * thrower in. The pull ends when you arrive, after 3 seconds, or when you use the wire again.
 */
public class WireHook extends Projectile {
    static final double REACH = 30;
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(WireHook.class, EntityDataSerializers.BOOLEAN);
    private int pullT;

    public WireHook(EntityType<? extends WireHook> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public WireHook(Level level, Player owner) {
        this(GearReg.WIRE_HOOK.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.2, owner.getZ());
        setDeltaMovement(owner.getLookAngle().scale(2.6));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(STUCK, false); }

    public boolean stuck() { return entityData.get(STUCK); }

    @Override
    public void tick() {
        super.tick();
        Entity owner = getOwner();
        if (!(owner instanceof Player p) || !p.isAlive() || p.distanceTo(this) > REACH + 6) { if (!level().isClientSide) discard(); return; }
        if (!stuck()) {
            Vec3 from = position(), to = from.add(getDeltaMovement());
            HitResult hr = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hr.getType() == HitResult.Type.BLOCK) {
                Vec3 at = hr.getLocation();
                setPos(at.x, at.y, at.z);
                setDeltaMovement(Vec3.ZERO);
                if (!level().isClientSide) {
                    entityData.set(STUCK, true);
                    level().playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.9f, 1.3f);
                }
                return;
            }
            setPos(to.x, to.y, to.z);
            if (!level().isClientSide && p.distanceTo(this) > REACH) discard();
            return;
        }
        // reel in: the thrower is pulled along the wire, a little upward so ledges clear
        if (!level().isClientSide) {
            Vec3 dir = position().subtract(p.position().add(0, 0.6, 0));
            double d = dir.length();
            if (d < 1.8 || ++pullT > 60 || p.isShiftKeyDown()) { discard(); return; }
            Vec3 v = dir.normalize().scale(Math.min(1.25, 0.45 + d * 0.08)).add(0, 0.08, 0);
            p.setDeltaMovement(v);
            p.hurtMarked = true;
            p.resetFallDistance();
            if (pullT % 6 == 0) level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); discard(); }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
}
