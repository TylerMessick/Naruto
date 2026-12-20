package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.jutsu.Proj;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Demonic Ice Mirrors: panels of ice rise around the target; the caster slips from mirror to mirror and throws a fan
 * of needles from each. Ends when the volleys are spent, the target falls, or the caster is far away.
 * Params: range, mirrors, volleys, damage, life_t.
 */
public final class IceMirrorsExec implements MoveExecutor {
    private LivingEntity t;
    private Vec3[] spots;
    private int volley, volleys;

    @Override
    public void start(Ctx ctx) {
        t = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("range"), 25);
        if (t == null) return;
        int n = Math.round(ctx.tiered("mirrors"));
        volleys = Math.round(ctx.tiered("volleys"));
        Vec3 c = t.position();
        spots = new Vec3[n];
        Map<BlockPos, BlockState> ice = new HashMap<>();
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 at = c.add(d.scale(4.5));
            spots[i] = c.add(d.scale(3.6));
            Vec3 side = d.cross(new Vec3(0, 1, 0));
            for (int w = -1; w <= 1; w++)
                for (int h = 0; h < 4; h++) {
                    BlockPos bp = BlockPos.containing(at.add(side.scale(w * 0.7)).add(0, h, 0));
                    if (ctx.level().getBlockState(bp).canBeReplaced()) ice.put(bp, Blocks.PACKED_ICE.defaultBlockState());
                }
        }
        TerrainChange.set(ctx.level(), ice, TerrainChange.Mode.TEMPORARY, ctx.caster(), 0, ctx.i("life_t", 200));
        ctx.sound("cast", c, 1.2f, 0.6f);
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (t == null || !t.isAlive() || volley >= volleys || ctx.caster().distanceTo(t) > 32) return false;
        if (ctx.activeTicks() % 12 != 6) return true;
        LivingEntity c = ctx.caster();
        Vec3 s = spots[(volley * 3) % spots.length];
        Fx.teleport(c, s);
        c.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
        c.fallDistance = 0;
        Vec3 from = c.getEyePosition().add(0, -0.3, 0);
        for (int k = -1; k <= 1; k++) {
            Vec3 dir = t.getEyePosition().add(0, -0.4, 0).subtract(from).normalize().yRot(k * 0.08f);
            SpellFx fx = ctx.fx("ice_needle").at(from).size(0.2f).life(0).style(volley * 3 + k).spawn();
            Proj p = new Proj(ctx, fx, from, dir, 2.6, 0.2f, 24);
            p.element = "rare";
            float dmg = ctx.tiered("damage") * ctx.power();
            p.onEntity = (pr, e) -> {
                Hit.strike(ctx, e, dmg, Hit.PROJECTILE);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            };
            p.onBurst = pr -> ctx.fx("ice_shatter").at(pr.pos).size(0.5f).life(12).spawn();
            p.start();
        }
        ctx.sound("travel", from, 0.6f, 1.6f);
        volley++;
        return true;
    }
}
