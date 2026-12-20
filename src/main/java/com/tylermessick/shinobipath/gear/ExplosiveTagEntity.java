package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A paper Explosive Tag stuck to a block face or a body. With a fuse it burns down and blows; without one it waits for
 * its owner's hand sign (sneak-use an Explosive Tag) or five minutes (GDD: Explosive Tag).
 */
public class ExplosiveTagEntity extends Entity {
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(ExplosiveTagEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOST = SynchedEntityData.defineId(ExplosiveTagEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FACE = SynchedEntityData.defineId(ExplosiveTagEntity.class, EntityDataSerializers.INT);
    public static final int IDLE_LIFE = 6000;

    @Nullable private UUID owner;
    private Vec3 hostOffset = Vec3.ZERO;

    public ExplosiveTagEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    // ------------------------------------------------------------- placing

    public static ExplosiveTagEntity placeAt(Level level, Vec3 at, Direction face, @Nullable Entity owner, int fuse) {
        ExplosiveTagEntity t = new ExplosiveTagEntity(GearReg.TAG_ENTITY.get(), level);
        t.setPos(at.add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.02)));
        t.entityData.set(FACE, face.get3DDataValue());
        t.entityData.set(FUSE, fuse);
        t.owner = owner == null ? null : owner.getUUID();
        t.setYRot(face.getAxis().isHorizontal() ? face.toYRot() : 0);
        level.addFreshEntity(t);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 1.4f);
        return t;
    }

    public static ExplosiveTagEntity attachTo(Level level, LivingEntity host, @Nullable Entity owner, int fuse) {
        Vec3 front = Vec3.directionFromRotation(0, host.yBodyRot).scale(host.getBbWidth() * 0.52);
        ExplosiveTagEntity t = placeAt(level, host.position().add(front).add(0, host.getBbHeight() * 0.62, 0), Direction.fromYRot(host.yBodyRot), owner, fuse);
        t.entityData.set(HOST, host.getId());
        t.hostOffset = new Vec3(0, host.getBbHeight() * 0.62, 0);
        return t;
    }

    /** Hand sign: every waiting tag this player owns within 64 blocks starts a short fuse, nearest first. */
    public static int detonateOwned(ServerLevel level, Entity owner) {
        var tags = level.getEntitiesOfClass(ExplosiveTagEntity.class, owner.getBoundingBox().inflate(64), t -> owner.getUUID().equals(t.owner));
        tags.sort((a, b) -> Double.compare(a.distanceToSqr(owner), b.distanceToSqr(owner)));
        for (int i = 0; i < tags.size(); i++) tags.get(i).entityData.set(FUSE, 4 + i * 3);
        return tags.size();
    }

    // ------------------------------------------------------------- state

    public int fuse() { return entityData.get(FUSE); }
    public Direction face() { return Direction.from3DDataValue(entityData.get(FACE)); }
    @Nullable public Entity host() { int id = entityData.get(HOST); return id < 0 ? null : level().getEntity(id); }
    public boolean attached() { return entityData.get(HOST) >= 0; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FUSE, -1);
        b.define(HOST, -1);
        b.define(FACE, Direction.UP.get3DDataValue());
    }

    @Override
    public void tick() {
        super.tick();
        Entity h = host();
        if (attached()) {
            if (h == null || !h.isAlive()) {
                entityData.set(HOST, -1);
            } else {
                Vec3 front = Vec3.directionFromRotation(0, h instanceof LivingEntity le ? le.yBodyRot : h.getYRot()).scale(h.getBbWidth() * 0.52);
                setPos(h.position().add(front).add(hostOffset));
                setYRot(h instanceof LivingEntity le ? 180 + le.yBodyRot : h.getYRot());
            }
        }
        int f = fuse();
        if (level().isClientSide) {
            if (f > 0 && f % 2 == 0) com.tylermessick.shinobipath.client.fx.ClientFx.cubes(getX(), getY() + 0.15, getZ(), 0xFFA030, 0.035f);
            return;
        }
        if (f > 0) {
            if (f % 5 == 0) level().playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 0.35f, 1.6f);
            entityData.set(FUSE, f - 1);
            if (f - 1 == 0) explode();
        } else if (tickCount > IDLE_LIFE) {
            discard();
        }
    }

    private void explode() {
        ServerLevel sl = (ServerLevel) level();
        Entity o = owner == null ? null : sl.getEntity(owner);
        Vec3 at = position();
        SpellFx fx = SpellFx.create(sl, "fire_burst", "explosive_tag", at);
        fx.setSize(2.6f).setLife(26);
        sl.addFreshEntity(fx);
        DamageSource src = sl.damageSources().explosion(this, o);
        sl.explode(this, src, null, at.x, at.y, at.z, 2.6f, false, Level.ExplosionInteraction.MOB);
        discard();
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        // a strike knocks a waiting tag loose; fire lights it
        if (level().isClientSide || isRemoved()) return false;
        if (src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            if (fuse() < 0 || fuse() > 6) entityData.set(FUSE, 6);
        } else if (fuse() < 0) {
            spawnAtLocation(GearReg.EXPLOSIVE_TAG.get());
            discard();
        }
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(FUSE, tag.getInt("Fuse"));
        entityData.set(FACE, tag.getInt("Face"));
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Fuse", fuse());
        tag.putInt("Face", entityData.get(FACE));
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public boolean shouldBeSaved() { return !attached() && super.shouldBeSaved(); }
}
