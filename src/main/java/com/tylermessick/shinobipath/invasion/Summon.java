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
    public enum Kind {
        TOAD(false), GIANT_TOAD(true), SNAKE(false), GIANT_SNAKE(true),
        MONKEY(false), MONKEY_KING(true), SALAMANDER(false), GIANT_SALAMANDER(true), CLAM(false), GIANT_CLAM(true),
        SLUG(false), GIANT_SLUG(true), HAWK(false), GIANT_HAWK(true);

        public final boolean giant;

        Kind(boolean giant) { this.giant = giant; }
    }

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
        if (t == InvasionReg.MONKEY.get()) return Kind.MONKEY;
        if (t == InvasionReg.MONKEY_KING.get()) return Kind.MONKEY_KING;
        if (t == InvasionReg.SALAMANDER.get()) return Kind.SALAMANDER;
        if (t == InvasionReg.GIANT_SALAMANDER.get()) return Kind.GIANT_SALAMANDER;
        if (t == InvasionReg.CLAM.get()) return Kind.CLAM;
        if (t == InvasionReg.GIANT_CLAM.get()) return Kind.GIANT_CLAM;
        if (t == InvasionReg.SLUG.get()) return Kind.SLUG;
        if (t == InvasionReg.GIANT_SLUG.get()) return Kind.GIANT_SLUG;
        if (t == InvasionReg.HAWK.get()) return Kind.HAWK;
        if (t == InvasionReg.GIANT_HAWK.get()) return Kind.GIANT_HAWK;
        return Kind.TOAD;
    }

    public boolean giant() { return kind().giant; }

    /** Clams don't move; the rest walk (hawks fly). */
    static double speed(Kind k) {
        return switch (k) {
            case CLAM, GIANT_CLAM -> 0.0;
            case SLUG, GIANT_SLUG -> 0.2;
            case HAWK, GIANT_HAWK -> 0.4;
            case MONKEY -> 0.34;
            case MONKEY_KING -> 0.32;
            case SNAKE -> 0.34;
            case GIANT_SNAKE -> 0.36;
            case GIANT_TOAD, GIANT_SALAMANDER -> 0.3;
            default -> 0.28;
        };
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        boolean g = k.giant;
        boolean snake = k == Kind.SNAKE || k == Kind.GIANT_SNAKE;
        return net.minecraft.world.entity.Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, g ? (k == Kind.GIANT_CLAM ? 400 : 320) : (k == Kind.CLAM ? 60 : 40))
                .add(Attributes.ATTACK_DAMAGE, g ? (k == Kind.MONKEY_KING ? 18 : 16) : snake || k == Kind.MONKEY ? 6 : 5)
                .add(Attributes.MOVEMENT_SPEED, speed(k))
                .add(Attributes.FLYING_SPEED, 0.6)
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
        passive11();
    }

    void special(LivingEntity t) {
        double d = distanceTo(t);
        if (special11(t, d)) return;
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
            default -> specialCd = 40;
        }
    }

    // ------------------------------------------------------------- 1.1 summons: monkey, salamander, clam, slug, hawk

    LivingEntity ownerOrNull() { return wild ? null : getOwner(); }

    java.util.List<LivingEntity> foesAround(double r) {
        LivingEntity owner = ownerOrNull();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), e -> e != this && e != owner && e.isAlive()
                && !hasPassenger(e) && !(e instanceof Summon s && s.getOwner() == owner) && !(owner != null && e instanceof TamableAnimal ta && ta.getOwner() == owner));
    }

    void fx(String kind, Vec3 at, float size, int life, Vec3 dir) {
        SpellFx f = SpellFx.create((ServerLevel) level(), kind, "summoning", at);
        f.setSize(size).setLife(life);
        if (dir != null) f.setDir(dir);
        level().addFreshEntity(f);
    }

    /** True when the 1.1 kinds handled the special. */
    boolean special11(LivingEntity t, double d) {
        switch (kind()) {
            case MONKEY, MONKEY_KING -> {
                boolean k = kind() == Kind.MONKEY_KING;
                if (d < (k ? 7 : 3.5)) {
                    // a wide staff sweep
                    Vec3 dir = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                    for (LivingEntity e : foesAround(k ? 7 : 3.5)) {
                        e.hurt(damageSources().mobAttack(this), k ? 14f : 6f);
                        e.setDeltaMovement(e.position().subtract(position()).normalize().scale(k ? 1.5 : 0.9).add(0, 0.4, 0));
                        e.hurtMarked = true;
                    }
                    fx("summon_sweep", position().add(0, k ? 2 : 0.8, 0), k ? 7f : 3f, 10, dir);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, k ? 0.5f : 1.1f);
                    specialCd = k ? 60 : 50;
                } else specialCd = 10;
                return true;
            }
            case SALAMANDER, GIANT_SALAMANDER -> {
                boolean g = kind() == Kind.GIANT_SALAMANDER;
                if (d < (g ? 14 : 7) && hasLineOfSight(t)) {
                    Vec3 dir = t.position().subtract(position()).normalize();
                    fx("poison_breath", position().add(0, getBbHeight() * 0.5, 0).add(dir.scale(getBbWidth() * 0.5)), g ? 12f : 6f, 24, dir);
                    for (LivingEntity e : com.tylermessick.shinobipath.move.Fx.cone(level(), position().add(0, 0.5, 0), dir, 35, g ? 12 : 6, this)) {
                        if (foesAround(g ? 14 : 8).contains(e)) e.addEffect(new MobEffectInstance(MobEffects.POISON, g ? 140 : 80, g ? 1 : 0));
                    }
                    if (g) {
                        net.minecraft.world.entity.AreaEffectCloud cloud = new net.minecraft.world.entity.AreaEffectCloud(level(), t.getX(), t.getY(), t.getZ());
                        cloud.setRadius(3.5f);
                        cloud.setDuration(120);
                        cloud.setRadiusPerTick(-0.01f);
                        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
                        cloud.setOwner(this);
                        level().addFreshEntity(cloud);
                    }
                    playSound(SoundEvents.LLAMA_SPIT, 1f, 0.5f);
                    specialCd = g ? 90 : 70;
                } else specialCd = 15;
                return true;
            }
            case CLAM, GIANT_CLAM -> {
                boolean g = kind() == Kind.GIANT_CLAM;
                // mirage: foes near lose their bearings
                fx("mirage", position().add(0, 1, 0), g ? 12f : 6f, 40, null);
                for (LivingEntity e : foesAround(g ? 12 : 6)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, g ? 2 : 1));
                    if (g) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                    if (e instanceof net.minecraft.world.entity.Mob mob && random.nextFloat() < (g ? 0.7f : 0.35f)) mob.setTarget(null);
                }
                playSound(SoundEvents.SHULKER_AMBIENT, 1f, g ? 0.5f : 1.1f);
                specialCd = g ? 100 : 120;
                return true;
            }
            case SLUG, GIANT_SLUG -> {
                boolean g = kind() == Kind.GIANT_SLUG;
                if (d < 4) { t.hurt(damageSources().mobAttack(this), g ? 10f : 3f); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0)); fx("acid_spit", t.position().add(0, 1, 0), 1.2f, 12, null); }
                specialCd = g ? 80 : 100;
                return true;
            }
            case HAWK, GIANT_HAWK -> {
                if (d < 20 && hasLineOfSight(t)) {
                    Vec3 dive = t.position().add(0, 1, 0).subtract(position()).normalize().scale(kind() == Kind.GIANT_HAWK ? 1.4 : 1.1);
                    setDeltaMovement(dive);
                    hurtMarked = true;
                    fx("hawk_dive", position(), 1f, 10, dive);
                    playSound(SoundEvents.PHANTOM_SWOOP, 1f, kind() == Kind.GIANT_HAWK ? 0.6f : 1.2f);
                    specialCd = 60;
                } else specialCd = 15;
                return true;
            }
            default -> { return false; }
        }
    }

    /** Slugs heal their summoner and allies; hawks stay in the air. Runs every tick (server). */
    void passive11() {
        Kind k = kind();
        if ((k == Kind.SLUG || k == Kind.GIANT_SLUG) && tickCount % (k == Kind.GIANT_SLUG ? 40 : 60) == 0 && !wild) {
            LivingEntity owner = getOwner();
            float r = k == Kind.GIANT_SLUG ? 10 : 6;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r),
                    e -> e == owner || e instanceof Player pl && owner instanceof Player op && pl.isAlliedTo(op) || e instanceof Summon s && s.getOwner() == owner)) {
                e.heal(k == Kind.GIANT_SLUG ? 4f : 2f);
            }
            fx("slug_heal", position().add(0, 0.5, 0), r, 20, null);
        }
        if (k == Kind.HAWK || k == Kind.GIANT_HAWK) {
            setNoGravity(true);
            fallDistance = 0;
            if (getControllingPassenger() == null) {
                LivingEntity t = getTarget();
                LivingEntity owner = ownerOrNull();
                double want = (t != null ? t.getY() + 3 : owner != null ? owner.getY() + 4 : getY());
                Vec3 v = getDeltaMovement();
                setDeltaMovement(v.x, Math.max(-0.3, Math.min(0.3, (want - getY()) * 0.1)), v.z);
                if (t == null && owner != null && distanceTo(owner) > 6) {
                    Vec3 to = owner.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.3);
                    setDeltaMovement(to.x, getDeltaMovement().y, to.z);
                }
            }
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
    public void travel(Vec3 input) {
        if (kind() == Kind.GIANT_HAWK && getControllingPassenger() instanceof Player rider) {
            setNoGravity(true);
            Vec3 look = rider.getLookAngle();
            float fwd = rider.zza;
            Vec3 v = fwd > 0 ? look.scale(0.9) : fwd < 0 ? look.scale(-0.25) : getDeltaMovement().scale(0.8);
            setDeltaMovement(v);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            fallDistance = 0;
            return;
        }
        super.travel(input);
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
        return switch (kind()) {
            case TOAD, GIANT_TOAD -> SoundEvents.FROG_AMBIENT;
            case MONKEY, MONKEY_KING -> SoundEvents.PANDA_AMBIENT;
            case SALAMANDER, GIANT_SALAMANDER -> SoundEvents.AXOLOTL_IDLE_AIR;
            case CLAM, GIANT_CLAM -> SoundEvents.SHULKER_AMBIENT;
            case SLUG, GIANT_SLUG -> SoundEvents.SLIME_SQUISH_SMALL;
            case HAWK, GIANT_HAWK -> SoundEvents.PARROT_AMBIENT;
            default -> SoundEvents.SILVERFISH_AMBIENT;
        };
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
