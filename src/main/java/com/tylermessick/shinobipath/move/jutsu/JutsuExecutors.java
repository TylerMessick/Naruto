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
            Executors.register("gust", GustExec::new);
            Executors.register("blade_aura", BladeAuraExec::new);
            Executors.register("rasengan", RasenganExec::new);
            Executors.register("rasenshuriken", RasenshurikenExec::new);
            Executors.register("chidori", ChidoriExec::new);
            Executors.register("current", CurrentExec::new);
            Executors.register("hound", HoundExec::new);
            Executors.register("armor", ArmorExec::new);
            Executors.register("kirin", KirinExec::new);
            Executors.register("wall", WaterWallExec::new);
            Executors.register("dragon", DragonExec::new);
            Executors.register("prison", PrisonExec::new);
            Executors.register("shockwave", ShockwaveExec::new);
            Executors.register("earth_wall", EarthWallExec::new);
            Executors.register("headhunter", HeadhunterExec::new);
            Executors.register("light_rock", LightRockExec::new);
            Executors.register("clone", () -> new CloneExec(true));
            Executors.register("shadow_clone", () -> new CloneExec(false));
            Executors.register("transformation", TransformExec::new);
            Executors.register("tag_formation", TagFormationExec::new);
            Executors.register("taijutsu", TaijutsuExec::new);
            Executors.register("shadow_bind", () -> new ShadowExec("bind"));
            Executors.register("shadow_neck_bind", () -> new ShadowExec("neck"));
            Executors.register("shadow_stitching", () -> new ShadowExec("stitch"));
            Executors.register("mind_disturbance", () -> new MindExec("disturb"));
            Executors.register("mind_transfer", () -> new MindExec("transfer"));
            Executors.register("mind_clone_switch", () -> new MindExec("switch"));
        });
    }
}
