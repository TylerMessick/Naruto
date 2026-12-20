package com.tylermessick.shinobipath.gear;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** A thrown kunai or shuriken. Sticks in blocks and can be picked back up, like an arrow. */
public class ThrownTool extends AbstractArrow implements ItemSupplier {
    private static final EntityDataAccessor<Boolean> TAGGED = SynchedEntityData.defineId(ThrownTool.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHADOW = SynchedEntityData.defineId(ThrownTool.class, EntityDataSerializers.BOOLEAN);

    public ThrownTool(EntityType<? extends ThrownTool> type, Level level) { super(type, level); }

    public ThrownTool(EntityType<? extends ThrownTool> type, LivingEntity owner, Level level, ItemStack stack) {
        super(type, owner, level, stack, null);
    }

    static ThrownTool kunai(EntityType<ThrownTool> t, Level l) { return new ThrownTool(t, l); }
    static ThrownTool shuriken(EntityType<ThrownTool> t, Level l) { return new ThrownTool(t, l); }

    public boolean isShuriken() { return getType() == GearReg.THROWN_SHURIKEN.get(); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TAGGED, false);
        b.define(SHADOW, false);
    }

    public boolean tagged() { return entityData.get(TAGGED); }
    public void setTagged(boolean v) { entityData.set(TAGGED, v); }
    public boolean shadow() { return entityData.get(SHADOW); }
    public void setShadow(boolean v) { entityData.set(SHADOW, v); }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(isShuriken() ? GearReg.SHURIKEN.get() : GearReg.KUNAI.get());
    }

    @Override
    public ItemStack getItem() { return getPickupItemStackOrigin(); }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return isShuriken() ? SoundEvents.CHAIN_HIT : SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        boolean t = tagged();
        super.onHitEntity(hit);
        if (t && !level().isClientSide && hit.getEntity() instanceof LivingEntity le) {
            ExplosiveTagEntity.attachTo(level(), le, getOwner(), 30);
            setTagged(false);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (tagged() && !level().isClientSide) {
            ExplosiveTagEntity.placeAt(level(), hit.getLocation(), hit.getDirection(), getOwner(), 30);
            setTagged(false);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Tagged", tagged());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTagged(tag.getBoolean("Tagged"));
    }
}
