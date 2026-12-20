package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Crowd control with the GDD's PvP rules: against a player a stun, root or bind is capped by the jutsu's PvP
 * cc_cap_t and has diminishing returns. Within 15 seconds the second lasts 50%, the third 25%, and then the player is
 * immune for 5 seconds.
 */
public final class Cc {
    private Cc() {}

    private record Dr(long firstAt, int count, long immuneUntil) {}

    private static final Map<UUID, Dr> DR = new WeakHashMap<>();

    /** Effective lock time for {@code e} (0 when immune). Mobs get the full time. */
    public static int scale(Ctx ctx, LivingEntity e, int t) {
        if (!(e instanceof Player p)) return t;
        long now = e.level().getGameTime();
        t = Math.min(t, ctx.jutsu().pvp().ccCapT());
        Dr d = DR.get(p.getUUID());
        if (d != null && now < d.immuneUntil()) return 0;
        if (d == null || now - d.firstAt() > 300) d = new Dr(now, 0, 0);
        int n = d.count() + 1;
        float f = n == 1 ? 1f : (n == 2 ? 0.5f : 0.25f);
        DR.put(p.getUUID(), new Dr(d.firstAt(), n, n >= 3 ? now + 100 + Math.round(t * f) : 0));
        return Math.round(t * f);
    }

    /** Stun: rooted in place and too slow to act. */
    public static void stun(Ctx ctx, LivingEntity e, int t) {
        t = scale(ctx, e, t);
        if (t <= 0) return;
        Fx.root(e, t);
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, t, 5, false, false));
        e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, t, 3, false, false));
    }

    public static void root(Ctx ctx, LivingEntity e, int t) {
        t = scale(ctx, e, t);
        if (t > 0) Fx.root(e, t);
    }
}
