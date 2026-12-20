package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.jutsu.Feel;
import com.tylermessick.shinobipath.move.jutsu.Proj;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Eight Trigrams Palm Rotation: a spinning dome of chakra around the caster for {@code spin_t} ticks. It throws back
 * and hurts everything it touches once, and deflects arrows, thrown tools and jutsu projectiles that reach it.
 */
public final class RotationExec implements MoveExecutor {
    private SpellFx dome;
    private final Set<Integer> hit = new HashSet<>();

    @Override
    public void start(Ctx ctx) {
        float r = ctx.tiered("radius");
        dome = ctx.fx("rotation_dome").follow(ctx.caster()).size(r).life(ctx.i("spin_t", 24) + 6).spawn();
        Feel.shake(ctx.level(), ctx.caster().position(), 0.7f, r * 3);
    }

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        float r = ctx.tiered("radius");
        Vec3 o = c.position().add(0, 0.8, 0);
        c.setYRot(c.getYRot() + 40);
        c.setDeltaMovement(c.getDeltaMovement().multiply(0, 1, 0));
        for (LivingEntity e : Fx.around(ctx.level(), o, r, c)) {
            if (!hit.add(e.getId())) continue;
            Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.MELEE);
            Fx.knock(e, e.position().subtract(c.position()), ctx.f("knock", 2.6f));
        }
        for (Entity e : ctx.level().getEntities(c, new AABB(o, o).inflate(r + 1), x -> x instanceof Projectile)) {
            Vec3 away = e.position().subtract(o).normalize();
            e.setDeltaMovement(away.scale(Math.max(0.6, e.getDeltaMovement().length())));
        }
        for (Proj p : Proj.LIVE) {
            if (p.ctx.caster() != c && p.alive && p.pos.distanceTo(o) < r + 0.5) p.burstNow();
        }
        return ctx.activeTicks() < ctx.i("spin_t", 24);
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (dome != null && !dome.isRemoved()) dome.discard();
    }
}
