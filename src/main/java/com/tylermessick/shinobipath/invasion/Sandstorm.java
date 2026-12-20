package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.village.SandSite;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Wind Country sandstorms (GDD 0.3): one in every five two-minute spells of game time a storm blows over every desert.
 * Inside it the air goes thick and orange (client fog), and you tire: slowness and hunger, unless a mask covers your face.
 * Deterministic from game time, so client and server agree without packets.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Sandstorm {
    private Sandstorm() {}

    public static boolean active(long gameTime) { return (gameTime / 2400) % 5 == 2; }

    public static boolean in(Level l, net.minecraft.core.BlockPos p) {
        return l.dimension() == Level.OVERWORLD && active(l.getGameTime()) && SandSite.desert(l, p) && l.canSeeSky(p.above());
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0 || p.isCreative() || p.isSpectator()) return;
        if (!in(p.level(), p.blockPosition())) return;
        if ("sand".equals(p.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI).village)) return;
        if (p.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof FactionArmorItem f && f.faction.equals(Factions.ANBU)) return;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false));
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false));
    }
}
