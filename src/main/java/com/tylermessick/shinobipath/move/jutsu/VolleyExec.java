package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A stream of small projectiles: Phoenix Flower (a fan of homing embers), Vacuum Sphere Barrage (air bullets for as
 * long as the key is held) and Earth Dragon Bullets (an earth dragon head rises and spits mud, magma for a caster who
 * also has Fire). Params: shape, count, speed, radius, damage, blast, spread, home, range, interval_t, max_t,
 * ignite, burn_t, from_dragon, magma_with_fire, chill_t, slow_t, root_t (quicklime sets), poison_t (iron sand).
 */
public final class VolleyExec implements MoveExecutor {
    private int fired, count, interval, firstT;
    private boolean channel, magma;
    private Vec3 dragonMouth;
    private SpellFx dragon;
    private List<LivingEntity> targets = List.of();

    @Override
    public void start(Ctx ctx) {
        count = Math.round(ctx.tiered("count"));
        interval = Math.max(1, ctx.i("interval_t", 2));
        channel = ctx.jutsu().isChannel();
        firstT = ctx.contactTick();
        magma = ctx.i("magma_with_fire") > 0 && ctx.data() != null && ctx.data().hasElement(Element.FIRE);
        Vec3 look = SpellKit.look(ctx);
        targets = Fx.cone(ctx.level(), ctx.eye(), look, 30, ctx.f("range"), ctx.caster());
        if (ctx.i("from_dragon") > 0) {
            Vec3 flat = Fx.flat(look);
            Vec3 base = SpellKit.ground(ctx.level(), ctx.caster().position().add(flat.scale(2.2)));
            dragon = ctx.fx("earth_dragon_head").at(base).dir(flat).size(1.4f + ctx.tier() * 0.15f).life(firstT + count * interval + 50).spawn();
            dragonMouth = base.add(0, 2.6 + ctx.tier() * 0.2, 0).add(flat.scale(1.4));
            firstT += 10;
            Feel.shake(ctx.level(), base, 0.5f, 12);
        }
    }

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks();
        if (channel && ctx.released() && fired > 0) return false;
        if (channel && t > ctx.i("max_t", 80)) return false;
        if (t >= firstT && (t - firstT) % interval == 0 && fired < count) {
            shoot(ctx);
            fired++;
        }
        return fired < count || (channel && !ctx.released());
    }

    private void shoot(Ctx ctx) {
        Vec3 look = SpellKit.look(ctx);
        Vec3 from = dragonMouth != null ? dragonMouth : Origins.mouth(ctx.caster(), look).add(look.scale(0.4));
        float spread = ctx.f("spread");
        // a fan: each shot gets its own angle across the spread, alternating sides, with a little lift
        int k = fired;
        double side = count >= 999 ? Math.sin(k * 2.3) * 0.5 : (count == 1 ? 0 : (k / (double) (count - 1) - 0.5));
        double yaw = Math.toRadians(spread * side * 2);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-6) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 dir = look.scale(Math.cos(yaw)).add(right.scale(Math.sin(yaw))).add(0, Math.toRadians(spread) * 0.25 * Math.cos(k * 1.7), 0);
        if (dragonMouth != null) {
            LivingEntity aim = SpellKit.pick(ctx, look, ctx.f("range"), 25);
            Vec3 at = aim != null ? aim.position().add(0, aim.getBbHeight() * 0.5, 0) : ctx.eye().add(look.scale(20));
            dir = at.subtract(from).normalize().add(right.scale(Math.sin(yaw) * 0.6));
        }
        String shape = magma ? "magma_bullet" : ctx.s("shape");
        float radius = ctx.f("radius");
        double range = ctx.f("range") * ctx.range();
        SpellFx fx = ctx.fx(shape).at(from).size(radius).life(0).style(k).spawn();
        Proj p = new Proj(ctx, fx, from, dir, ctx.f("speed"), radius, range);
        p.element = ctx.jutsu().category();
        p.home = ctx.f("home");
        if (p.home > 0 && !targets.isEmpty()) p.homing = targets.get(k % targets.size());
        float damage = ctx.tiered("damage"), blast = ctx.f("blast");
        int burn = ctx.i("burn_t");
        boolean fire = ctx.i("ignite") > 0 || magma || ctx.i("burn_t") > 0;
        int slowT = ctx.i("slow_t", 0), slowAmp = ctx.i("slow", 1);
        boolean pools = ctx.i("magma") > 0;
        String burst = switch (shape) {
            case "ember", "magma_bullet" -> "ember_burst";
            case "mud_bullet" -> "mud_burst";
            case "clay_bird", "clay_spider" -> "clay_blast";
            case "bone_bullet" -> "bone_shatter";
            case "iron_sand" -> "iron_sand_burst";
            case "ice_needle" -> "ice_shatter";
            case "quicklime" -> "quicklime_set";
            case "lava_glob" -> "lava_splash";
            case "fox_fire" -> "fox_burst";
            case "blue_fire" -> "blue_burst";
            case "acid_bubble" -> "slime_burst";
            case "laser" -> "bolt_burst";
            default -> "air_burst";
        };
        p.onBurst = pr -> {
            int chill = ctx.i("chill_t", 0), rootT = ctx.i("root_t", 0), poisonT = ctx.i("poison_t", 0);
            for (LivingEntity e : Blast.burst(ctx, pr.pos, blast, magma ? damage * 1.3f : damage, 0.6f)) {
                if (fire) e.igniteForTicks(burn > 0 ? burn : 60);
                if (rootT > 0) Cc.root(ctx, e, rootT);
                if (poisonT > 0) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, poisonT, 0));
                if (chill > 0) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, chill, 1));
                if (slowT > 0) {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, slowT, slowAmp));
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, slowT, 1));
                }
            }
            if (pools) com.tylermessick.shinobipath.move.shippuden.LavaKit.pool(ctx, pr.pos, Math.max(1f, blast * 0.7f));
            if (fire && ctx.i("ignite") > 0) Blast.ignite(ctx, pr.pos, Math.max(1f, blast * 0.6f), 120);
            ctx.fx(burst).at(pr.pos).dir(pr.vel).size(Math.max(0.6f, blast)).life(16).spawn();
            ctx.sound("impact", pr.pos, 0.7f, 1.2f + (pr.fx.getId() % 5) * 0.05f);
        };
        ctx.sound("cast", from, 0.6f, 1.3f + (k % 4) * 0.08f);
        p.start();
        if (dragon != null) dragon.setStyle(k + 1);
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (dragon != null && !dragon.isRemoved()) dragon.setLife(dragon.tickCount + 20);
    }
}
