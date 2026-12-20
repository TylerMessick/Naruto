package com.tylermessick.shinobipath.client.cast;

import com.tylermessick.shinobipath.client.handsign.HandSigns;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.net.S2CCastEnd;
import com.tylermessick.shinobipath.net.S2CCastRejected;
import com.tylermessick.shinobipath.net.S2CCastStart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Client side of the cast payloads: plays the hand-sign sequence for any caster (each sign for its share of the sign
 * time, with a click), keeps the local player's cast and toggle state for the jutsu bar, and plays the fizzle on a
 * refusal. Client only.
 */
public final class CastClient {
    private CastClient() {}

    public static final int FIZZLE_T = 10;

    public record Fizzle(long until, CastPipeline.Reject reason) {}

    /** A caster's sign sequence: which signs, when it started, how long it lasts. */
    public record SignRun(List<String> signs, long start, int ticks) {}

    private static final Map<String, Fizzle> FIZZLES = new HashMap<>();
    private static final Map<Integer, SignRun> RUNS = new HashMap<>();
    private static final Map<Integer, Integer> SHOWN = new HashMap<>();
    public static final Set<String> STARTED = new HashSet<>();
    public static final java.util.List<String> REJECTED = new java.util.ArrayList<>();
    public static int startedCount;
    public static @Nullable String lastStarted;
    private static final Set<String> TOGGLES = new HashSet<>();
    /** When each of the player's toggles came on (game time), in the order they started, for the mode readout. */
    private static final java.util.LinkedHashMap<String, Long> TOGGLE_SINCE = new java.util.LinkedHashMap<>();
    private static @Nullable String castingJutsu;
    private static long castStart;

    static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    public static void onStart(S2CCastStart p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!p.signs().isEmpty() && p.signTicks() > 0) {
            RUNS.put(p.caster(), new SignRun(p.signs(), now(), p.signTicks()));
            SHOWN.put(p.caster(), -1);
        }
        if (mc.player != null && p.caster() == mc.player.getId()) {
            STARTED.add(p.jutsuId());
            startedCount++;
            lastStarted = p.jutsuId();
            if (p.toggle()) { TOGGLES.add(p.jutsuId()); TOGGLE_SINCE.put(p.jutsuId(), now()); }
            else {
                castingJutsu = p.jutsuId();
                castStart = now();
            }
        }
    }

    public static void onEnd(S2CCastEnd p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.reason() == S2CCastEnd.INTERRUPTED || p.reason() == S2CCastEnd.CLEANUP || p.reason() == S2CCastEnd.BACKFIRE) {
            HandSigns.stop(p.caster());
            RUNS.remove(p.caster());
        }
        if (mc.player == null || p.caster() != mc.player.getId()) return;
        TOGGLES.remove(p.moveId());
        TOGGLE_SINCE.remove(p.moveId());
        if (p.moveId().equals(castingJutsu)) castingJutsu = null;
    }

    public static void onRejected(S2CCastRejected p) {
        CastPipeline.Reject[] all = CastPipeline.Reject.values();
        CastPipeline.Reject r = p.reason() >= 0 && p.reason() < all.length ? all[p.reason()] : CastPipeline.Reject.UNKNOWN;
        FIZZLES.put(p.slot(), new Fizzle(now() + FIZZLE_T, r));
        REJECTED.add(p.slot() + ":" + p.moveId() + ":" + r);
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIRE_EXTINGUISH, 1.9f, 0.18f));
        if (mc.player != null && r != CastPipeline.Reject.COOLDOWN) {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(r.langKey()), true);
        }
    }

    @EventBusSubscriber(modid = com.tylermessick.shinobipath.ShinobiPath.MOD_ID, value = Dist.CLIENT)
    static final class Ticker {
        @SubscribeEvent
        static void onTick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            long now = now();
            for (var it = RUNS.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                SignRun r = en.getValue();
                float el = now - r.start();
                if (el > r.ticks() + 20) {
                    it.remove();
                    SHOWN.remove(en.getKey());
                    continue;
                }
                int n = r.signs().size();
                int idx = Math.min(n - 1, (int) (el / Math.max(1f, r.ticks() / (float) n)));
                if (idx != SHOWN.getOrDefault(en.getKey(), -1)) {
                    SHOWN.put(en.getKey(), idx);
                    HandSigns.start(en.getKey(), "sign_" + r.signs().get(idx), idx);
                    var ent = mc.level.getEntity(en.getKey());
                    if (ent != null) mc.level.playLocalSound(ent.getX(), ent.getY() + 1.2, ent.getZ(), SoundEvents.NOTE_BLOCK_HAT.value(),
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.35f, 1.6f + idx * 0.05f, false);
                }
            }
        }
    }

    @Nullable
    public static SignRun signRun() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : RUNS.get(mc.player.getId());
    }

    @Nullable
    public static Fizzle fizzle(String slot) {
        Fizzle f = FIZZLES.get(slot);
        return f != null && f.until() > now() ? f : null;
    }

    public static java.util.Map<String, Long> activeToggles() {
        return java.util.Collections.unmodifiableMap(TOGGLE_SINCE);
    }

    public static boolean toggleOn(String id) {
        return TOGGLES.contains(id);
    }

    @Nullable
    public static String casting() {
        return castingJutsu;
    }

    public static long castStart() {
        return castStart;
    }

    public static void clear() {
        FIZZLES.clear();
        TOGGLES.clear();
        TOGGLE_SINCE.clear();
        RUNS.clear();
        castingJutsu = null;
        HandSigns.clear();
    }
}
