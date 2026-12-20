package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Kirin: only under rain or a thunderstorm. The caster raises a hand to the clouds and brings it down; a beast of
 * lightning pours out of the storm onto the target and the strike tears up the ground. Params: damage, radius,
 * range, drop_t, needs_storm.
 */
public final class KirinExec implements MoveExecutor {
    private Vec3 at;
    private int strikeT = -1;

    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        if (!caster.level().isRainingAt(caster.blockPosition().above(2)) && !caster.level().isThundering() && !caster.level().isRaining())
            return CastPipeline.Reject.NEEDS;
        return CastPipeline.Reject.NONE;
    }

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks();
        if (at == null && t >= ctx.contactTick() - 8) {
            Vec3 look = SpellKit.look(ctx);
            LivingEntity target = SpellKit.pick(ctx, look, ctx.f("range"), 15);
            Vec3 p = target != null ? target.position() : Fx.lookPoint(ctx.caster(), ctx.f("range"));
            at = SpellKit.ground(ctx.level(), p);
            strikeT = t + ctx.i("drop_t", 20);
            ctx.fx("kirin").at(at).size(ctx.tiered("radius")).len(ctx.i("drop_t", 20)).life(ctx.i("drop_t", 20) + 40).spawn();
            ctx.sound("cast", at, 3f, 0.6f);
        }
        if (at != null && t == strikeT) {
            float r = ctx.tiered("radius");
            Blast.burst(ctx, at.add(0, 1, 0), r, ctx.tiered("damage"), 2.2f, Hit.PIERCE);
            for (int i = 0; i < 3; i++) {
                LightningBolt b = EntityType.LIGHTNING_BOLT.create(ctx.level());
                if (b == null) continue;
                b.moveTo(at.add((i - 1) * r * 0.4, 0, ((i * 7) % 3 - 1) * r * 0.4));
                b.setVisualOnly(true);
                ctx.level().addFreshEntity(b);
            }
            RasenganExec.crater(ctx, at, r * 0.45f);
            Blast.decal(ctx, "scorch", at, r, 400);
            Feel.shake(ctx.level(), at, 2.5f, r * 5 + 20);
        }
        return at == null || t < strikeT + 4;
    }
}
