package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Roster gaps from the GDD, filled in the polish pass: Chakra Scalpel, Shadow Shuriken, Tree Binding Death, Sea of
 * Shadows, Barrier Formation (a box, not a dome), the Sharingan's three-tomoe genjutsu, Vacuum Palm, Twin Lion Fists,
 * Dance of the Clematis and the C2 dragon.
 */
public final class WarExecs12 {
    private WarExecs12() {}

    public static void register() {
        Executors.register("scalpel", Scalpel::new);
        Executors.register("shadow_shuriken", ShadowShuriken::new);
        Executors.register("tree_bind", TreeBind::new);
        Executors.register("sea_shadows", SeaShadows::new);
        Executors.register("barrier_box", BarrierBox::new);
        Executors.register("tomoe_genjutsu", TomoeGenjutsu::new);
        Executors.register("vacuum_palm", VacuumPalm::new);
        Executors.register("twin_lion", TwinLion::new);
        Executors.register("clematis", Clematis::new);
        Executors.register("c2_dragon", C2Dragon::new);
    }

    static LivingEntity aim(Ctx ctx, float range) {
        LivingEntity t = Fx.lookTarget(ctx.caster(), ctx.look(), range);
        if (t == null && ctx.target() instanceof LivingEntity l && l.isAlive() && l.distanceTo(ctx.caster()) <= range + 1) t = l;
        return t;
    }

