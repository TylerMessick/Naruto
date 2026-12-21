package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.anim.JjkAnimations;
import com.tylermessick.shinobipath.cinematic.CinematicLock;
import com.tylermessick.shinobipath.combat.Freeze;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.net.C2SCastRequest;
import com.tylermessick.shinobipath.net.S2CCastEnd;
import com.tylermessick.shinobipath.net.S2CCastRejected;
import com.tylermessick.shinobipath.net.S2CCastStart;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The cast pipeline (GDD: Casting and Server cast flow), server-authoritative:
 * <pre>
 * C2S_CastRequest{slot, press|release, look, targetId}
 *   VALIDATE: knows the jutsu, slot unlocked, rank still allows it, not exhausted, not locked, off cooldown, chakra
 *     fail -> S2C_CastRejected -> fizzle
 *     ok   -> spend chakra, set cooldown, mastery XP, broadcast S2C_CastStart{signs, signTicks}
 *   SIGNING: the hand-sign sequence plays (sign time from mastery and Control). A hit interrupts: half refund.
 *   then by input:
 *     instant -> ACTIVE (fires)
 *     charge  -> CHARGING while held (power grows), ACTIVE on release; holding past 1.5x charge_t below Adept backfires
 *     channel -> ACTIVE while held (drains chakra_per_s); the executor stops on release or empty pool
 *     placed  -> CHARGING shows the ghost preview while held; release confirms -> ACTIVE
 *     toggle  -> runs beside casts until pressed again, out of chakra or exhausted
 *   RECOVERY: until the cast clip has played out -> IDLE
 * </pre>
 * Death and logout stop everything and discard what the caster owns ({@link Owned}).
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class CastPipeline {
    private CastPipeline() {}

    /** Why a cast was refused. Lang key: shinobipath.cast.reject.&lt;name&gt;. */
    public enum Reject {
        NONE, NOT_KNOWN, LOCKED, EXHAUSTED, CINEMATIC, COOLDOWN, LOW_CHAKRA, STATE, BUSY, UNKNOWN, NEEDS, MODE;

        public String langKey() {
            return "shinobipath.cast.reject." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final float INTERRUPT_REFUND = 0.5f;
    /** Holding a charge past this multiple of charge_t below Adept overloads and backfires. */
    public static final float OVERLOAD = 1.5f;

    /** GameTests and NPC players: fake players whose casts the server tick still runs. */
    public static final Map<UUID, ServerPlayer> TEST_PLAYERS = new java.util.concurrent.ConcurrentHashMap<>();

    static final class Cast {
        final String slot;
        final JutsuDef jutsu;
        final MoveExecutor exec;
        final Ctx ctx;
        final @Nullable JjkAnimations.Clip clip;
        long recoveryUntil;
        boolean started;

        Cast(String slot, JutsuDef jutsu, MoveExecutor exec, Ctx ctx) {
            this.slot = slot; this.jutsu = jutsu; this.exec = exec; this.ctx = ctx;
            this.clip = ctx.clip();
        }
    }

    static final class State {
        @Nullable Cast cast;
        final Map<String, Cast> toggles = new LinkedHashMap<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    // ---------------------------------------------------------------- requests

    public static Reject handle(ServerPlayer p, C2SCastRequest req) {
        if (req.phase() == C2SCastRequest.RELEASE) {
            release(p, req.slot());
            return Reject.NONE;
        }
        return press(p, req.slot(), req.look(), req.targetId());
    }

    public static Reject press(ServerPlayer p, String slot, Vec3 look, int targetId) {
        if (!Jutsus.isSlot(slot)) return Reject.UNKNOWN;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        var oj = Jutsus.inSlot(p.registryAccess(), d, slot);
        if (oj.isEmpty()) return reject(p, slot, "", Reject.UNKNOWN);
        return cast(p, slot, oj.get(), look, targetId);
    }

    /** Casts {@code j} as if from {@code slot} (smoke scene and tests call this directly). */
    public static Reject cast(ServerPlayer p, String slot, JutsuDef j, Vec3 look, int targetId) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        State st = state(p);
        Cast on = st.toggles.get(j.id());
        if (on != null) {
            endToggle(p, st, on, MoveExecutor.StopReason.TOGGLED_OFF, S2CCastEnd.TOGGLED_OFF);
            return Reject.NONE;
        }
        Reject r = validate(p, d, j);
        if (r == Reject.NONE && !j.isToggle() && st.cast != null) r = Reject.BUSY;
        if (r != Reject.NONE) return reject(p, slot, j.id(), r);
        MoveExecutor exec = Executors.create(j.executor(), j.id());
        if (exec == null) {
            ShinobiPath.LOG.error("jutsu {} names unknown executor '{}'", j.id(), j.executor());
            return reject(p, slot, j.id(), Reject.UNKNOWN);
        }
        Reject need;
        try {
            need = exec.precheck(p, j);
        } catch (Throwable ex) {
            ShinobiPath.LOG.error("precheck of jutsu {} failed", j.id(), ex);
            need = Reject.UNKNOWN;
        }
        if (need == Reject.NONE && j.tags().contains("in_sage_mode") && !com.tylermessick.shinobipath.move.akatsuki.SageExecs.active(p)) need = Reject.NEEDS;
        // test mode skips setup a jutsu needs (rain, an open gate, a fighting style, Six Paths), except where there is
        // nothing to act on yet: a copied jutsu, a fallen foe to reanimate, a Flying Thunder God mark
        if (need == Reject.NEEDS && d.testMode && !j.executor().equals("copy") && !j.executor().equals("impure_world") && !j.executor().equals("flying_thunder_god")) need = Reject.NONE;
        if (need != Reject.NONE) return reject(p, slot, j.id(), need);

        long now = p.level().getGameTime();
        int seed = (int) (now * 31L + p.getId() * 7919L + j.id().hashCode());
        Vec3 dir = look == null || !Double.isFinite(look.lengthSqr()) || look.lengthSqr() < 1e-6 ? p.getLookAngle() : look;
        Entity tgt = targetId >= 0 ? p.level().getEntity(targetId) : null;
        int tid = tgt != null && tgt != p && tgt.distanceToSqr(p) < 96 * 96 ? targetId : -1;
        Ctx ctx = new Ctx(p, j, dir, tid, seed);
        com.tylermessick.shinobipath.move.chunin.Eyes.saw(p, j);

        float cost = j.isToggle() ? 0f : Jutsus.cost(d, j);
        Chakra.spend(p, d, cost);
        ctx.spent = cost;
        if (j.tags().contains("fuinjutsu")) com.tylermessick.shinobipath.invasion.War08.sealWindow(p);
        int cd = Jutsus.cooldown(d, j);
        if (cd > 0 && !j.isToggle() && !d.testMode) d.cooldowns.put(j.id(), now + cd);
        if (Mastery.add(d, j.id(), com.tylermessick.shinobipath.gear.TrainingWeightsItem.mastery(p, j, Mastery.CAST_XP))) Mastery.tierUp(p, d, j);
        com.tylermessick.shinobipath.guide.Guide.hint(p, "signs");
        d.charging = false;
        Chakra.markCombat(p);

        ctx.signTotal = Jutsus.signTicks(d, j);
        Cast c = new Cast(slot, j, exec, ctx);
        if (j.isToggle()) st.toggles.put(j.id(), c);
        else st.cast = c;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new S2CCastStart(p.getId(), j.id(), seed, ctx.signTotal,
                j.isToggle(), signsFor(j, ctx.signTotal)));
        if (ctx.signTotal > 0) {
            JjkAnimations.play(p, "hand_signs");
        } else {
            afterSigns(p, st, c);
        }
        Chakra.sync(p, true);
        return Reject.NONE;
    }

    /** The signs actually shown: all of them at low mastery, fewer as the sign time shrinks (at least one). */
    static List<String> signsFor(JutsuDef j, int ticks) {
        if (ticks <= 0 || j.signs().isEmpty()) return List.of();
        int n = j.signs().size();
        int show = Math.max(1, Math.min(n, Math.round(ticks / 4f)));
        if (show >= n) return j.signs();
        // keep the first and the last sign (the shape that releases the jutsu), sample the middle
        List<String> out = new ArrayList<>();
        for (int i = 0; i < show; i++) out.add(j.signs().get(show == 1 ? n - 1 : Math.round(i * (n - 1) / (float) (show - 1))));
        return out;
    }

    public static void release(ServerPlayer p, String slot) {
        State st = STATES.get(p.getUUID());
        if (st == null || st.cast == null || !st.cast.slot.equals(slot)) return;
        Cast c = st.cast;
        c.ctx.released = true;
        if (c.ctx.phase == Ctx.Phase.CHARGING) activate(p, c);
    }

    public static Reject validate(ServerPlayer p, ShinobiData d, JutsuDef j) {
        long now = p.level().getGameTime();
        if (!p.isAlive() || p.isSpectator()) return Reject.STATE;
        if (com.tylermessick.shinobipath.move.war.WarExecs08.sealed(p)) return Reject.STATE;
        if ("taijutsu".equals(j.category()) && com.tylermessick.shinobipath.move.war.WarExecs08.taiLocked(p)) return Reject.STATE;
        if (!Jutsus.knows(p.registryAccess(), d, j)) return Reject.NOT_KNOWN;
        if (!d.testMode && !d.mangekyo.isEmpty() && d.eyesight <= 0 && j.tags().stream().anyMatch(t -> t.startsWith("mangekyo_"))) return Reject.EXHAUSTED;
        if (Jutsus.learnBlock(p.registryAccess(), d, j) != null) return Reject.LOCKED;
        if (d.exhausted(now)) return Reject.EXHAUSTED;
        if (Freeze.isLocked(p) || CinematicLock.isActive(p) || Clones.bound(p)) return Reject.CINEMATIC;
        if (d.testMode) return Reject.NONE;
        Long ready = d.cooldowns.get(j.id());
        if (ready != null && ready > now) return Reject.COOLDOWN;
        float need = j.isToggle() ? Jutsus.drainPerTick(d, j) : Jutsus.cost(d, j);
        if (d.chakra < need || d.chakra <= 0) return Reject.LOW_CHAKRA;
        return Reject.NONE;
    }

    private static Reject reject(ServerPlayer p, String slot, String id, Reject r) {
        PacketDistributor.sendToPlayer(p, new S2CCastRejected(slot, id, r.ordinal()));
        return r;
    }

    private static void afterSigns(ServerPlayer p, State st, Cast c) {
        Ctx ctx = c.ctx;
        JutsuDef j = c.jutsu;
        if (j.isToggle()) {
            ctx.phase = Ctx.Phase.ACTIVE;
            ctx.activeStart = p.level().getGameTime();
            playClip(p, c, false);
            ctx.sound("cast");
            safe(p, c, () -> c.exec.start(ctx));
            c.started = true;
            return;
        }
        if ((j.isCharge() || j.isPlaced()) && !ctx.released) {
            ctx.phase = Ctx.Phase.CHARGING;
            playClip(p, c, true);
            return;
        }
        activate(p, c);
    }

    private static void playClip(ServerPlayer p, Cast c, boolean hold) {
        JjkAnimations.stop(p, "hand_signs");
        JjkAnimations.Clip clip = Jutsus.clip(c.jutsu, hold);
        if (clip != null) JjkAnimations.play(p, clip.name());
    }

    private static void activate(ServerPlayer p, Cast c) {
        Ctx ctx = c.ctx;
        ctx.phase = Ctx.Phase.ACTIVE;
        ctx.activeStart = p.level().getGameTime();
        JjkAnimations.Clip hold = Jutsus.clip(c.jutsu, true);
        if (hold != null && hold != c.clip) JjkAnimations.stop(p, hold.name());
        if (!c.jutsu.isChannel() || c.clip != hold) playClip(p, c, c.jutsu.isChannel());
        ctx.sound("cast");
        safe(p, c, () -> c.exec.start(ctx));
        c.started = true;
        try {
            Combos.released(p, c.jutsu, ctx);
        } catch (Throwable ex) {
            ShinobiPath.LOG.error("combo check after {} failed", c.jutsu.id(), ex);
        }
    }

    // ---------------------------------------------------------------- ticking

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        for (Map.Entry<UUID, State> en : new ArrayList<>(STATES.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) p = TEST_PLAYERS.get(en.getKey());
            if (p == null) {
                STATES.remove(en.getKey());
                continue;
            }
            tick(p, en.getValue());
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) state(sp);
    }

    static void tick(ServerPlayer p, State st) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        long now = p.level().getGameTime();
        Cast c = st.cast;
        if (c != null) {
            Ctx ctx = c.ctx;
            switch (ctx.phase) {
                case SIGNING -> {
                    ctx.signTicks++;
                    if (ctx.signTicks >= ctx.signTotal) afterSigns(p, st, c);
                }
                case CHARGING -> {
                    ctx.chargeTicks++;
                    safe(p, c, () -> c.exec.chargeTick(ctx));
                    int charge = c.jutsu.chargeT();
                    if (c.jutsu.isCharge() && charge > 0 && ctx.chargeTicks > charge * OVERLOAD) {
                        if (ctx.tier() < 2) backfire(p, st, c);
                        else activate(p, c);
                    }
                    if (c.jutsu.isPlaced() && ctx.chargeTicks > 200) activate(p, c);
                }
                case ACTIVE -> {
                    if (c.jutsu.isChannel()) {
                        float drain = Jutsus.drainPerTick(d, c.jutsu);
                        if (drain > 0 && !Chakra.drain(p, d, drain)) {
                            ctx.released = true;
                            safe(p, c, () -> c.exec.stop(ctx, MoveExecutor.StopReason.OUT_OF_CHAKRA));
                            finish(p, c, now);
                            break;
                        }
                    }
                    boolean[] more = {false};
                    if (!safe(p, c, () -> more[0] = c.exec.tick(ctx))) more[0] = false;
                    if (!more[0] && st.cast == c) finish(p, c, now);
                }
                case RECOVERY -> {
                    if (now >= c.recoveryUntil) {
                        ctx.phase = Ctx.Phase.DONE;
                        st.cast = null;
                    }
                }
                default -> st.cast = null;
            }
        }
        if (!st.toggles.isEmpty()) {
            boolean synced = false;
            for (Cast t : new ArrayList<>(st.toggles.values())) {
                if (t.ctx.phase == Ctx.Phase.SIGNING) {
                    t.ctx.signTicks++;
                    if (t.ctx.signTicks >= t.ctx.signTotal) afterSigns(p, st, t);
                    continue;
                }
                if (d.exhausted(now)) {
                    endToggle(p, st, t, MoveExecutor.StopReason.OUT_OF_CHAKRA, S2CCastEnd.OUT_OF_CHAKRA);
                    continue;
                }
                float drain = Jutsus.drainPerTick(d, t.jutsu);
                if (drain > 0 && !Chakra.drain(p, d, drain)) {
                    endToggle(p, st, t, MoveExecutor.StopReason.OUT_OF_CHAKRA, S2CCastEnd.OUT_OF_CHAKRA);
                    synced = true;
                    continue;
                }
                boolean[] more = {false};
                if (!safe(p, t, () -> more[0] = t.exec.tick(t.ctx))) more[0] = false;
                if (!more[0] && st.toggles.get(t.jutsu.id()) == t) {
                    st.toggles.remove(t.jutsu.id());
                    sendEnd(p, t.jutsu, S2CCastEnd.FINISHED);
                    synced = true;
                }
            }
            if (synced) Chakra.sync(p, true);
        }
    }

    private static void finish(ServerPlayer p, Cast c, long now) {
        Ctx ctx = c.ctx;
        ctx.phase = Ctx.Phase.RECOVERY;
        long animEnd = ctx.activeStart + (c.clip == null ? 0 : c.clip.lengthTicks());
        c.recoveryUntil = Math.max(now, animEnd);
        if (c.clip != null && c.clip.kind() == JjkAnimations.Kind.UPPER_LOOP) JjkAnimations.stop(p, c.clip.name());
        JjkAnimations.Clip hold = Jutsus.clip(c.jutsu, true);
        if (hold != null && hold.kind() == JjkAnimations.Kind.UPPER_LOOP) JjkAnimations.stop(p, hold.name());
        sendEnd(p, c.jutsu, S2CCastEnd.FINISHED);
    }

    /** A charge held too long below Adept: the jutsu blows up in the caster's hands. */
    private static void backfire(ServerPlayer p, State st, Cast c) {
        st.cast = null;
        c.ctx.phase = Ctx.Phase.DONE;
        safe(p, c, () -> c.exec.stop(c.ctx, MoveExecutor.StopReason.BACKFIRE));
        float self = c.ctx.params().f("backfire_damage", 4f);
        p.hurt(p.damageSources().magic(), self);
        Fx.knock(p, p.getLookAngle().scale(-1), 0.6);
        JjkAnimations.Clip hold = Jutsus.clip(c.jutsu, true);
        if (hold != null) JjkAnimations.stop(p, hold.name());
        sendEnd(p, c.jutsu, S2CCastEnd.BACKFIRE);
    }

    private static void endToggle(ServerPlayer p, State st, Cast t, MoveExecutor.StopReason why, int reason) {
        st.toggles.remove(t.jutsu.id());
        t.ctx.phase = Ctx.Phase.DONE;
        if (t.started) safe(p, t, () -> t.exec.stop(t.ctx, why));
        sendEnd(p, t.jutsu, reason);
        Chakra.sync(p, true);
    }

    private static void sendEnd(ServerPlayer p, JutsuDef j, int reason) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new S2CCastEnd(p.getId(), j.id(), reason));
    }

    private static boolean safe(ServerPlayer p, Cast c, Runnable r) {
        try {
            r.run();
            return true;
        } catch (Throwable ex) {
            ShinobiPath.LOG.error("executor '{}' failed in jutsu {} for {}", c.jutsu.executor(), c.jutsu.id(), p.getGameProfile().getName(), ex);
            State st = STATES.get(p.getUUID());
            if (st != null && (st.cast == c || st.toggles.get(c.jutsu.id()) == c)) {
                if (st.cast == c) st.cast = null;
                st.toggles.remove(c.jutsu.id(), c);
                c.ctx.phase = Ctx.Phase.DONE;
                sendEnd(p, c.jutsu, S2CCastEnd.CLEANUP);
            }
            return false;
        }
    }

    // ---------------------------------------------------------------- interrupt

    @SubscribeEvent(priority = EventPriority.LOW)
    static void onDamage(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getNewDamage() <= 0) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.charging = false; // Charge Chakra: taking a hit cancels it
        Chakra.markCombat(p);
        State st = STATES.get(p.getUUID());
        if (st == null || st.cast == null || st.cast.ctx.phase != Ctx.Phase.SIGNING) return;
        interrupt(p, st, st.cast);
    }

    /** SIGNING -> interrupted: refund half the chakra, stop the signs, tell clients. The cooldown stands. */
    static void interrupt(ServerPlayer p, State st, Cast c) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.chakra = Math.min(Chakra.max(d), d.chakra + c.ctx.spent * INTERRUPT_REFUND);
        st.cast = null;
        c.ctx.phase = Ctx.Phase.DONE;
        JjkAnimations.stop(p, "hand_signs");
        sendEnd(p, c.jutsu, S2CCastEnd.INTERRUPTED);
        Chakra.sync(p, true);
    }

    // ---------------------------------------------------------------- cleanup

    public static void cleanup(ServerPlayer p, boolean clearCooldowns) {
        State st = STATES.get(p.getUUID());
        if (st != null) {
            if (st.cast != null) {
                Cast c = st.cast;
                st.cast = null;
                if (c.started && c.ctx.phase != Ctx.Phase.RECOVERY) safe(p, c, () -> c.exec.stop(c.ctx, MoveExecutor.StopReason.CLEANUP));
                c.ctx.phase = Ctx.Phase.DONE;
                if (c.clip != null) JjkAnimations.stop(p, c.clip.name());
                sendEnd(p, c.jutsu, S2CCastEnd.CLEANUP);
            }
            for (Cast t : new ArrayList<>(st.toggles.values())) {
                st.toggles.remove(t.jutsu.id());
                if (t.started) safe(p, t, () -> t.exec.stop(t.ctx, MoveExecutor.StopReason.CLEANUP));
                sendEnd(p, t.jutsu, S2CCastEnd.CLEANUP);
            }
        }
        Owned.clear(p.getUUID());
        if (clearCooldowns) p.getData(ModAttachments.SHINOBI).cooldowns.clear();
        Chakra.sync(p, true);
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) cleanup(p, false);
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            cleanup(p, false);
            STATES.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    static void onStopping(ServerStoppingEvent e) {
        STATES.clear();
        Owned.clearAll();
        Fx.clearRoots();
    }

    // ---------------------------------------------------------------- queries

    @Nullable
    public static Ctx.Phase phase(ServerPlayer p) {
        State st = STATES.get(p.getUUID());
        return st == null || st.cast == null ? null : st.cast.ctx.phase;
    }

    @Nullable
    public static JutsuDef current(ServerPlayer p) {
        State st = STATES.get(p.getUUID());
        return st == null || st.cast == null ? null : st.cast.jutsu;
    }

    /** Switches a running toggle off (a disguise broken by a hit, armour that ran out). */
    public static void toggleOff(ServerPlayer p, String id) {
        State st = STATES.get(p.getUUID());
        if (st == null) return;
        Cast t = st.toggles.get(id);
        if (t != null) endToggle(p, st, t, MoveExecutor.StopReason.TOGGLED_OFF, S2CCastEnd.TOGGLED_OFF);
    }

    public static boolean toggleOn(ServerPlayer p, String id) {
        State st = STATES.get(p.getUUID());
        return st != null && st.toggles.containsKey(id);
    }

    public static boolean busy(ServerPlayer p) {
        State st = STATES.get(p.getUUID());
        return st != null && st.cast != null;
    }

    public static void reset(ServerPlayer p) {
        cleanup(p, false);
        STATES.remove(p.getUUID());
    }
}
