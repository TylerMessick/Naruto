package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Explosive Tag Formation (placed): while held, paper outlines show where the tags will land around the aimed spot;
 * on release the tags are thrown and stick to the ground. After arm_t they are live: the first enemy to step among
 * them sets all of them off in a chain. Unused tags go off by themselves after a minute.
 * Params: tags, damage, radius, arm_t.
 */
public final class TagFormationExec implements MoveExecutor {
    private SpellFx ghost;
    private Vec3 center;

    private Vec3 aim(Ctx ctx) {
        Vec3 p = Fx.lookPoint(ctx.caster(), SpellKit.look(ctx), 14);
        return SpellKit.ground(ctx.level(), p);
    }

    @Override
    public void chargeTick(Ctx ctx) {
        center = aim(ctx);
        if (ghost == null) {
            ghost = ctx.fx("tag_ghost").at(center).size(2.6f).style(Math.round(ctx.tiered("tags"))).life(0).spawn();
            ctx.onCleanup(ghost::discard);
        }
        ghost.setPos(center);
    }

    @Override
    public void start(Ctx ctx) {
        center = aim(ctx);
        if (ghost != null) { ghost.discard(); ghost = null; }
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (ctx.activeTicks() < ctx.contactTick()) return true;
        int n = Math.round(ctx.tiered("tags"));
        float radius = ctx.f("radius", 2.5f), dmg = ctx.tiered("damage");
        List<Vec3> spots = new ArrayList<>();
        List<SpellFx> tags = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + ctx.seed() * 0.1;
            double rr = i == 0 ? 0 : 2.6;
            Vec3 p = SpellKit.ground(ctx.level(), center.add(Math.cos(a) * rr, 0.5, Math.sin(a) * rr));
            spots.add(p);
            tags.add(ctx.fx("paper_tag").at(p).size(0.5f).style(i).life(1300).spawn());
        }
        ctx.sound("cast", center, 0.8f, 1.4f);
        int arm = ctx.i("arm_t", 20);
        boolean[] blown = {false};
        Runnable boom = () -> {
            if (blown[0]) return;
            blown[0] = true;
            for (int i = 0; i < spots.size(); i++) {
                Vec3 p = spots.get(i);
                SpellFx t = tags.get(i);
                ctx.schedule(i * 2, () -> {
                    t.discard();
                    Blast.burst(ctx, p.add(0, 0.5, 0), radius, dmg, 1.4f);
                    ctx.fx("fire_burst").at(p.add(0, 0.6, 0)).size(radius * 0.9f).life(26).spawn();
                    Blast.decal(ctx, "scorch", p, radius * 0.8f, 300);
                    ctx.sound("impact", p, 1.2f, 0.9f + (float) Math.abs(p.x % 1) * 0.1f);
                    Feel.shake(ctx.level(), p, 0.5f, 12);
                });
            }
        };
        ctx.repeat(4, 1200 / 4, i -> {
            if (blown[0] || i * 4 < arm) return;
            for (LivingEntity e : ctx.around(center, 3.6)) {
                if (Clones.sameSide(ctx.caster(), e)) continue;
                boom.run();
                return;
            }
        });
        ctx.schedule(1220, boom);
        return false;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (ghost != null) ghost.discard();
    }
}
