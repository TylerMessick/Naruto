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
    public boolean isSenbon() { return getType() == GearReg.THROWN_SENBON.get(); }

    private boolean paralyze;
    public void setParalyze(boolean v) { paralyze = v; }

    static ThrownTool senbon(EntityType<ThrownTool> t, Level l) { return new ThrownTool(t, l); }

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
        return new ItemStack(isSenbon() ? GearReg.SENBON.get() : isShuriken() ? GearReg.SHURIKEN.get() : GearReg.KUNAI.get());
    }

    @Override
    public ItemStack getItem() { return getPickupItemStackOrigin(); }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return isSenbon() ? SoundEvents.CANDLE_EXTINGUISH : isShuriken() ? SoundEvents.CHAIN_HIT : SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        boolean t = tagged();
        super.onHitEntity(hit);
        if (isSenbon() && !level().isClientSide && hit.getEntity() instanceof LivingEntity le) {
            if (paralyze) {
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 4));
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 50, 3));
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 50, 1));
                if (le instanceof net.minecraft.world.entity.Mob m) m.getNavigation().stop();
            } else {
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 80, 0));
            }
        }
        if (t && !level().isClientSide && hit.getEntity() instanceof LivingEntity le) {
            ExplosiveTagEntity.attachTo(level(), le, getOwner(), 30);
            setTagged(false);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        // a kunai thrown by someone who knows Flying Thunder God carries a mark where it lands
        if (!level().isClientSide && !isShuriken() && !isSenbon() && getOwner() instanceof net.minecraft.server.level.ServerPlayer sp
                && sp.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI).learned.contains("flying_thunder_god"))
            com.tylermessick.shinobipath.move.kage.KageExecs.Ftg.mark(sp, hit.getBlockPos().relative(hit.getDirection()));
        if (tagged() && !level().isClientSide) {
            ExplosiveTagEntity.placeAt(level(), hit.getLocation(), hit.getDirection(), getOwner(), 30);
            setTagged(false);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Tagged", tagged());
        tag.putBoolean("Paralyze", paralyze);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTagged(tag.getBoolean("Tagged"));
        paralyze = tag.getBoolean("Paralyze");
    }
}
