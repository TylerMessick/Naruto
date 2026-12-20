package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One projectile, released on the cast clip's contact frame: Great Fireball (a slow sphere that bursts and sets the
 * ground alight), Vacuum Blade (a fast crescent that cuts through everything in its line, plants included) and Water
 * Shark Bomb (a homing shark that bites and drinks the target's chakra). Params: shape, speed, radius, damage, blast,
 * range, home, pierce, ignite, burn_t, knock, drain, cut_plants.
 */
public final class ProjectileExec implements MoveExecutor {
    private boolean fired;

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        if (!fired && ctx.activeTicks() >= ctx.contactTick()) {
            fired = true;
            fire(ctx);
        }
        return !fired;
    }

    static void fire(Ctx ctx) {
        String shape = ctx.s("shape");
        Vec3 look = SpellKit.look(ctx);
        Vec3 from = switch (shape) {
            case "crescent" -> ctx.caster().position().add(0, 1.2 * ctx.caster().getScale(), 0).add(look.scale(1.0));
            default -> Origins.mouth(ctx.caster(), look).add(look.scale(ctx.tiered("radius") * 0.9));
        };
        float radius = ctx.tiered("radius");
        double range = ctx.f("range") * ctx.range();
        SpellFx fx = ctx.fx(shape).at(from).size(radius).len((float) range).life(0).spawn();
        Proj p = new Proj(ctx, fx, from, look, ctx.f("speed"), radius, range);
        p.element = ctx.jutsu().category();
        p.pierce = ctx.i("pierce") > 0;
        p.home = ctx.f("home");
        if (p.home > 0) p.homing = SpellKit.pick(ctx, look, range, 10);
        float damage = ctx.tiered("damage");
        float blast = ctx.tiered("blast");
        float knock = ctx.params().has("knock") ? ctx.f("knock") : 1.2f;
        ctx.sound("travel", from, 1.2f, 0.8f);
        switch (shape) {
            case "crescent" -> {
                p.onEntity = (pr, e) -> {
                    ctx.hit(e, damage, Hit.PIERCE);
                    SpellKit.shove(e, pr.vel.normalize().scale(0.6).add(0, 0.2, 0));
                    ctx.fx("air_cut").at(e.position().add(0, e.getBbHeight() * 0.5, 0)).dir(pr.vel).size(radius).life(10).spawn();
                };
                if (ctx.i("cut_plants") > 0) p.onFly = pr -> cutPlants(ctx, pr.pos, pr.radius);
                p.onBurst = pr -> {
                    ctx.fx("air_cut").at(pr.pos).dir(pr.vel).size(radius * 1.3f).life(12).spawn();
                    ctx.sound("impact", pr.pos, 1f, 1.3f);
                };
            }
            case "shark" -> {
                float drain = ctx.tiered("drain");
                p.onEntity = (pr, e) -> {
                    if (e instanceof Player tp) {
                        ShinobiData td = tp.getData(ModAttachments.SHINOBI);
                        float took = Math.min(td.chakra, drain);
                        td.chakra -= took;
                        if (ctx.data() != null) ctx.data().chakra += took * 0.5f;
                    }
                };
                p.onBurst = pr -> {
                    Blast.burst(ctx, pr.pos, blast, damage, knock);
                    Blast.douse(ctx, pr.pos, blast + 1);
                    ctx.fx("water_burst").at(pr.pos).dir(pr.vel).size(blast).life(26).spawn();
                    ctx.sound("impact", pr.pos, 1.4f, 0.8f);
                    Feel.shake(ctx.level(), pr.pos, 0.5f, 14);
                };
            }
            case "air_bullet" -> p.onBurst = pr -> {
                Blast.burst(ctx, pr.pos, blast, damage, knock);
                ctx.fx("air_burst").at(pr.pos).dir(pr.vel).size(blast).life(18).spawn();
                ctx.sound("impact", pr.pos, 1.4f, 0.9f);
                Feel.shake(ctx.level(), pr.pos, 0.6f, 18);
            };
            case "storm_dragon" -> p.onBurst = pr -> {
                for (LivingEntity e : Blast.burst(ctx, pr.pos, blast, damage, knock))
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                ctx.fx("bolt_burst").at(pr.pos).dir(pr.vel).size(blast).life(18).spawn();
                ctx.fx("water_burst").at(pr.pos).dir(pr.vel).size(blast * 0.8f).life(20).spawn();
                ctx.sound("impact", pr.pos, 1.6f, 1.1f);
                Feel.shake(ctx.level(), pr.pos, 0.8f, 20);
            };
            default -> { // fireball
                int burn = ctx.i("burn_t");
                p.onEntity = (pr, e) -> e.igniteForTicks(burn);
                p.onBurst = pr -> {
                    for (LivingEntity e : Blast.burst(ctx, pr.pos, blast, damage, knock)) e.igniteForTicks(burn);
                    if (ctx.i("ignite") > 0) Blast.ignite(ctx, pr.pos, blast * 0.8f, 160);
                    Blast.decal(ctx, "scorch", pr.pos, blast * 0.9f, 300);
                    ctx.fx("fire_burst").at(pr.pos).dir(pr.vel).size(blast).life(30).spawn();
                    ctx.sound("impact", pr.pos, 1.6f, 0.9f);
                    Feel.shake(ctx.level(), pr.pos, 0.6f + blast * 0.08f, 16 + blast * 2);
                };
            }
        }
        p.start();
    }

    /** Leaves, grass and flowers in the blade's path are cut (and grow back with the usual temporary restore). */
    static void cutPlants(Ctx ctx, Vec3 at, float r) {
        List<BlockPos> cut = new ArrayList<>();
        int ir = (int) Math.ceil(r);
        BlockPos c = BlockPos.containing(at);
        for (BlockPos bp : BlockPos.betweenClosed(c.offset(-ir, -ir, -ir), c.offset(ir, ir, ir))) {
            if (bp.distToCenterSqr(at) > r * r) continue;
            BlockState s = ctx.level().getBlockState(bp);
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.REPLACEABLE_BY_TREES) || s.is(BlockTags.FLOWERS)) cut.add(bp.immutable());
        }
        if (!cut.isEmpty()) TerrainChange.apply(ctx.level(), cut, TerrainChange.Mode.config(), ctx.caster(), 0.3f);
    }
}
