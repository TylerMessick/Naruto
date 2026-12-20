package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.Executors;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Registers the real executor behind every executor name the 0.1 jutsu JSON uses. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class JutsuExecutors {
    private JutsuExecutors() {}

    @SubscribeEvent
    static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            Executors.register("projectile", ProjectileExec::new);
            Executors.register("volley", VolleyExec::new);
            Executors.register("breath", BreathExec::new);
        });
    }
}
