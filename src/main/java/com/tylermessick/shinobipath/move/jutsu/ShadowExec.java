package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shadow Possession. "bind": the caster's shadow stretches along the ground toward the aim; the first enemy it reaches
 * is frozen and made to copy the caster's movements for as long as the cast is held (a bound player cannot cast).
 * "neck": the same, then shadow hands climb the bound target and choke it. "stitch": the shadow splits and needles
 * burst from the ground through several targets at once.
 * Params: range, speed, max_t, damage, hit_every_t, targets, root_t.
 */
public final class ShadowExec implements MoveExecutor {
    /** Players held by a shadow (they cannot cast). */
    static final Set<UUID> BOUND = ConcurrentHashMap.newKeySet();

    private final String mode;
    private SpellFx line;
    private LivingEntity target;
    private Vec3 tip, dir, casterLast;
    private float reach;
    private int boundAt = -1, maxT;

    public ShadowExec(String mode) {
        this.mode = mode;
    }

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        if ("stitch".equals(mode)) { stitch(ctx); return false; }
        if (line == null) {
            dir = Fx.flat(SpellKit.look(ctx));
            tip = c.position();
            line = ctx.fx("shadow_line").at(c.position()).target(tip).size(0.5f).life(0).spawn();
            ctx.sound("cast", c.position(), 1f, 0.6f);
        }
        if (ctx.released() && t > 2) return false;
        if (target == null) {
            reach += ctx.f("speed", 0.6f) * 1.4f;
            if (reach > ctx.tiered("range") * ctx.range() || t > 60) return false;
            tip = SpellKit.ground(ctx.level(), c.position().add(dir.scale(reach)));
            line.setPos(c.position());
            line.setTarget(tip);
            for (LivingEntity e : ctx.around(tip, 1.2)) {
                if (Clones.sameSide(c, e)) continue;
                target = e;
                boundAt = t;
                maxT = Cc.scale(ctx, e, Math.round(ctx.tiered("max_t")));
                casterLast = c.position();
                if (e instanceof Player p) BOUND.add(p.getUUID());
                ctx.sound("impact", e.position(), 1f, 0.8f);
                if ("neck".equals(mode)) ctx.fx("shadow_hands").follow(e).size(e.getBbHeight()).life(maxT + 5).spawn();
                break;
            }
            return true;
        }
        if (!target.isAlive() || t - boundAt > maxT || c.distanceTo(target) > ctx.f("range", 14) + 6) return false;
        line.setPos(c.position());
        line.setTarget(target.position());
        // the bound one copies the caster: same step, same facing
        Vec3 step = c.position().subtract(casterLast);
        casterLast = c.position();
        Fx.root(target, 3);
        Fx.teleport(target, target.position().add(step.x, 0, step.z));
        target.setYRot(c.getYRot());
        target.setYHeadRot(c.getYHeadRot());
        if ("neck".equals(mode) && (t - boundAt) % ctx.i("hit_every_t", 10) == 0) ctx.hit(target, ctx.tiered("damage"));
        return true;
    }

    private void stitch(Ctx ctx) {
        LivingEntity c = ctx.caster();
        int n = Math.round(ctx.tiered("targets"));
        List<LivingEntity> cone = Fx.cone(ctx.level(), c.getEyePosition(), SpellKit.look(ctx), 60, ctx.tiered("range") * ctx.range(), c);
        int k = 0;
        for (LivingEntity e : cone) {
            if (Clones.sameSide(c, e)) continue;
            if (k++ >= n) break;
            ctx.fx("shadow_line").at(c.position()).target(e.position()).size(0.35f).life(30).spawn();
            ctx.fx("shadow_needles").at(e.position()).size(e.getBbHeight()).life(32).spawn();
            ctx.hit(e, ctx.tiered("damage"), Hit.PIERCE);
            Cc.root(ctx, e, ctx.i("root_t", 40));
        }
        ctx.sound("impact", c.position(), 1f, 0.9f);
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (line != null) line.discard();
        if (target instanceof Player p) BOUND.remove(p.getUUID());
    }

    @EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    static final class Hook {
        @SubscribeEvent
        static void setup(FMLCommonSetupEvent e) {
            e.enqueueWork(() -> {
                var prev = Clones.BOUND;
                Clones.BOUND = p -> BOUND.contains(p.getUUID()) || prev.test(p);
            });
        }
    }

}
