package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.entity.clone.CloneEntity;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.registry.SpEntities;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Demonic Illusion: Mist Servant (genjutsu): phantom copies of you rise through a mist around the target. Mobs nearby
 * turn on the phantoms; a player target reels (nausea and slowness) unless their Sharingan or Byakugan is open.
 * Params: range, count, life_t, radius, confuse_t.
 */
public final class MistServantExec implements MoveExecutor {
    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        if (ctx.activeTicks() < ctx.contactTick()) return true;
        if (!(ctx.caster() instanceof Player p)) return false;
        LivingEntity t = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("range"), 20);
        Vec3 c = t != null ? t.position() : Fx.lookPoint(p, ctx.f("range"));
        int n = Math.round(ctx.tiered("count"));
        int life = Math.round(ctx.tiered("life_t"));
        List<CloneEntity> phantoms = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + ctx.random().nextDouble() * 0.5;
            Vec3 at = SpellKit.ground(ctx.level(), c.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6));
            CloneEntity ph = SpEntities.CLONE.get().create(ctx.level());
            if (ph == null) continue;
            ph.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-(c.x - at.x), c.z - at.z)), 0);
            ph.setup(p, true, life, 0, ctx.jutsu().id());
            ctx.level().addFreshEntity(ph);
            ctx.own(ph);
            phantoms.add(ph);
            ctx.fx("smoke_puff").at(at.add(0, 0.9, 0)).size(1.1f).life(18).spawn();
        }
        ctx.fx("mind_wave").at(c.add(0, 1, 0)).size(2.5f).life(20).spawn();
        if (!phantoms.isEmpty()) {
            for (Mob m : ctx.level().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(c, c).inflate(ctx.f("radius")))) {
                m.setTarget(phantoms.get(ctx.random().nextInt(phantoms.size())));
            }
        }
        if (t instanceof Player tp && !Eyes.resistsGenjutsu(tp)) {
            int cf = ctx.i("confuse_t", 80);
            Fx.effect(tp, MobEffects.CONFUSION, cf + 40, 0);
            Fx.effect(tp, MobEffects.MOVEMENT_SLOWDOWN, cf, 1);
        }
        ctx.sound("cast", c, 1f, 0.8f);
        return false;
    }
}
