package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.anim.JjkAnimations;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Everything an executor gets about one cast: who, which jutsu (and its params), where they looked, how long they
 * charged or held, the mastery tier at cast time, the seed every client got in S2C_CastStart, and helpers that tie
 * effects to the caster so they are cleaned up with it ({@link #fx}, {@link #own}, {@link #schedule}, {@link #onCleanup}).
 */
public final class Ctx {
    public enum Phase { SIGNING, CHARGING, ACTIVE, RECOVERY, DONE }

    private final LivingEntity caster;
    private final ServerLevel level;
    private final JutsuDef jutsu;
    private final Params params;
    private final int seed;
    private Vec3 look;
    private final int targetId;
    private final long castTick;
    private final RandomSource random;
    private final int tier;
    private final float power;
    private final float range;

    Phase phase = Phase.SIGNING;
    int signTicks;
    int signTotal;
    int chargeTicks;
    long activeStart = -1;
    boolean released;
    boolean inCinematic;
    float spent;
    boolean hitThisCast;

    public Ctx(LivingEntity caster, JutsuDef jutsu, Vec3 look, int targetId, int seed) {
        this.caster = caster;
        this.level = (ServerLevel) caster.level();
        this.jutsu = jutsu;
        this.params = new Params(jutsu);
        this.look = look.lengthSqr() < 1e-6 ? caster.getLookAngle() : look.normalize();
        this.targetId = targetId;
        this.seed = seed;
        this.castTick = level.getGameTime();
        this.random = RandomSource.create(seed);
        ShinobiData d = caster instanceof Player p ? p.getData(ModAttachments.SHINOBI) : null;
        if (d != null) {
            this.tier = Jutsus.tier(d, jutsu);
            this.power = Jutsus.powerMult(d, jutsu);
            this.range = Jutsus.rangeMult(d);
        } else {
            // NPC casters (rogue ninja, bosses) cast at a fixed tier set by their AI
            this.tier = Clones.npcTier(caster);
            this.power = Mastery.power(this.tier);
            this.range = 1f;
        }
    }

    // ---------------------------------------------------------------- who and what

    public LivingEntity caster() { return caster; }

    @Nullable
    public ServerPlayer player() { return caster instanceof ServerPlayer sp ? sp : null; }

    @Nullable
    public ShinobiData data() { return caster instanceof Player p ? p.getData(ModAttachments.SHINOBI) : null; }

    public ServerLevel level() { return level; }
    public JutsuDef jutsu() { return jutsu; }
    /** Alias of {@link #jutsu()}. */
    public JutsuDef move() { return jutsu; }
    public Params params() { return params; }
    public float f(String key) { return fan(key, params.f(key)); }
    public int i(String key) { return params.i(key); }
    public int i(String key, int fallback) { return params.i(key, fallback); }
    public float f(String key, float fallback) { return fan(key, params.f(key, fallback)); }

    /** Giant Iron Fan: a Wind jutsu cast with the fan in hand reaches 50% farther (range, length and radius keys). */
    private float fan(String key, float v) {
        if (!"wind".equals(jutsu.category()) || !com.tylermessick.shinobipath.invasion.GiantFanItem.held(caster)) return v;
        return key.startsWith("range") || key.startsWith("length") || key.startsWith("radius") || key.startsWith("reach") ? v * 1.5f : v;
    }
    public boolean b(String key) { return params.b(key); }
    public String s(String key) { return params.s(key); }

    /** A param that scales by mastery tier: "key" at Novice up to "key_master" at Master (linear), or just "key". */
    public float tiered(String key) {
        float a = params.f(key);
        if (!params.has(key + "_master")) return fan(key, a);
        float b = params.f(key + "_master");
        return fan(key, a + (b - a) * tier / (float) Mastery.MASTER);
    }

    /** Palette key for SpellFx: the element ("fire"), "none", or the rare ability id. */
    public String technique() {
        if (jutsu.isRare()) return jutsu.requires().rare().orElse("none");
        return jutsu.category();
    }

    /** Mastery tier 0 (Novice) .. 4 (Master) at cast time. */
    public int tier() { return tier; }
    public boolean master() { return tier >= Mastery.MASTER; }
    /** Damage multiplier from mastery and stats (Hit.strike from this ctx applies it). */
    public float power() { return power; }
    /** Range multiplier from Ninjutsu. */
    public float range() { return range; }

    public int seed() { return seed; }
    public RandomSource random() { return random; }

    public Vec3 look() { return look; }
    /** Channelled jutsu steer with the caster's current look. */
    public Vec3 liveLook() {
        look = caster.getLookAngle();
        return look;
    }
    public Vec3 eye() { return caster.getEyePosition(); }

    @Nullable
    public Entity target() {
        if (targetId < 0) return null;
        Entity e = level.getEntity(targetId);
        return e != null && e.isAlive() && e.distanceToSqr(caster) < 96 * 96 ? e : null;
    }

    public boolean isToggle() { return jutsu.isToggle(); }
    public boolean released() { return released; }
    public Phase phase() { return phase; }
    public int chargeTicks() { return chargeTicks; }
    /** 0..1 charge fraction against charge_t (1 when the jutsu has no charge time). */
    public float charge() { return jutsu.chargeT() <= 0 ? 1f : Math.min(1f, chargeTicks / (float) jutsu.chargeT()); }
    public int activeTicks() { return activeStart < 0 ? 0 : (int) (level.getGameTime() - activeStart); }
    public int castTicks() { return (int) (level.getGameTime() - castTick); }
    public long castTick() { return castTick; }
    public boolean inCinematic() { return inCinematic; }
    public float spent() { return spent; }

    /** Marks that this cast landed a hit (mastery XP once per cast). */
    void hitLanded() {
        if (hitThisCast) return;
        hitThisCast = true;
        ShinobiData d = data();
        if (d != null && Mastery.add(d, jutsu.id(), caster instanceof net.minecraft.world.entity.player.Player pl
                ? com.tylermessick.shinobipath.gear.TrainingWeightsItem.mastery(pl, jutsu, Mastery.HIT_XP) : Mastery.HIT_XP)
                && caster instanceof net.minecraft.server.level.ServerPlayer sp) Mastery.tierUp(sp, d, jutsu);
    }

    // ---------------------------------------------------------------- animation timing

    @Nullable
    public JjkAnimations.Clip clip() { return Jutsus.clip(jutsu, false); }

    public int contactTick() {
        JjkAnimations.Clip c = clip();
        return c == null ? 0 : c.contact();
    }

    public boolean atContact() { return activeTicks() == contactTick(); }
    public boolean pastContact() { return activeTicks() >= contactTick(); }

    // ---------------------------------------------------------------- effects tied to the caster

    public float hit(Entity target, float damage, String... tags) {
        return Hit.strike(this, target, damage, tags);
    }

    public void sound(String layer, Vec3 pos) {
        sound(layer, pos, 1f, 1f);
    }

    public void sound(String layer, Vec3 pos, float volume, float pitch) {
        String id = switch (layer) {
            case "cast" -> jutsu.sounds().cast();
            case "travel" -> jutsu.sounds().travel();
            case "impact" -> jutsu.sounds().impact();
            default -> layer;
        };
        Jutsus.play(level, pos, id, volume, pitch);
    }

    public void sound(String layer) {
        sound(layer, caster.position().add(0, caster.getBbHeight() * 0.6, 0));
    }

    public <E extends Entity> E own(E e) {
        return Owned.add(caster.getUUID(), e);
    }

    public void onCleanup(Runnable r) {
        Owned.onCleanup(caster.getUUID(), r);
    }

    public Scheduler.Task schedule(int delay, Runnable fn) {
        return Scheduler.schedule(caster.getUUID(), delay, fn);
    }

    public Scheduler.Task repeat(int every, int times, IntConsumer fn) {
        return Scheduler.repeat(caster.getUUID(), every, times, fn);
    }

    /** Starts a SpellFx shape of {@code kind} in this jutsu's palette, owned by the caster. Style carries the tier. */
    public FxBuilder fx(String kind) {
        return new FxBuilder(SpellFx.create(level, kind, technique(), caster.position())).tier(tier);
    }

    public List<LivingEntity> around(Vec3 pos, double r) {
        return Fx.around(level, pos, r, caster);
    }

    public final class FxBuilder {
        private final SpellFx fx;

        FxBuilder(SpellFx fx) {
            this.fx = fx;
            fx.setOwner(caster);
        }

        public FxBuilder at(Vec3 p) { fx.setPos(p); return this; }
        public FxBuilder size(float v) { fx.setSize(v); return this; }
        public FxBuilder len(float v) { fx.setLen(v); return this; }
        public FxBuilder life(int v) { fx.setLife(v); return this; }
        public FxBuilder style(int v) { fx.setStyle(v); return this; }
        public FxBuilder tier(int v) { fx.setTier(v); return this; }
        public FxBuilder speed(float v) { fx.setSpeed(v); return this; }
        public FxBuilder follow(Entity e) { fx.setFollow(e); fx.setPos(e.position()); return this; }
        public FxBuilder dir(Vec3 d) { fx.setDir(d); return this; }
        public FxBuilder target(Vec3 t) { fx.setTarget(t); return this; }

        public SpellFx spawn() {
            if (fx.speed() > 0) fx.setDeltaMovement(fx.aimDir().scale(fx.speed()));
            level.addFreshEntity(fx);
            return own(fx);
        }
    }
}
