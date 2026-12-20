package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Body Flicker: vanish and reappear up to {@code distance} blocks along your look, stopping short of walls. */
public final class FlickerExec implements MoveExecutor {
    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        Vec3 look = SpellKit.look(ctx);
        Vec3 flat = Fx.flat(look);
        Vec3 dir = look.y > 0.35 ? look : flat;
        double dist = ctx.tiered("distance");
        Vec3 from = c.position().add(0, 0.6, 0);
        BlockHitResult hit = SpellKit.clip(ctx.level(), from, from.add(dir.scale(dist)), c);
        Vec3 end = hit == null || hit.getType() == HitResult.Type.MISS ? from.add(dir.scale(dist)) : hit.getLocation().subtract(dir.scale(0.7));
        Vec3 land = end.subtract(0, 0.6, 0);
        BlockPos bp = BlockPos.containing(land);
        if (!ctx.level().getBlockState(bp).getCollisionShape(ctx.level(), bp).isEmpty()) land = land.add(0, 1, 0);
        ctx.fx("dash_blur").at(c.position()).dir(dir).len((float) land.distanceTo(c.position())).size(1f).life(10).spawn();
        ctx.fx("smoke_puff").at(c.position().add(0, 0.9, 0)).size(0.8f).life(10).spawn();
        Fx.teleport(c, land);
        c.fallDistance = 0;
        ctx.fx("smoke_puff").at(land.add(0, 0.9, 0)).size(0.6f).life(8).spawn();
        ctx.sound("cast", land, 0.8f, 1.5f);
    }

    @Override
    public boolean tick(Ctx ctx) { return false; }
}