    /** Medical: a chakra blade on the fingertips that cuts muscle under the skin. */
    public static final class Scalpel implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            ctx.fx("scalpel_hands").follow(c).size(1f).life(12).spawn();
            LivingEntity t = aim(ctx, ctx.f("range", 3.5f));
            if (t != null) {
                Hit.strike(ctx, t, ctx.tiered("damage") * ctx.power(), Hit.MELEE, Hit.PIERCE);
                int life = (int) ctx.tiered("cut_t");
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, life, 1));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, life, 1));
                ctx.fx("scalpel_cut").at(t.position().add(0, t.getBbHeight() * 0.6, 0)).dir(ctx.look()).size(1f).life(10).spawn();
            }
            ctx.sound("cast", c.position(), 0.8f, 1.6f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** A big shuriken with a second one hidden in its shadow, which strikes a beat after the first. */
    public static final class ShadowShuriken implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float range = ctx.tiered("range");
            Vec3 from = ctx.eye(), to = Fx.rayEnd(c, ctx.look(), range);
            float dmg = ctx.tiered("damage") * ctx.power();
            ctx.fx("shadow_shuriken").at(from).dir(ctx.look()).len((float) from.distanceTo(to)).size(1f).life(10).spawn();
            for (LivingEntity e : Fx.line(ctx.level(), from, to, 1.0, c)) Hit.strike(ctx, e, dmg, Hit.PROJECTILE);
            ctx.schedule(6, () -> {
                ctx.fx("shadow_shuriken").at(from).dir(ctx.look()).len((float) from.distanceTo(to)).size(0.7f).life(10).spawn();
                for (LivingEntity e : Fx.line(ctx.level(), from, to, 1.0, c)) Hit.strike(ctx, e, dmg * ctx.f("hidden_mult", 0.8f), Hit.PROJECTILE);
                ctx.sound("travel", c.position(), 0.8f, 1.4f);
            });
            ctx.sound("cast", c.position(), 1f, 1f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Genjutsu: the target sees a tree grow around them and cannot move while it squeezes. */
    public static final class TreeBind implements MoveExecutor {
        LivingEntity t;
        int left;

        @Override
        public void start(Ctx ctx) {
            t = aim(ctx, ctx.tiered("range"));
            ctx.sound("cast", ctx.caster().position(), 1f, 0.7f);
            if (t == null) return;
            left = (int) ctx.tiered("life_t");
            Fx.root(t, left);
            t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, left + 20, 0, false, false));
            ctx.fx("tree_bind").follow(t).size(1f).life(left).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (t == null || !t.isAlive() || --left <= 0) return false;
            if (left % 20 == 0) Hit.strike(ctx, t, ctx.tiered("damage") * ctx.power(), Hit.RAW);
            return true;
        }
    }

    /** Genjutsu: everyone around you sinks into a black sea. Mobs panic and lose you; players go dark and slow. */
    public static final class SeaShadows implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float r = ctx.tiered("radius");
            int life = (int) ctx.tiered("life_t");
            for (LivingEntity e : Fx.around(ctx.level(), c.position(), r, c)) {
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, life, 0, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, life, 2, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, life, 0, false, false));
                if (!(e instanceof Player)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, life, 0, false, false));
                    if (e instanceof Mob m) m.setTarget(null);
                    Fx.knock(e, e.position().subtract(c.position()).multiply(1, 0, 1).normalize().add(0, 0.2, 0), 0.8);
                }
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
            }
            ctx.fx("sea_shadows").at(c.position()).size(r).life(40).spawn();
            ctx.sound("cast", c.position(), 1.2f, 0.5f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Fuinjutsu: a square barrier of violet walls around you. Nothing walks in or out until it fades. */
    public static final class BarrierBox implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int r = (int) ctx.tiered("radius"), h = (int) ctx.f("height", 5f);
            BlockPos o = c.blockPosition();
            BlockState wall = Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), edge = Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();
            Map<BlockPos, BlockState> box = new HashMap<>();
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                boolean side = Math.abs(x) == r || Math.abs(z) == r;
                for (int y = 0; y <= h; y++) {
                    boolean roof = y == h;
                    if (!side && !roof) continue;
                    BlockPos p = o.offset(x, y, z);
                    if (!ctx.level().getBlockState(p).isAir()) continue;
                    boolean corner = (Math.abs(x) == r && Math.abs(z) == r) || (roof && side);
                    box.put(p, corner ? edge : wall);
                }
            }
            TerrainChange.set(ctx.level(), box, TerrainChange.Mode.TEMPORARY, c, 0f, (int) ctx.tiered("life_t"));
            ctx.fx("barrier_flash").at(Vec3.atBottomCenterOf(o)).size(r).life(16).spawn();
            ctx.sound("cast", c.position(), 1f, 1.2f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Sharingan, three tomoe: meet its eyes and you freeze, sick and half-blind. */
    public static final class TomoeGenjutsu implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity t = aim(ctx, ctx.tiered("range"));
            ctx.sound("cast", ctx.caster().position(), 1f, 1.5f);
            if (t == null) return;
            int life = (int) ctx.tiered("life_t");
            Fx.root(t, life);
            t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, life + 60, 0, false, false));
            t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, life, 0, false, false));
            if (t instanceof Mob m) m.setTarget(null);
            ctx.fx("tomoe_stare").follow(t).size(1f).life(life).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Byakugan: a palm strike that sends a wall of air down the line. */
    public static final class VacuumPalm implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 from = ctx.eye(), to = Fx.rayEnd(c, ctx.look(), ctx.tiered("range"));
            for (LivingEntity e : Fx.line(ctx.level(), from, to, 1.4, c)) {
                Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.PROJECTILE);
                Fx.knock(e, ctx.look().add(0, 0.25, 0), ctx.tiered("knock"));
            }
            ctx.fx("vacuum_palm").at(from).dir(ctx.look()).len((float) from.distanceTo(to)).size(1f).life(10).spawn();
            ctx.sound("cast", c.position(), 1f, 1.3f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Byakugan: fists cloaked in lion-shaped chakra. Two blows that close the target's chakra points. */
    public static final class TwinLion implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            ctx.fx("lion_fists").follow(c).size(1f).life(20).spawn();
            LivingEntity t = aim(ctx, ctx.f("range", 4.5f));
            float dmg = ctx.tiered("damage") * ctx.power();
            if (t != null) {
                hit(ctx, t, dmg);
                ctx.schedule(8, () -> { if (t.isAlive() && t.distanceTo(c) < 6) hit(ctx, t, dmg); });
            }
            ctx.sound("cast", c.position(), 1f, 1f);
        }

        static void hit(Ctx ctx, LivingEntity t, float dmg) {
            Hit.strike(ctx, t, dmg, Hit.MELEE);
            Fx.knock(t, ctx.look().add(0, 0.2, 0), 0.9);
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) ctx.tiered("seal_t"), 1));
            if (t instanceof Player p) com.tylermessick.shinobipath.core.Chakra.drain(p, p.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI), ctx.f("drain", 25f));
            ctx.fx("lion_hit").at(t.position().add(0, t.getBbHeight() * 0.6, 0)).size(1f).life(10).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Dead Bone Pulse: leap high and come down spear-first. */
    public static final class Clematis implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 at = Fx.lookPoint(c, ctx.look(), ctx.tiered("range"));
            Vec3 d = at.subtract(c.position());
            c.setDeltaMovement(d.x * 0.16, 1.0, d.z * 0.16);
            c.hurtMarked = true;
            c.fallDistance = 0;
            ctx.fx("bone_spear").follow(c).size(1f).life(16).spawn();
            ctx.sound("cast", c.position(), 1f, 0.8f);
            ctx.schedule(16, () -> {
                c.fallDistance = 0;
                Vec3 land = c.position();
                for (LivingEntity e : Fx.around(ctx.level(), land, ctx.tiered("radius"), c)) {
                    Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.MELEE, Hit.PIERCE);
                    Fx.knock(e, e.position().subtract(land).multiply(1, 0, 1).normalize().add(0, 0.4, 0), 1.0);
                }
                ctx.fx("bone_spikes").at(land).size(ctx.tiered("radius")).life(30).spawn();
                ctx.sound("impact", land, 1f, 0.7f);
            });
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Explosion Release, C2: a clay dragon rises over you and drops three bombs on where you look. */
    public static final class C2Dragon implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            int bombs = (int) ctx.tiered("bombs");
            ctx.fx("c2_dragon").follow(c).size(1f).life(14 * bombs + 20).spawn();
            ctx.sound("cast", c.position(), 1f, 0.6f);
            for (int i = 0; i < bombs; i++) {
                int k = i;
                ctx.schedule(14 + i * 14, () -> {
                    if (!c.isAlive()) return;
                    Vec3 at = Fx.lookPoint(c, ctx.liveLook(), ctx.tiered("range")).add((k - 1) * 1.6, 0, ((k * 7) % 3 - 1) * 1.6);
                    float r = ctx.tiered("radius");
                    for (LivingEntity e : Fx.around(ctx.level(), at, r, c)) {
                        Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                        Fx.knock(e, e.position().subtract(at).normalize().add(0, 0.5, 0), 1.2);
                    }
                    ctx.fx("clay_burst").at(at).size(r).life(16).spawn();
                    ctx.sound("impact", at, 1.4f, 0.9f);
                });
            }
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    static boolean unused(Entity e) { return e == null; }
}
