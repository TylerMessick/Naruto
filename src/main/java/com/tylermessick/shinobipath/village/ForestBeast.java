package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Giant forest beasts of the Forest of Death (GDD: Common enemies, 0.2). Original creatures, drawn on vanilla body
 * shapes with our own skins. Centipede: fast, its bite poisons. Tiger: pounces from a distance. Leech: slow, but each
 * bite drinks health back for itself and drains the victim's chakra.
 */
public class ForestBeast extends Monster {
    public enum Kind { CENTIPEDE, TIGER, LEECH }

    private int pounceCd = 40;

    public ForestBeast(EntityType<? extends ForestBeast> type, Level level) {
        super(type, level);
        xpReward = 15;
    }

    public Kind kind() {
        EntityType<?> t = getType();
        return t == VillageReg.TIGER.get() ? Kind.TIGER : t == VillageReg.LEECH.get() ? Kind.LEECH : Kind.CENTIPEDE;
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, switch (k) { case CENTIPEDE -> 44; case TIGER -> 56; case LEECH -> 36; })
                .add(Attributes.ATTACK_DAMAGE, switch (k) { case CENTIPEDE -> 6; case TIGER -> 9; case LEECH -> 4; })
                .add(Attributes.MOVEMENT_SPEED, switch (k) { case CENTIPEDE -> 0.33; case TIGER -> 0.36; case LEECH -> 0.2; })
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, k == Kind.TIGER ? 0.4 : 0.6)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, NinjaFoe.class, 40, true, false, e -> e instanceof NinjaFoe f && f.role() == Role.EXAMINEE));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity t = getTarget();
        if (kind() != Kind.TIGER || t == null || !onGround()) return;
        if (--pounceCd > 0) return;
        double d = distanceTo(t);
        if (d > 3.5 && d < 10 && hasLineOfSight(t)) {
            Vec3 to = t.position().subtract(position());
            setDeltaMovement(to.normalize().scale(1.05).add(0, 0.42, 0));
            hurtMarked = true;
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.7f, 1.5f);
            pounceCd = 70;
        } else pounceCd = 10;
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        boolean r = super.doHurtTarget(e);
        if (!r || !(e instanceof LivingEntity le)) return r;
        switch (kind()) {
            case CENTIPEDE -> le.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            case LEECH -> {
                heal(3f);
                le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
                if (le instanceof ServerPlayer p) {
                    ShinobiData d = p.getData(ModAttachments.SHINOBI);
                    Chakra.drain(p, d, 12f);
                }
            }
            case TIGER -> {}
        }
        return r;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (kind()) {
            case CENTIPEDE -> SoundEvents.SILVERFISH_AMBIENT;
            case TIGER -> SoundEvents.CAT_STRAY_AMBIENT;
            case LEECH -> SoundEvents.SLIME_SQUISH;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return switch (kind()) {
            case CENTIPEDE -> SoundEvents.SILVERFISH_HURT;
            case TIGER -> SoundEvents.CAT_HURT;
            case LEECH -> SoundEvents.SLIME_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (kind()) {
            case CENTIPEDE -> SoundEvents.SILVERFISH_DEATH;
            case TIGER -> SoundEvents.CAT_DEATH;
            case LEECH -> SoundEvents.SLIME_DEATH;
        };
    }

    @Override
    public float getVoicePitch() { return kind() == Kind.TIGER ? 0.45f : 0.6f; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (kind() == Kind.CENTIPEDE) playSound(SoundEvents.SILVERFISH_STEP, 0.3f, 0.6f);
        else super.playStepSound(pos, state);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return d > 96 * 96; }
}
