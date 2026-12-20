package com.tylermessick.shinobipath.client.world;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

/** Skies of the 0.7 pocket worlds: Kamui is a flat pale grey void, Tsukuyomi a deep red sky. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PocketSkies {
    private PocketSkies() {}

    static final class Flat extends DimensionSpecialEffects {
        final Vec3 color;

        Flat(Vec3 color) {
            super(Float.NaN, false, SkyType.NONE, false, true);
            this.color = color;
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 c, float brightness) { return color; }

        @Override
        public boolean isFoggyAt(int x, int z) { return false; }
    }

    @SubscribeEvent
    static void register(RegisterDimensionSpecialEffectsEvent e) {
        e.register(ShinobiPath.id("kamui"), new Flat(new Vec3(0.78, 0.78, 0.8)));
        e.register(ShinobiPath.id("tsukuyomi"), new Flat(new Vec3(0.55, 0.04, 0.05)));
        e.register(ShinobiPath.id("pure_land"), new Flat(new Vec3(0.96, 0.96, 0.92)));
        e.register(ShinobiPath.id("dream"), new Flat(new Vec3(0.98, 0.86, 0.92)));
        e.register(ShinobiPath.id("empress"), new Flat(new Vec3(0.12, 0.08, 0.18)));
    }
}
