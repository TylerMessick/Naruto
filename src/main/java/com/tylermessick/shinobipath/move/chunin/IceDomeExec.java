package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.Clones;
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
 * Hidden Mist Ice Dome: a freezing mist rolls out and a shell of ice closes over the area around the caster. Every
 * enemy inside freezes slowly (damage every {@code every_t} and heavy slowness) until the dome melts.
 * Params: radius, damage, every_t, life_t.
 */
public final class IceDomeExec implements MoveExecutor {
    private Vec3 c;
    private float r;

    @Override
    public void start(Ctx ctx) {
        c = ctx.caster().position();
        r = ctx.tiered("radius");
        int life = ctx.i("life_t", 200);
        Map<BlockPos, BlockState> ice = new HashMap<>();
        int R = (int) Math.ceil(r);
        for (int x = -R; x <= R; x++)
            for (int y = 0; y <= R; y++)
                for (int z = -R; z <= R; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d > r - 0.5 && d <= r + 0.5) {
                        BlockPos bp = BlockPos.containing(c.add(x, y, z));
                        if (ctx.level().getBlockState(bp).canBeReplaced()) ice.put(bp, (x + y + z) % 3 == 0 ? Blocks.ICE.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState());
                    }
                }
        TerrainChange.set(ctx.level(), ice, TerrainChange.Mode.TEMPORARY, ctx.caster(), 0, life);
        ctx.fx("smoke_cloud").at(c).size(r * 0.9f).life(life).spawn();
        ctx.sound("cast", c, 1.4f, 0.6f);
    }

    @Override
    public boolean tick(Ctx ctx) {
        int every = Math.max(1, ctx.i("every_t", 20));
        if (ctx.activeTicks() % every == 0) {
            for (LivingEntity e : Fx.around(ctx.level(), c.add(0, 1, 0), r, ctx.caster())) {
                if (Clones.sameSide(ctx.caster(), e)) continue;
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, every + 10, 2));
                e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40, e.getTicksFrozen() + every * 3));
            }
        }
        return ctx.activeTicks() < ctx.i("life_t", 200);
    }
}
