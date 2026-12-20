package com.tylermessick.shinobipath.anim;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.CastPipeline;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The Naruto run (GDD: Animation): after two seconds of sprinting, arms sweep back and the body leans into the run. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class NinjaRun {
    private NinjaRun() {}

    static final Map<UUID, Integer> SPRINT = new HashMap<>();
    static final Set<UUID> RUNNING = new HashSet<>();

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        boolean busy = CastPipeline.busy(p);
        boolean sprint = p.isSprinting() && !p.isSwimming() && !p.isFallFlying() && !p.isPassenger();
        int t = sprint ? SPRINT.merge(id, 1, Integer::sum) : 0;
        if (!sprint) SPRINT.remove(id);
        boolean on = RUNNING.contains(id);
        if (t >= 40 && !on && !busy) {
            JjkAnimations.play(p, "ninja_run");
            RUNNING.add(id);
        } else if (on && (!sprint || busy)) {
            if (!busy) JjkAnimations.stop(p, "ninja_run");
            RUNNING.remove(id);
        }
    }
}
