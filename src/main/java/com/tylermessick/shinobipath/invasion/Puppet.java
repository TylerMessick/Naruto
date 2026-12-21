package com.tylermessick.shinobipath.invasion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A battle puppet (GDD: Puppet user): a jointed wooden figure with four arms and poisoned blades, moved on chakra
 * threads by its puppeteer. Cut the strings by beating the puppeteer: every puppet then clatters to the ground.
 */
public class Puppet extends Monster {
    @Nullable public UUID master;
    /** The master's entity id, synced so the client can draw the chakra threads. */
    static final net.minecraft.network.syncher.EntityDataAccessor<Integer> MASTER_ID =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Puppet.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** Puppet Master path: a player's own puppet (fights for them, never despawns while they hold the threads). */
    public boolean playerPuppet;
    /** Game time a temporary puppet (Puppet Army) falls apart; 0 = lasts while the threads are held. */
    public long expires;

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MASTER_ID, -1);
    }

    public int masterId() { return entityData.get(MASTER_ID); }

    /** Binds this puppet to a player puppeteer: it guards them and attacks what they fight. */
    public Puppet bindTo(Player owner, int tier) {
        master = owner.getUUID();
        playerPuppet = true;
        entityData.set(MASTER_ID, owner.getId());
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(30 + 12 * tier);
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(5 + 1.5 * tier);
        setHealth(getMaxHealth());
        setPersistenceRequired();
        targetSelector.removeAllGoals(g -> true);
        targetSelector.addGoal(1, new GuardGoal(this));
        return this;
    }

    @Nullable
    public LivingEntity owner() {
        if (master == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(master) instanceof LivingEntity le ? le : null;
    }

    /** A player's puppet targets whatever its puppeteer last hit or was hit by, never the puppeteer or their squad. */
    static final class GuardGoal extends net.minecraft.world.entity.ai.goal.target.TargetGoal {
        final Puppet puppet;

        GuardGoal(Puppet p) {
            super(p, false);
            puppet = p;
        }

        @Override
        public boolean canUse() {
            LivingEntity o = puppet.owner();
            if (o == null) return false;
            LivingEntity t = o.getLastHurtMob() != null && o.getLastHurtMob().isAlive() && o.tickCount - o.getLastHurtMobTimestamp() < 200 ? o.getLastHurtMob()
                    : o.getLastHurtByMob() != null && o.getLastHurtByMob().isAlive() ? o.getLastHurtByMob() : null;
            if (t == null || t == o || t instanceof Puppet pp && o.getUUID().equals(pp.master)) return false;
            if (o instanceof net.minecraft.server.level.ServerPlayer sp && t instanceof net.minecraft.server.level.ServerPlayer tp
                    && com.tylermessick.shinobipath.squad.Squads.together(sp.server, sp.getUUID(), tp.getUUID())) return false;
            puppet.setTarget(t);
            return true;
        }
    }

    public Puppet(EntityType<? extends Puppet> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (playerPuppet) {
            LivingEntity o = owner();
            if (o == null || !o.isAlive() || o.distanceTo(this) > 40 || (expires > 0 && level().getGameTime() > expires)) { collapse(); return; }
            if (entityData.get(MASTER_ID) != o.getId()) entityData.set(MASTER_ID, o.getId());
            // stay near the puppeteer when there's nothing to fight
            if (getTarget() == null && distanceTo(o) > 5 && tickCount % 10 == 0) getNavigation().moveTo(o, 1.3);
            if (distanceTo(o) > 24) teleportTo(o.getX() + 1.5, o.getY(), o.getZ());
            return;
        }
        if (tickCount % 10 != 0) return;
        Entity m = master == null ? null : ((ServerLevel) level()).getEntity(master);
        if (!(m instanceof LivingEntity le) || !le.isAlive() || le.distanceTo(this) > 32) collapse();
    }

    public void collapse() {
        playSound(SoundEvents.WOOD_BREAK, 1f, 0.8f);
        if (level() instanceof ServerLevel sl)
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState()), getX(), getY(0.5), getZ(), 20, 0.3, 0.5, 0.3, 0.1);
        discard();
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        boolean r = super.doHurtTarget(e);
        if (r && e instanceof LivingEntity le) le.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        return r;
    }

    @Override
    public boolean canAttack(LivingEntity e) {
        if (playerPuppet && master != null && (e.getUUID().equals(master) || e instanceof Puppet p && master.equals(p.master))) return false;
        return super.canAttack(e);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return !playerPuppet && super.removeWhenFarAway(d); }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_HIT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.WOOD_BREAK; }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState st) {
        playSound(SoundEvents.BAMBOO_WOOD_STEP, 0.4f, 1.4f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        if (master != null) t.putUUID("Master", master);
        t.putBoolean("PlayerPuppet", playerPuppet);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.hasUUID("Master")) master = t.getUUID("Master");
        // a player's puppet doesn't survive a reload: the threads were cut
        if (t.getBoolean("PlayerPuppet")) discard();
    }
}
