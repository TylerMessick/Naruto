package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.data.JutsuDef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * One jutsu's server behaviour. The cast pipeline makes a fresh instance per cast through the factory registered in
 * {@link Executors}, so an executor may keep per-cast state in fields.
 *
 * <p>Lifecycle: {@link #chargeTick} every tick while a charge or placed jutsu is held, {@link #start} once when it goes
 * ACTIVE, then {@link #tick} every server tick until it returns false. Channel jutsu should return false once
 * {@code ctx.released()} is true. Effects that outlive the cast live on as owned entities or scheduler tasks.
 */
public interface MoveExecutor {
    void start(Ctx ctx);

    boolean tick(Ctx ctx);

    default List<Entity> previewTargets(Ctx ctx) {
        return List.of();
    }

    default void stop(Ctx ctx, StopReason reason) {}

    default CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        return CastPipeline.Reject.NONE;
    }

    default void chargeTick(Ctx ctx) {}

    enum StopReason { INTERRUPTED, TOGGLED_OFF, OUT_OF_CHAKRA, CLEANUP, BACKFIRE }
}
