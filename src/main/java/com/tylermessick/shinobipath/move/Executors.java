package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Executor registry by name (the {@code executor} field of a move JSON). Every executor name an M2 move uses starts as
 * a clearly marked {@link PlaceholderExecutor}; a technique's own code replaces it with {@link #register}, normally from
 * an {@code FMLCommonSetupEvent} listener in its own class:
 *
 * <pre>{@code
 * @EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
 * public final class LimitlessMoves {
 *     @SubscribeEvent
 *     static void setup(FMLCommonSetupEvent e) {
 *         e.enqueueWork(() -> Executors.register("pull_field", PullField::new));
 *     }
 * }
 * }</pre>
 */
public final class Executors {
    private Executors() {}

    /** Every executor name a 0.1 jutsu uses; each starts as a placeholder until its class registers the real one. */
    public static final Set<String> NAMES = Set.of(
            "armor", "blade_aura", "breath", "chidori", "clone", "current", "dragon", "earth_wall", "gust",
            "headhunter", "hound", "kirin", "light_rock", "mind_clone_switch", "mind_disturbance", "mind_transfer",
            "prison", "projectile", "rasengan", "rasenshuriken", "shadow_bind", "shadow_clone", "shadow_neck_bind",
            "shadow_stitching", "shockwave", "tag_formation", "taijutsu", "transformation", "volley", "wall");

    private static final Map<String, Supplier<? extends MoveExecutor>> FACTORIES = new LinkedHashMap<>();
    private static final Map<String, Boolean> PLACEHOLDER = new LinkedHashMap<>();
    /** M5: executors bound to one move id, for executor names two techniques share ("beam", "projectile", "touch_strike"). */
    private static final Map<String, Supplier<? extends MoveExecutor>> BY_MOVE = new LinkedHashMap<>();

    static {
        for (String n : NAMES) {
            FACTORIES.put(n, () -> new PlaceholderExecutor(n));
            PLACEHOLDER.put(n, true);
        }
    }

    /** Registers (or replaces a placeholder with) the real executor for {@code name}. */
    public static synchronized void register(String name, Supplier<? extends MoveExecutor> factory) {
        Supplier<? extends MoveExecutor> old = FACTORIES.put(name, factory);
        if (old != null && !PLACEHOLDER.getOrDefault(name, false)) {
            ShinobiPath.LOG.warn("executor '{}' registered twice; the later registration wins", name);
        }
        PLACEHOLDER.put(name, false);
    }

    /**
     * Binds {@code moveId} to its own executor. A move whose executor name another technique already registered (moves.csv
     * reuses "beam" for Hollow Purple and Piercing Blood) keeps its JSON name and is created from this binding instead.
     */
    public static synchronized void registerMove(String moveId, Supplier<? extends MoveExecutor> factory) {
        BY_MOVE.put(moveId, factory);
    }

    /** A fresh executor for one cast of {@code moveId}: its own binding if it has one, else the executor by name. */
    public static synchronized MoveExecutor create(String name, String moveId) {
        Supplier<? extends MoveExecutor> f = BY_MOVE.get(moveId);
        return f != null ? f.get() : create(name);
    }

    /** A fresh executor for one cast, or null if the name is unknown (the cast is rejected as UNKNOWN). */
    public static synchronized MoveExecutor create(String name) {
        Supplier<? extends MoveExecutor> f = FACTORIES.get(name);
        return f == null ? null : f.get();
    }

    public static synchronized boolean exists(String name) {
        return FACTORIES.containsKey(name);
    }

    public static synchronized boolean isPlaceholder(String name) {
        return PLACEHOLDER.getOrDefault(name, false);
    }

    public static synchronized Map<String, Boolean> placeholders() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(PLACEHOLDER));
    }
}
