package com.tylermessick.shinobipath.move;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Hooks between the jutsu core and the systems that add owned fighters and binds (Shadow Clones, summons, Shadow
 * Possession, NPC ninja). Each system installs its own function; the defaults treat everyone as unrelated.
 */
public final class Clones {
    private Clones() {}

    /** The player (or NPC) a clone or summon fights for, or null. */
    public static Function<Entity, Entity> OWNER = e -> null;
    /** True while a player is bound (Shadow Possession, Water Prison) and cannot cast. */
    public static Predicate<Player> BOUND = p -> false;
    /** Mastery tier an NPC caster uses for its jutsu. */
    public static ToIntFunction<LivingEntity> NPC_TIER = e -> 1;
    /** Extra same-side check (allied NPCs). */
    public static BiPredicate<LivingEntity, LivingEntity> ALLIED = (a, b) -> false;

    @Nullable
    public static Entity owner(Entity e) {
        return OWNER.apply(e);
    }

    /** True when the two are the same fighter's side: a clone and its owner, two clones of one owner, allies. */
    public static boolean sameSide(LivingEntity a, LivingEntity b) {
        Entity oa = owner(a), ob = owner(b);
        Entity ra = oa != null ? oa : a, rb = ob != null ? ob : b;
        return ra == rb || ALLIED.test(a, b);
    }

    public static boolean bound(Player p) {
        return BOUND.test(p);
    }

    public static int npcTier(LivingEntity e) {
        return NPC_TIER.applyAsInt(e);
    }
}
