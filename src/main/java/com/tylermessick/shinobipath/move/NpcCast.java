package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Casts a jutsu from a non-player (rogue ninja, bosses, exam opponents): a short pause for the signs, the charge held
 * for its charge time, then the executor's start and ticks until it ends, all on the scheduler. The NPC's tier comes from
 * {@link Clones#NPC_TIER}. No chakra or cooldowns here: the caller's AI paces its casts.
 */
public final class NpcCast {
    private NpcCast() {}

    public static boolean cast(LivingEntity npc, String jutsuId, LivingEntity target) {
        Optional<JutsuDef> jd = SpRegistries.jutsu(npc.level().registryAccess(), jutsuId);
        if (jd.isEmpty() || npc.level().isClientSide) return false;
        JutsuDef j = jd.get();
        MoveExecutor exec;
        try {
            exec = Executors.create(j.executor(), j.id());
        } catch (Exception ex) {
            return false;
        }
        Vec3 dir = target.getEyePosition().subtract(npc.getEyePosition()).normalize();
        Ctx ctx = new Ctx(npc, j, dir, target.getId(), (int) (npc.level().getGameTime() * 31 + npc.getId()));
        com.tylermessick.shinobipath.move.chunin.Eyes.saw(npc, j);
        int signs = Math.max(4, Math.min(14, j.signs().size() * 3));
        if (npc instanceof com.tylermessick.shinobipath.village.NinjaFoe nf) nf.signFor(signs + (j.isCharge() || j.isPlaced() ? Math.max(10, j.chargeT()) : 0));
        int charge = j.isCharge() || j.isPlaced() ? Math.max(10, j.chargeT()) : 0;
        int[] t = {0};
        boolean[] started = {false};
        Scheduler.repeat(npc.getUUID(), 1, signs + charge + 200, i -> {
            if (!npc.isAlive() || ctx.phase == Ctx.Phase.DONE) {
                if (started[0] && ctx.phase != Ctx.Phase.DONE) safe(() -> exec.stop(ctx, MoveExecutor.StopReason.INTERRUPTED));
                ctx.phase = Ctx.Phase.DONE;
                return;
            }
            t[0]++;
            npc.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            if (t[0] < signs) return;
            if (t[0] < signs + charge) {
                ctx.phase = Ctx.Phase.CHARGING;
                ctx.chargeTicks++;
                safe(() -> exec.chargeTick(ctx));
                return;
            }
            if (!started[0]) {
                ctx.released = true;
                ctx.phase = Ctx.Phase.ACTIVE;
                ctx.activeStart = npc.level().getGameTime();
                ctx.sound("cast");
                started[0] = true;
                if (!safe(() -> exec.start(ctx))) ctx.phase = Ctx.Phase.DONE;
                return;
            }
            boolean[] more = {false};
            if (!safe(() -> more[0] = exec.tick(ctx)) || !more[0] || t[0] > signs + charge + 160) {
                if (more[0]) safe(() -> exec.stop(ctx, MoveExecutor.StopReason.CLEANUP));
                ctx.phase = Ctx.Phase.DONE;
            }
        });
        return true;
    }

    private static boolean safe(Runnable r) {
        try {
            r.run();
            return true;
        } catch (Exception ex) {
            ShinobiPath.LOG.warn("NPC jutsu failed", ex);
            return false;
        }
    }
}
