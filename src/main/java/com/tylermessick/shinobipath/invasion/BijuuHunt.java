package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Bijuu Hunt (GDD: Game modes, 0.6): when a free tailed beast rises, the whole server is told where, and whoever seals
 * it wins the hunt and a bounty.
 */
public final class BijuuHunt {
    private BijuuHunt() {}

    static final int BOUNTY = 2500;
    /** Beasts with a hunt running, and when it began (game time). */
    static final Map<String, Long> OPEN = new HashMap<>();

    static void risen(MinecraftServer server, String id, BlockPos den) {
        OPEN.put(id, server.overworld().getGameTime());
        Component beast = Component.translatable("entity.shinobipath." + id);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.displayClientMessage(Component.translatable("hunt.shinobipath.open", beast, den.getX(), den.getZ(), BOUNTY)
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.5f, 0.8f);
            com.tylermessick.shinobipath.guide.Guide.hint(p, "beasts");
        }
    }

    static void sealed(ServerPlayer p, String id) {
        if (OPEN.remove(id) == null) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.ryo += BOUNTY;
        ItemStack frag = new ItemStack(InvasionReg.BIJUU_FRAGMENT.get(), 2);
        if (!p.getInventory().add(frag)) p.drop(frag, false);
        Component beast = Component.translatable("entity.shinobipath." + id);
        for (ServerPlayer o : p.server.getPlayerList().getPlayers())
            o.displayClientMessage(Component.translatable("hunt.shinobipath.won", p.getDisplayName(), beast, BOUNTY).withStyle(ChatFormatting.GOLD), false);
    }
}
