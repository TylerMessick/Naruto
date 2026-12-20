package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.NpcCast;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A tailed beast (GDD: Bijuu system). In 0.3 there is one: Shukaku, the one-tailed sand tanuki, a towering blocky
 * beast of packed sand. Three modes:
 * - Wild: a boss at its den in the desert. It cannot die; beaten down to its last strength it collapses and is
 *   sealed into whoever hurt it most (if they hold no beast yet). One per server.
 * - Will: the beast's will inside a jinchuriki's Mindscape, half size. Beat it to earn full transformation.
 * - Beast form: a jinchuriki's full transformation, ridden from the head for a minute. Jump fires Drilling Air
 *   Bullets (hold for a bigger one); it claws whatever is in front of it on its own.
 */
public class Bijuu extends Monster implements PlayerRideableJumping {
    public enum Mode { WILD, WILL, FORM }

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(Bijuu.class, EntityDataSerializers.INT);
    @Nullable private ServerBossEvent bar;
    private final Map<UUID, Float> damageBy = new HashMap<>();
    @Nullable public UUID formOf;
    private int life, slamCd = 60, castCd = 80;
    private float jump;

    public Bijuu(EntityType<? extends Bijuu> type, Level level) {
        super(type, level);
        xpReward = 500;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 900).add(Attributes.ATTACK_DAMAGE, 18)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 4.0).add(Attributes.ARMOR, 12).add(Attributes.SAFE_FALL_DISTANCE, 60);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MODE, 0);
    }

    public Mode mode() { return Mode.values()[entityData.get(MODE)]; }

    public BeastKind kind() { return BeastKind.of(getType()); }

    public Bijuu setMode(Mode m) {
        entityData.set(MODE, m.ordinal());
        if (m == Mode.WILL) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind().hp * 0.3);
            setHealth((float) (kind().hp * 0.3));
        } else if (getAttribute(Attributes.MAX_HEALTH).getBaseValue() != kind().hp) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind().hp);
            setHealth(kind().hp);
        }
        if (m != Mode.FORM) {
            bar = new ServerBossEvent(Component.translatable("entity.shinobipath." + kind().id + (m == Mode.WILL ? ".will" : "")),
                    kind().bar, BossEvent.BossBarOverlay.NOTCHED_10);
        }
        return this;
    }

    public float renderScale() { return (mode() == Mode.WILL ? 0.5f : 1f) * getScale(); }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return mode() == Mode.WILL ? super.getDefaultDimensions(pose).scale(0.5f) : super.getDefaultDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MODE.equals(key)) refreshDimensions();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 30f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> mode() != Mode.FORM));
    }

    @Override
    public boolean isAlliedTo(Entity e) {
        if (mode() == Mode.FORM && formOf != null && e.getUUID().equals(formOf)) return true;
        return super.isAlliedTo(e);
    }

    // ------------------------------------------------------------- combat

    private long suppressedUntil;

    /** Wood Release holds a tailed beast: no slams or jutsu for {@code ticks}. */
    public void suppress(int ticks) { suppressedUntil = level().getGameTime() + ticks; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (bar != null) bar.setProgress(getHealth() / getMaxHealth());
        if (kind() == BeastKind.KURAMA && tickCount % 20 == 0 && getHealth() > 1f) heal(mode() == Mode.FORM ? 2f : 4f);
        if (mode() == Mode.FORM) { formTick(); return; }
        if (kind() == BeastKind.CHOMEI) hover();
        if (kind() == BeastKind.TEN_TAILS && mode() != Mode.FORM) TenTails.tick(this);
        if (level().getGameTime() < suppressedUntil) return;
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) return;
        double d = distanceTo(t);
        if (--slamCd <= 0 && d < 9) { slam(); slamCd = 60; }
        if (--castCd <= 0 && d > 6 && d < 40 && hasLineOfSight(t)) {
            java.util.List<String> r = kind().ranged;
            String j = random.nextInt(4) == 0 ? r.get(r.size() - 1) : r.get(random.nextInt(Math.max(1, r.size() - 1)));
            NpcCast.cast(this, j, t);
            castCd = mode() == Mode.WILL ? 70 : 90;
        }
    }

    /** The Seven-Tails flies: it holds a few blocks over the ground (or over its target) and drifts toward its prey. */
    void hover() {
        setNoGravity(true);
        LivingEntity t = getTarget();
        int ground = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ());
        double want = Math.max(ground + 4, t != null ? t.getY() + 3 : ground + 6);
        Vec3 v = getDeltaMovement();
        double vy = Math.max(-0.25, Math.min(0.25, (want - getY()) * 0.08));
        if (t != null && distanceTo(t) > 8) {
            Vec3 to = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.22);
            setDeltaMovement(to.x, vy, to.z);
        } else setDeltaMovement(v.x * 0.8, vy, v.z * 0.8);
        fallDistance = 0;
    }

    /** Both forelimbs come down: everything in front is crushed and thrown. */
    void slam() {
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 f = getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 at = position().add(f.scale(getBbWidth() * 0.7));
        float r = mode() == Mode.WILL ? 3.5f : 6f;
        LivingEntity rider = getControllingPassenger();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(r, 3, r),
                e -> e != this && e != rider && e.isAlive() && !(formOf != null && e.getUUID().equals(formOf)))) {
            e.hurt(damageSources().mobAttack(this), mode() == Mode.WILL ? 9f : 16f);
            e.setDeltaMovement(e.position().subtract(position()).normalize().scale(1.4).add(0, 0.6, 0));
            e.hurtMarked = true;
        }
        SpellFx fx = SpellFx.create(sl, kind().slamFx, kind().id, at);
        fx.setSize(r).setLife(18);
        sl.addFreshEntity(fx);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.5f);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (mode() == Mode.FORM && src.getEntity() != null && src.getEntity().getUUID().equals(formOf)) return false;
        if (src.getEntity() instanceof ServerPlayer p) damageBy.merge(p.getUUID(), Math.min(amount, getHealth()), Float::sum);
        if (mode() != Mode.FORM && getHealth() - amount <= 1f && !level().isClientSide) {
            setHealth(1f);
            subdued();
            return true;
        }
        return super.hurt(src, amount);
    }

    void subdued() {
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        ServerPlayer best = null;
        float most = 0;
        for (var e : damageBy.entrySet()) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
            if (p != null && e.getValue() > most) { most = e.getValue(); best = p; }
        }
        SpellFx fx = SpellFx.create(sl, kind().collapseFx, kind().id, position().add(0, getBbHeight() * 0.4, 0));
        fx.setSize(getBbWidth()).setLife(40);
        sl.addFreshEntity(fx);
        sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_DEATH, SoundSource.HOSTILE, 2f, 0.4f);
        if (mode() == Mode.WILL) {
            if (best != null) Mindscape.willBeaten(best);
            discard();
            return;
        }
        if (kind() == BeastKind.TEN_TAILS) { TenTails.defeated(sl, this, damageBy); discard(); return; }
        if (best != null) BijuuSite.seal(best, this);
        else BijuuSite.release(sl, kind().id);
        discard();
    }

    // ------------------------------------------------------------- beast form

    public void startForm(ServerPlayer p, int ticks) {
        setMode(Mode.FORM);
        formOf = p.getUUID();
        life = ticks;
        setHealth(getMaxHealth());
        p.startRiding(this, true);
    }

    void formTick() {
        LivingEntity rider = getControllingPassenger();
        if (!(rider instanceof ServerPlayer p) || --life <= 0) { endForm(); return; }
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (tickCount % 20 == 0 && !p.getAbilities().instabuild) {
            if (d.chakra < 2f) { endForm(); return; }
            d.chakra -= 2f;
            Chakra.sync(p, false);
        }
        if (--slamCd <= 0) {
            Vec3 f = getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 at = position().add(f.scale(getBbWidth() * 0.7));
            boolean any = !level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(6, 3, 6),
                    e -> e != this && e != p && e.isAlive() && (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Player)).isEmpty();
            if (any) { slam(); slamCd = 30; } else slamCd = 5;
        }
    }

    void endForm() {
        if (level() instanceof ServerLevel sl && !isRemoved()) {
            SpellFx fx = SpellFx.create(sl, kind().collapseFx, kind().id, position().add(0, getBbHeight() * 0.4, 0));
            fx.setSize(getBbWidth()).setLife(30);
            sl.addFreshEntity(fx);
            ejectPassengers();
            discard();
        }
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return mode() == Mode.FORM && getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(rider.getYRot(), 0);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (jump > 0 && rider instanceof ServerPlayer sp) {
            LivingEntity t = com.tylermessick.shinobipath.move.Fx.lookTarget(sp, sp.getLookAngle(), 48);
            NpcCast.cast(this, kind().riderJutsu, t != null ? t : sp);
            jump = 0;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        float f1 = rider.zza;
        if (f1 <= 0) f1 *= 0.3f;
        return new Vec3(rider.xxa * 0.5f, 0, f1);
    }

    @Override
    protected float getRiddenSpeed(Player rider) { return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.2f; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions dim, float scale) {
        return new Vec3(0, dim.height() * 0.95, 1.2);
    }

    @Override
    public void onPlayerJump(int power) { jump = Math.max(0.2f, power / 100f); }

    @Override
    public boolean canJump() { return mode() == Mode.FORM; }

    @Override
    public void handleStartJump(int power) {}

    @Override
    public void handleStopJump() {}

    @Override
    public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        if (bar != null) bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        if (bar != null) bar.removePlayer(p);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }

    @Override
    public float getVoicePitch() { return mode() == Mode.WILL ? 0.8f : 0.5f; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("Mode", mode().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        Mode m = Mode.values()[t.getInt("Mode")];
        if (m == Mode.FORM) { discard(); return; }
        setMode(m);
    }
}
