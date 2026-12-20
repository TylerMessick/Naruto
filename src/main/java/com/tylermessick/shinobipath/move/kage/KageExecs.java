package com.tylermessick.shinobipath.move.kage;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.chunin.GatesExec;
import com.tylermessick.shinobipath.move.jutsu.Blast;
import com.tylermessick.shinobipath.move.jutsu.Proj;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.6 Kage-tier jutsu (GDD: Pain's Assault and Five Kage Summit): Daytime Tiger (Gate 7), Flying Thunder God, the
 * Strength of a Hundred Seal, Dust Release, and the Snake and Slug Sage arts.
 */
public final class KageExecs {
    private KageExecs() {}

    public static final int MAX_MARKS = 5;

    public static void register() {
        Executors.register("daytime_tiger", Tiger::new);
        Executors.register("flying_thunder_god", Ftg::new);
        Executors.register("hundred_seal", HundredSeal::new);
        Executors.register("dust_cube", Dust::new);
        Executors.register("white_snake", WhiteSnake::new);
        Executors.register("mitotic_regen", Mitotic::new);
    }

    /** Daytime Tiger: with the seventh gate open, one punch sends a tiger-shaped blast of compressed air down the line. */
    public static final class Tiger implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            return GatesExec.seventh(caster) ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Vec3 dir = ctx.look(), from = ctx.eye().add(dir.scale(1.2));
            float r = ctx.tiered("radius"), dmg = ctx.tiered("damage") * ctx.power();
            Proj p = new Proj(ctx, ctx.fx("daytime_tiger").at(from).dir(dir).size(r).life(0).spawn(), from, dir, ctx.f("speed", 1.6f), r, ctx.f("range", 48f));
            p.pierce = true;
            p.onEntity = (pr, e) -> { Hit.strike(ctx, e, dmg, Hit.RAW); Fx.knock(e, dir.add(0, 0.3, 0), ctx.f("knock", 3.5f)); };
            p.onBurst = pr -> {
                Blast.burst(ctx, pr.pos, ctx.tiered("blast"), dmg * 0.6f, 2.5f);
                ctx.fx("tiger_burst").at(pr.pos).size(ctx.tiered("blast")).life(20).spawn();
            };
            p.start();
            ctx.sound("cast", c.position(), 1.2f, 0.7f);
            if (c instanceof ServerPlayer sp) sp.setHealth(Math.max(2f, sp.getHealth() - ctx.f("self_hp", 4f)));
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /**
     * Flying Thunder God. Sneak-cast to set a mark where you look (a thrown kunai also leaves one once you know this);
     * cast normally to flash to the mark that lies closest to where you're looking. Five marks at most.
     */
    public static final class Ftg implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef j) {
            ShinobiData d = caster.getData(ModAttachments.SHINOBI);
            return caster.isShiftKeyDown() || !d.marks.isEmpty() ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            if (!(ctx.caster() instanceof ServerPlayer p)) return;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (p.isShiftKeyDown()) {
                BlockHitResult hit = ctx.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(ctx.look().scale(ctx.f("mark_range", 24f))),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                BlockPos at = hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().relative(hit.getDirection()) : p.blockPosition();
                mark(p, at);
                ctx.fx("ftg_mark").at(Vec3.atBottomCenterOf(at)).size(1f).life(30).spawn();
                return;
            }
            double range = ctx.tiered("range");
            Vec3 eye = p.getEyePosition(), look = ctx.look();
            BlockPos best = null;
            double bestScore = -2;
            for (long m : d.marks) {
                BlockPos b = BlockPos.of(m);
                Vec3 to = Vec3.atCenterOf(b).subtract(eye);
                double dist = to.length();
                if (dist > range || dist < 1.5) continue;
                double score = to.normalize().dot(look) - dist / (range * 8);
                if (score > bestScore) { bestScore = score; best = b; }
            }
            if (best == null) {
                p.displayClientMessage(Component.translatable("ftg.shinobipath.none").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            Vec3 from = p.position(), to = Vec3.atBottomCenterOf(best);
            ctx.fx("ftg_flash").at(from.add(0, 1, 0)).size(1f).life(10).spawn();
            Fx.teleport(p, to);
            p.fallDistance = 0;
            ctx.fx("ftg_flash").at(to.add(0, 1, 0)).size(1.2f).life(12).spawn();
            ctx.sound("cast", to, 1f, 1.6f);
            // arriving behind someone gives a free strike
            for (LivingEntity e : Fx.around(ctx.level(), to.add(0, 1, 0), 2.5, p)) Hit.strike(ctx, e, ctx.tiered("damage") * ctx.power(), Hit.MELEE);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }

        public static void mark(ServerPlayer p, BlockPos at) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            d.marks.remove((Long) at.asLong());
            d.marks.add(at.asLong());
            while (d.marks.size() > MAX_MARKS) d.marks.remove(0);
            p.displayClientMessage(Component.translatable("ftg.shinobipath.marked", d.marks.size(), MAX_MARKS).withStyle(ChatFormatting.YELLOW), true);
            Chakra.sync(p, true);
        }
    }

    /**
     * Strength of a Hundred Seal. Cast to start storing: a sliver of your chakra flows into the seal on your forehead
     * each second. Cast again with a full seal (100) to release it: Hundred Healings, 30 seconds of steady regeneration.
     */
    public static final class HundredSeal implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            if (!(ctx.caster() instanceof ServerPlayer p)) return;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.sealStore >= 100) {
                d.sealStore = 0;
                int life = ctx.i("heal_t", 600);
                float per = ctx.tiered("heal");
                ctx.fx("hundred_seal").follow(p).size(1f).life(life).spawn();
                ctx.sound("cast", p.position(), 1f, 1.2f);
                ctx.repeat(10, life / 10, k -> {
                    if (!p.isAlive()) return;
                    p.heal(per * 0.5f);
                    p.removeEffect(MobEffects.POISON);
                    p.removeEffect(MobEffects.WITHER);
                });
                p.displayClientMessage(Component.translatable("seal.shinobipath.release").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
            } else {
                STORING.add(p.getUUID());
                p.displayClientMessage(Component.translatable("seal.shinobipath.storing", Math.round(d.sealStore)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                ctx.fx("seal_diamond").follow(p).size(1f).life(30).spawn();
            }
            Chakra.sync(p, true);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }

        /** Players whose seal is filling (one chakra per second in, 1 point of seal per second). */
        public static final java.util.Set<java.util.UUID> STORING = java.util.concurrent.ConcurrentHashMap.newKeySet();
    }

    /**
     * Dust Release: Detachment of the Primitive World. Charge a small glowing cube between your hands; it flies out and
     * swells, and everything inside it, blocks and bodies, is torn apart. Blocks come back after a while (the size is
     * capped by the server's terrain setting).
     */
    public static final class Dust implements MoveExecutor {
        com.tylermessick.shinobipath.entity.SpellFx charge;

        @Override
        public void chargeTick(Ctx ctx) {
            if (charge == null) charge = ctx.fx("dust_charge").follow(ctx.caster()).size(0.4f).life(0).spawn();
            charge.setSize(0.3f + ctx.charge() * 0.4f);
        }

        @Override
        public void start(Ctx ctx) {
            if (charge != null) { charge.discard(); charge = null; }
            LivingEntity c = ctx.caster();
            Vec3 dir = ctx.look(), from = ctx.eye().add(dir.scale(1));
            float half = ctx.tiered("half") * (0.5f + 0.5f * ctx.charge());
            float dmg = ctx.tiered("damage") * ctx.power();
            Proj p = new Proj(ctx, ctx.fx("dust_cube").at(from).dir(dir).size(0.5f).life(0).spawn(), from, dir, ctx.f("speed", 1.2f), 0.6f, ctx.f("range", 40f));
            p.onBurst = pr -> erase(ctx, c, pr.pos, half, dmg);
            p.start();
            ctx.sound("cast", c.position(), 1f, 1.4f);
        }

        static void erase(Ctx ctx, LivingEntity c, Vec3 at, float half, float dmg) {
            int h = Math.round(half);
            ctx.fx("dust_field").at(at).size(half).life(24).spawn();
            ctx.sound("impact", at, 1.5f, 0.6f);
            for (LivingEntity e : ctx.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(half), e -> e != c && e.isAlive())) {
                e.invulnerableTime = 0;
                Hit.strike(ctx, e, dmg, Hit.PIERCE);
            }
            List<BlockPos> blocks = new ArrayList<>();
            BlockPos b = BlockPos.containing(at);
            for (int x = -h; x <= h; x++) for (int y = -h; y <= h; y++) for (int z = -h; z <= h; z++) blocks.add(b.offset(x, y, z));
            TerrainChange.apply(ctx.level(), blocks, TerrainChange.Mode.config(), c, 50f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }

        @Override
        public void stop(Ctx ctx, StopReason r) { if (charge != null) charge.discard(); }
    }

    /** White Snake (Snake Sage): shed your skin. Full heal, every bad effect gone, and you slip out of any hold. */
    public static final class WhiteSnake implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            ctx.fx("white_snake_shed").at(c.position()).size(1f).life(40).spawn();
            c.heal(ctx.tiered("heal"));
            for (var eff : new ArrayList<>(c.getActiveEffects())) if (!eff.getEffect().value().isBeneficial()) c.removeEffect(eff.getEffect());
            c.clearFire();
            Fx.knock(c, Fx.flat(ctx.look()).scale(-1).add(0, 0.3, 0), 0.9);
            c.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, false));
            ctx.sound("cast", c.position(), 1f, 1.2f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Mitotic Regeneration (Slug Sage): your cells split and knit; a huge heal for you and allies close by. */
    public static final class Mitotic implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            float heal = ctx.tiered("heal");
            c.heal(heal);
            c.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ctx.i("regen_t", 160), 1, false, true));
            for (LivingEntity e : Fx.around(ctx.level(), c.position(), ctx.f("radius", 8f), c))
                if (e instanceof Player || e.isAlliedTo(c)) { e.heal(heal * 0.5f); e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0)); }
            ctx.fx("mitotic").follow(c).size(ctx.f("radius", 8f)).life(30).spawn();
            ctx.sound("cast", c.position(), 1f, 1f);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }
}
