package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A summoned contract animal (GDD: Summoning). Small summons fight beside you; giant ones are mounts: climb on with
 * use, steer with the movement keys and use jump (hold it for a bigger leap) to bound. Each drains your chakra every
 * second by its size and goes back in a puff when you run dry, when it falls, or when you sneak-use it.
 *
 * Toad: hops at foes and lashes its tongue to pull them in. Giant toad: huge bounding leaps that crush what it lands
 * near. Snake: quick poisonous bites. Giant snake: fast, wide tail sweeps and a crushing bite.
 */
public class Summon extends TamableAnimal implements PlayerRideableJumping {
    public enum Kind { TOAD, GIANT_TOAD, SNAKE, GIANT_SNAKE }

    private int specialCd = 40;
    /** A wild summon (called by a boss): hunts players and fades after {@code wildLife} ticks. */
    public boolean wild;
    public int wildLife = 600;
    private float jumpPower;
    private boolean leaping;

    public Summon(EntityType<? extends Summon> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public Kind kind() {
        EntityType<?> t = getType();
        if (t == InvasionReg.GIANT_TOAD.get()) return Kind.GIANT_TOAD;
        if (t == InvasionReg.SNAKE.get()) return Kind.SNAKE;
        if (t == InvasionReg.GIANT_SNAKE.get()) return Kind.GIANT_SNAKE;
        return Kind.TOAD;
    }

    public boolean giant() { return kind() == Kind.GIANT_TOAD || kind() == Kind.GIANT_SNAKE; }

    public static AttributeSupplier.Builder attributes(Kind k) {
        boolean g = k == Kind.GIANT_TOAD || k == Kind.GIANT_SNAKE;
        boolean snake = k == Kind.SNAKE || k == Kind.GIANT_SNAKE;
        return net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, g ? 320 : 40)
                .add(Attributes.ATTACK_DAMAGE, g ? 16 : snake ? 6 : 5)
                .add(Attributes.MOVEMENT_SPEED, snake ? (g ? 0.36 : 0.34) : (g ? 0.3 : 0.28))
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, g ? 1.0 : 0.2)
                .add(Attributes.STEP_HEIGHT, g ? 3.0 : 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, g ? 40 : 8)
                .add(Attributes.ARMOR, g ? 10 : 2);
    }

    /** Chakra per second the summoner pays. */
    float drain() { return giant() ? 2.5f : 0.4f; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.1, giant() ? 10f : 5f, giant() ? 4f : 2f));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10f));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> wild));
    }

    @Override
    public boolean isFood(ItemStack s) { return false; }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel l, AgeableMob o) { return null; }

    @Override
    public boolean canMate(Animal o) { return false; }

    // ------------------------------------------------------------- life, drain and dismissal

    public void poof() {
        if (level() instanceof ServerLevel sl && !isRemoved()) {
            SpellFx f = SpellFx.create(sl, "summon_smoke", "summoning", position().add(0, getBbHeight() * 0.4, 0));
            f.setSize(getBbWidth() * 1.2f + 0.6f).setLife(26);
            sl.addFreshEntity(f);
            sl.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 1f, giant() ? 0.5f : 1.2f);
            ejectPassengers();
            discard();
        }
    }

    @Override
    public void die(DamageSource src) {
        if (!level().isClientSide) poof();
        else super.die(src);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (wild) {
            if (--wildLife <= 0) poof();
            LivingEntity t0 = getTarget();
            if (t0 != null && t0.isAlive() && --specialCd <= 0) special(t0);
            return;
        }
        LivingEntity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level()) { poof(); return; }
        if (tickCount % 20 == 0 && owner instanceof ServerPlayer p && !p.getAbilities().instabuild) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.chakra < drain()) { poof(); return; }
            d.chakra -= drain();
            Chakra.sync(p, false);
        }
        if (distanceTo(owner) > 64 && getControllingPassenger() == null) teleportTo(owner.getX(), owner.getY(), owner.getZ());
        LivingEntity t = getTarget();
        if (t != null && t.isAlive() && --specialCd <= 0 && getControllingPassenger() == null) special(t);
        if (leaping && onGround() && tickCount > 5) land();
    }

    void special(LivingEntity t) {
        double d = distanceTo(t);
        switch (kind()) {
            case TOAD -> {
                if (d > 3 && d < 9 && hasLineOfSight(t)) {
                    // tongue: drawn as a short pink ribbon, pulls the foe in
                    Vec3 pull = position().add(0, 0.5, 0).subtract(t.position()).normalize().scale(1.1);
                    t.setDeltaMovement(pull.add(0, 0.25, 0));
                    t.hurtMarked = true;
                    SpellFx f = SpellFx.create((ServerLevel) level(), "toad_tongue", "summoning", position().add(0, getBbHeight() * 0.6, 0));
                    f.setSize(1f).setLife(8);
                    f.setDir(t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(position().add(0, getBbHeight() * 0.6, 0)));
                    level().addFreshEntity(f);
                    playSound(SoundEvents.FROG_TONGUE, 1f, 0.8f);
                    specialCd = 80;
                } else specialCd = 10;
            }
            case GIANT_TOAD -> {
                if (onGround() && d > 5 && d < 22) { leapAt(t.position(), 1.2f); specialCd = 100; } else specialCd = 20;
            }
            case GIANT_SNAKE -> {
                if (d < 7) { tailSweep(); specialCd = 70; } else specialCd = 15;
            }
            case SNAKE -> specialCd = 999;
        }
    }

    void leapAt(Vec3 at, float power) {
        Vec3 to = at.subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        double dist = Math.min(18, flat.length());
        Vec3 v = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize().scale(dist * 0.09 * power);
        setDeltaMovement(v.add(0, 0.9 + 0.5 * power, 0));
        hurtMarked = true;
        leaping = true;
        playSound(SoundEvents.FROG_LONG_JUMP, 2f, 0.5f);
    }

    void land() {
        leaping = false;
        if (!(level() instanceof ServerLevel sl)) return;
        float r = giant() ? 6f : 2.5f;
        LivingEntity owner = getOwner();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 2, r),
                e -> e != this && e != owner && !hasPassenger(e) && e.isAlive() && !(e instanceof Summon s && s.getOwner() == owner))) {
            e.hurt(damageSources().mobAttack(this), giant() ? 14f : 4f);
            Vec3 away = e.position().subtract(position()).normalize();
            e.setDeltaMovement(away.scale(1.2).add(0, 0.5, 0));
            e.hurtMarked = true;
        }
        SpellFx f = SpellFx.create(sl, "summon_quake", "summoning", position());
        f.setSize(r).setLife(16);
        sl.addFreshEntity(f);
        sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.2f, 0.6f);
    }

    void tailSweep() {
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity owner = getOwner();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6, 2, 6),
                e -> e != this && e != owner && !hasPassenger(e) && e.isAlive())) {
            e.hurt(damageSources().mobAttack(this), 10f);
            Vec3 away = e.position().subtract(position()).normalize();
            e.setDeltaMovement(away.scale(1.6).add(0, 0.4, 0));
            e.hurtMarked = true;
        }
        SpellFx f = SpellFx.create(sl, "summon_sweep", "summoning", position().add(0, 0.6, 0));
        f.setSize(6f).setLife(10);
        sl.addFreshEntity(f);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 1.5f, 0.4f);
    }

    @Override
    public boolean doHurtTarget(Entity e) {
        boolean r = super.doHurtTarget(e);
        if (r && e instanceof LivingEntity le && (kind() == Kind.SNAKE || kind() == Kind.GIANT_SNAKE))
            le.addEffect(new MobEffectInstance(MobEffects.POISON, 100, kind() == Kind.GIANT_SNAKE ? 1 : 0));
        return r;
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (!isOwnedBy(p)) return InteractionResult.PASS;
        if (p.isShiftKeyDown()) {
            if (!level().isClientSide) poof();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (giant() && !isVehicle()) {
            if (!level().isClientSide) p.startRiding(this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------- riding

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return giant() && getFirstPassenger() instanceof Player p && isOwnedBy(p) ? p : null;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(rider.getYRot(), rider.getXRot() * 0.5f);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (onGround() && jumpPower > 0) {
            Vec3 look = rider.getLookAngle().multiply(1, 0, 1).normalize();
            leapAt(position().add(look.scale(6 + 12 * jumpPower)), 0.6f + jumpPower);
            jumpPower = 0;
        }
        // the rider's target becomes the mount's
        if (rider.getLastHurtMob() != null && rider.getLastHurtMob().isAlive() && kind() == Kind.GIANT_SNAKE
                && rider.getLastHurtMob().distanceTo(this) < 7 && --specialCd <= 0) { tailSweep(); specialCd = 50; }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        float f = rider.xxa * 0.6f, f1 = rider.zza;
        if (f1 <= 0) f1 *= 0.3f;
        return new Vec3(f, 0, f1);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (kind() == Kind.GIANT_SNAKE ? 1.25f : 1.0f);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions dim, float scale) {
        return new Vec3(0, dim.height() * (kind() == Kind.GIANT_SNAKE ? 0.55 : 0.9), kind() == Kind.GIANT_SNAKE ? 1.5 : -0.5);
    }

    @Override
    public void onPlayerJump(int power) {
        if (kind() == Kind.GIANT_TOAD) jumpPower = Math.min(1f, power / 90f);
    }

    @Override
    public boolean canJump() { return kind() == Kind.GIANT_TOAD && onGround(); }

    @Override
    public void handleStartJump(int power) {}

    @Override
    public void handleStopJump() {}

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    // ------------------------------------------------------------- sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return kind() == Kind.TOAD || kind() == Kind.GIANT_TOAD ? SoundEvents.FROG_AMBIENT : SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return kind() == Kind.TOAD || kind() == Kind.GIANT_TOAD ? SoundEvents.FROG_HURT : SoundEvents.SILVERFISH_HURT;
    }

    @Override
    public float getVoicePitch() { return giant() ? 0.4f : 0.9f; }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (giant()) playSound(SoundEvents.RAVAGER_STEP, 0.6f, 0.6f);
        else super.playStepSound(pos, state);
    }
}
