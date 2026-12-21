package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Factions (GDD 0.3): village shinobi by default, ANBU (Chunin or higher with 10 missions done; the proctor swears you in:
 * mask, 1.5x mission pay) or rogue (slash your headband: village shops charge 1.5x, the proctor turns you away, the
 * broker deals with you; the mission clerk pardons you for 5000 Ryo).
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Factions {
    private Factions() {}

    public static final String ANBU = "anbu", ROGUE = "rogue", AKATSUKI = "akatsuki";
    public static final int ANBU_MISSIONS = 10, PARDON = 5000;
    private static final Map<UUID, Long> CONFIRM = new HashMap<>();

    public static boolean anbu(ShinobiData d) { return ANBU.equals(d.faction); }
    /** Akatsuki members are rogues too as far as the villages are concerned. */
    public static boolean rogue(ShinobiData d) { return ROGUE.equals(d.faction) || AKATSUKI.equals(d.faction); }

    /** Village shop price for this shinobi. */
    public static int price(ShinobiData d, int base) { return rogue(d) ? Math.round(base * 1.5f) : base; }
    /** Mission pay for this shinobi. */
    public static int pay(ShinobiData d, int base) { return anbu(d) ? Math.round(base * 1.5f) : base; }

    public static boolean canJoinAnbu(ShinobiData d) {
        return d.faction.isEmpty() && d.rank.tier() >= Rank.CHUNIN.tier() && d.missionsDone >= ANBU_MISSIONS;
    }

    public static void joinAnbu(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (!canJoinAnbu(d)) return;
        d.faction = ANBU;
        com.tylermessick.shinobipath.guide.Guide.hint(p, "anbu");
        ItemStack mask = new ItemStack(InvasionReg.ANBU_MASK.get());
        if (!p.getInventory().add(mask)) p.drop(mask, false);
        ItemStack vest = new ItemStack(InvasionReg.ANBU_VEST.get());
        if (!p.getInventory().add(vest)) p.drop(vest, false);
        p.displayClientMessage(Component.translatable("faction.shinobipath.anbu.joined").withStyle(ChatFormatting.DARK_AQUA), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6f, 0.8f);
        Chakra.sync(p, true);
    }

    /** Sneak-use the slashed headband twice within five seconds to go rogue. */
    public static void declareRogue(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (rogue(d)) { p.displayClientMessage(Component.translatable("faction.shinobipath.rogue.already"), true); return; }
        long now = p.level().getGameTime();
        Long at = CONFIRM.get(p.getUUID());
        if (at == null || now - at > 100) {
            CONFIRM.put(p.getUUID(), now);
            p.displayClientMessage(Component.translatable("faction.shinobipath.rogue.confirm").withStyle(ChatFormatting.RED), true);
            return;
        }
        CONFIRM.remove(p.getUUID());
        d.faction = ROGUE;
        p.displayClientMessage(Component.translatable("faction.shinobipath.rogue.joined").withStyle(ChatFormatting.DARK_RED), false);
        com.tylermessick.shinobipath.guide.Guide.hint(p, "rogue");
        p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 0.6f, 0.7f);
        Chakra.sync(p, true);
    }

    public static boolean pardon(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (!rogue(d) || d.ryo < PARDON) return false;
        d.ryo -= PARDON;
        if (!d.ring.isEmpty()) Rings.give(p, d);
        d.faction = "";
        p.displayClientMessage(Component.translatable("faction.shinobipath.rogue.pardoned").withStyle(ChatFormatting.GREEN), false);
        Chakra.sync(p, true);
        return true;
    }

    /** Wearing the ANBU mask, on the head or in a Curios head slot. */
    public static boolean anbuMasked(net.minecraft.world.entity.LivingEntity p) {
        return com.tylermessick.shinobipath.compat.CuriosCompat.wearing(p, st -> st.getItem() instanceof FactionArmorItem f && f.faction.equals(ANBU));
    }

    /** ANBU mask: mobs notice the wearer at half range. */
    @SubscribeEvent
    public static void visibility(LivingEvent.LivingVisibilityEvent e) {
        if (e.getEntity() instanceof Player p && anbuMasked(p)) e.modifyVisibility(0.5);
    }
}
