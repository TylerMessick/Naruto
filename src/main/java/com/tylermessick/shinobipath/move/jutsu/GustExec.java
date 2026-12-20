package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/**
 * Great Breakthrough: on the palm push, a blast of wind fills a widening cone in front of the caster, throwing back
 * creatures, items and arrows, and breaking up jutsu projectiles inside it. Params: length, width, damage, knock,
 * clear_projectiles.
 */
public final class GustExec implements MoveExecutor {
    private boolean done;

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        if (done || ctx.activeTicks() < ctx.contactTick()) return !done;
        done = true;
        Vec3 look = SpellKit.look(ctx);
        Vec3 from = Origins.palms(ctx);
        float len = ctx.tiered("length") * ctx.range(), width = ctx.tiered("width");
        float dmg = ctx.tiered("damage"), knock = ctx.tiered("knock");
        ctx.fx("gust").at(from).dir(look).len(len).size(width).life(26).spawn();
        Feel.shake(ctx.level(), from, 0.45f, 10);
        AABB box = new AABB(from, from.add(look.scale(len))).inflate(width * 0.6);
        for (Entity e : ctx.level().getEntities(ctx.caster(), box)) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(from);
            double along = rel.dot(look);
            if (along < 0 || along > len) continue;
            double lateral = rel.subtract(look.scale(along)).length();
            if (lateral > width * 0.5 * (0.3 + 0.7 * along / len) + 0.8) continue;
            float f = (float) (1 - 0.5 * along / len);
            if (e instanceof LivingEntity le) {
                if (Clones.sameSide(ctx.caster(), le)) continue;
                ctx.hit(le, dmg * f);
                SpellKit.shove(le, look.scale(knock * f).add(0, 0.35 * f, 0));
            } else if (e instanceof ItemEntity || e instanceof Projectile) {
                e.setDeltaMovement(look.scale(1.2 * f).add(0, 0.2, 0));
                e.hurtMarked = true;
            }
        }
        if (ctx.i("clear_projectiles") > 0) {
            for (Proj p : new ArrayList<>(Proj.LIVE)) {
                if (p.ctx.caster() == ctx.caster()) continue;
                Vec3 rel = p.pos.subtract(from);
                double along = rel.dot(look);
                if (along < 0 || along > len || rel.subtract(look.scale(along)).length() > width * 0.6 + 1) continue;
                // fire meets wind head on: fire wins (it feeds on the gust) and comes through
                if ("fire".equals(p.element)) continue;
                p.burstNow();
            }
        }
        return false;
    }
}
