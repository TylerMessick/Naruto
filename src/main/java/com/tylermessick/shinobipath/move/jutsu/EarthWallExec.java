package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Earth Wall and Mud Wall Rampart (placed): while the key is held a ghost outline shows where the wall will stand,
 * across the aim; on release the wall rises row by row out of the ground, lifting anyone standing where it grows.
 * Earth Wall is built from the ground it rises from; the Rampart rises as mud and hardens into stone after harden_t.
 * Both crumble back after life_t. Params: width, height, life_t, range, rampart, harden_t.
 */
public final class EarthWallExec implements MoveExecutor {
    private SpellFx ghost;
    private Vec3 base, along;
    private int width, height, row;

    private void aim(Ctx ctx) {
        Vec3 look = SpellKit.look(ctx);
        Vec3 flat = Fx.flat(look);
        Vec3 p = Fx.lookPoint(ctx.caster(), look, ctx.f("range", 10));
        if (p.distanceTo(ctx.caster().position()) < 2.5) p = ctx.caster().position().add(flat.scale(3));
        base = SpellKit.ground(ctx.level(), p);
        along = new Vec3(-flat.z, 0, flat.x);
        width = Math.round(ctx.tiered("width"));
        height = Math.round(ctx.tiered("height"));
    }

    @Override
    public void chargeTick(Ctx ctx) {
        aim(ctx);
        if (ghost == null) {
            ghost = ctx.fx("wall_ghost").at(base).dir(along).size(width).len(height).life(0).spawn();
            ctx.onCleanup(ghost::discard);
        }
        ghost.setPos(base);
        ghost.setDir(along);
    }

    @Override
    public void start(Ctx ctx) {
        aim(ctx);
        if (ghost != null) { ghost.discard(); ghost = null; }
        Feel.shake(ctx.level(), base, 0.7f, 16);
        ctx.fx("earth_rise").at(base).dir(along).size(width).len(height).life(height * 2 + 20).spawn();
    }

    @Override
    public boolean tick(Ctx ctx) {
        int t = ctx.activeTicks() - ctx.contactTick();
        if (t < 0) return true;
        if (row >= height) return false;
        if (t % 2 != 0) return true;
        boolean rampart = ctx.i("rampart") > 0;
        int life = Math.round(ctx.tiered("life_t"));
        BlockPos b0 = BlockPos.containing(base);
        BlockState ground = ctx.level().getBlockState(b0.below());
        BlockState mat = rampart ? Blocks.MUD.defaultBlockState() : material(ground);
        Map<BlockPos, BlockState> put = new LinkedHashMap<>();
        for (int i = -width / 2; i <= width / 2; i++) {
            Vec3 c = base.add(along.scale(i));
            BlockPos col = BlockPos.containing(c.x, base.y, c.z);
            BlockPos at = col.above(row);
            if (!ctx.level().getBlockState(at).canBeReplaced()) continue;
            put.put(at, mat);
            if (rampart && row < 2) put.put(at.relative(net.minecraft.core.Direction.getNearest(along.z, 0, -along.x)), mat);
        }
        TerrainChange.set(ctx.level(), put, modeOn(), ctx.caster(), 0f, life);
        for (BlockPos p : put.keySet()) {
            for (LivingEntity e : ctx.level().getEntitiesOfClass(LivingEntity.class, new AABB(p))) {
                Fx.teleport(e, new Vec3(e.getX(), p.getY() + 1.05, e.getZ()));
            }
        }
        if (row % 2 == 0) ctx.sound("travel", base.add(0, row, 0), 1.2f, 0.6f + row * 0.05f);
        row++;
        if (row >= height && rampart) {
            int harden = ctx.i("harden_t", 60);
            Map<BlockPos, BlockState> stone = new LinkedHashMap<>();
            for (BlockPos p : put.keySet()) stone.put(p, Blocks.STONE.defaultBlockState());
            ctx.schedule(harden, () -> harden(ctx, life - harden));
        }
        return row < height;
    }

    /** The rampart's mud turns to stone where it still stands. */
    private void harden(Ctx ctx, int life) {
        Map<BlockPos, BlockState> stone = new LinkedHashMap<>();
        int r = width / 2 + 2;
        BlockPos c = BlockPos.containing(base);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, 0, -r), c.offset(r, height + 1, r))) {
            if (ctx.level().getBlockState(p).is(Blocks.MUD)) stone.put(p.immutable(), Blocks.PACKED_MUD.defaultBlockState());
        }
        TerrainChange.set(ctx.level(), stone, modeOn(), ctx.caster(), 0f, Math.max(20, life));
        ctx.sound("impact", base.add(0, height * 0.5, 0), 1f, 0.5f);
    }

    /** Walls always rise (they are defences), and always go back: temporary unless the server keeps changes. */
    static TerrainChange.Mode modeOn() {
        TerrainChange.Mode m = TerrainChange.Mode.config();
        return m == TerrainChange.Mode.OFF ? TerrainChange.Mode.TEMPORARY : m == TerrainChange.Mode.PERMANENT ? TerrainChange.Mode.TEMPORARY : m;
    }

    /** What the ground raises: its own rock or soil, else stone. */
    static BlockState material(BlockState ground) {
        if (ground.is(BlockTags.DIRT) || ground.is(Blocks.GRASS_BLOCK)) return Blocks.COARSE_DIRT.defaultBlockState();
        if (ground.is(BlockTags.SAND)) return Blocks.SANDSTONE.defaultBlockState();
        if (ground.is(BlockTags.BASE_STONE_OVERWORLD)) return Blocks.COBBLESTONE.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (ghost != null) ghost.discard();
    }
}
