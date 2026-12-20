package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.world.entity.Entity;

import java.util.List;

/**
 * PLACEHOLDER, to be replaced by the technique's real executor via {@link Executors#register}. Logs the cast and
 * finishes at once (toggles stay on until switched off, so the drain and HUD can be exercised). The pipeline around it
 * still runs for real: validation, CE, cooldown, cast animation, hand sign and cast sound.
 */
public final class PlaceholderExecutor implements MoveExecutor {
    private final String name;

    public PlaceholderExecutor(String name) {
        this.name = name;
    }

    @Override
    public void start(Ctx ctx) {
        ShinobiPath.LOG.info("[placeholder executor] {} for move {} (caster {}, charge {}t, hold={})", name, ctx.move().id(),
                ctx.caster().getName().getString(), ctx.chargeTicks(), ctx.charge());
    }

    @Override
    public boolean tick(Ctx ctx) {
        return ctx.isToggle();
    }

    @Override
    public List<Entity> previewTargets(Ctx ctx) {
        return List.of();
    }
}
