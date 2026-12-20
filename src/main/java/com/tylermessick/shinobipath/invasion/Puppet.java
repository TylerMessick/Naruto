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
        if (level().isClientSide || tickCount % 10 != 0) return;
        Entity m = master == null ? null : ((ServerLevel) level()).getEntity(master);
        if (!(m instanceof LivingEntity le) || !le.isAlive() || le.distanceTo(this) > 32) collapse();
    }

    void collapse() {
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.hasUUID("Master")) master = t.getUUID("Master");
    }
}
