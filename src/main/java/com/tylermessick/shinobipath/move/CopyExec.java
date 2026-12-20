package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Sharingan: Copy. Casts the jutsu the player's Sharingan last copied, at the player's tier for this rare jutsu, for
 * {@code cost_mult} times its chakra. The copied jutsu's own executor does the work through a second context.
 */
public final class CopyExec implements MoveExecutor {
    private MoveExecutor inner;
    private Ctx ic;

    static Optional<JutsuDef> copied(ServerPlayer p) {
        String id = p.getData(ModAttachments.SHINOBI).copied;
        return id == null || id.isEmpty() ? Optional.empty() : SpRegistries.jutsu(p.registryAccess(), id);
    }

    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        Optional<JutsuDef> j = copied(caster);
        if (j.isEmpty()) return CastPipeline.Reject.NEEDS;
        ShinobiData d = caster.getData(ModAttachments.SHINOBI);
        var cm = jutsu.params().get("cost_mult");
        float cost = Jutsus.cost(d, j.get()) * (cm == null ? 1.25f : cm.getAsFloat());
        return d.chakra >= cost ? CastPipeline.Reject.NONE : CastPipeline.Reject.LOW_CHAKRA;
    }

    @Override
    public void start(Ctx ctx) {
        if (!(ctx.caster() instanceof ServerPlayer p)) return;
        Optional<JutsuDef> j = copied(p);
        if (j.isEmpty()) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        float cost = Jutsus.cost(d, j.get()) * ctx.f("cost_mult", 1.25f);
        if (!Chakra.spend(p, d, cost)) return;
        inner = Executors.create(j.get().executor(), j.get().id());
        ic = new Ctx(p, j.get(), ctx.look(), ctx.target() == null ? -1 : ctx.target().getId(), ctx.seed() ^ 0x5A5A);
        ic.released = true;
        ic.phase = Ctx.Phase.ACTIVE;
        ic.activeStart = ctx.level().getGameTime();
        ic.sound("cast");
        inner.start(ic);
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (inner == null) return false;
        boolean more = inner.tick(ic);
        if (!more || ic.activeTicks() > 200) {
            if (more) inner.stop(ic, StopReason.CLEANUP);
            if (ic.jutsu().isToggle()) inner.stop(ic, StopReason.TOGGLED_OFF);
            inner = null;
            return false;
        }
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (inner != null) inner.stop(ic, reason);
        inner = null;
    }
}
