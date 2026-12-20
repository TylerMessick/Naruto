package com.tylermessick.shinobipath.move.akatsuki;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Eyesight (GDD: Mangekyo): each Mangekyo jutsu wears it down; it creeps back slowly. At zero your vision fails. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Eyes {
    private Eyes() {}

    public static void wear(LivingEntity e, float amount) {
        if (!(e instanceof ServerPlayer p) || p.getAbilities().instabuild) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.eternal()) return;
        d.eyesight = Math.max(0, d.eyesight - amount);
        Chakra.sync(p, true);
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 1200 != 0) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.mangekyo.isEmpty()) return;
        if (d.eyesight < 100) { d.eyesight = Math.min(100, d.eyesight + 1f); Chakra.sync(p, true); }
        // worn-out eyes no longer blind you (the view stays clean); the Mangekyo just won't answer until they recover

    }
}
