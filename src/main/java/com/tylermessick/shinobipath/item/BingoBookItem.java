package com.tylermessick.shinobipath.item;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.invasion.Factions;
import com.tylermessick.shinobipath.village.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bingo Book (GDD: Screens): the wanted list. Each use writes it fresh: every rogue and Akatsuki-class target with its
 * bounty and whether you have beaten it, then the players on this server who have gone rogue, with their arena rating.
 */
public class BingoBookItem extends Item {
    public BingoBookItem(Properties p) { super(p); }

    /** Targets, in the order the story meets them, with their bounty in Ryo. */
    static final Map<Role, Integer> TARGETS = new LinkedHashMap<>();
    static {
        TARGETS.put(Role.SWORDSMAN, 1500);
        TARGETS.put(Role.SERPENT, 2800);
        TARGETS.put(Role.BONE_WRAITH, 3000);
        TARGETS.put(Role.DEFECTOR, 6000);
        TARGETS.put(Role.CLAY_ARTIST, 7000);
        TARGETS.put(Role.STITCHED, 8000);
        TARGETS.put(Role.ZEALOT, 8000);
        TARGETS.put(Role.CROW, 9000);
        TARGETS.put(Role.SHARK, 8000);
        TARGETS.put(Role.RAIN_LORD, 10000);
        TARGETS.put(Role.MASKED_MAN, 12000);
        TARGETS.put(Role.OLD_GHOST, 15000);
        TARGETS.put(Role.HOLLOW_HEIR, 24000);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
        ItemStack s = pl.getItemInHand(hand);
        if (!(pl instanceof ServerPlayer p)) return InteractionResultHolder.success(s);
        s.set(DataComponents.WRITTEN_BOOK_CONTENT, write(p));
        p.openItemGui(s, hand);
        return InteractionResultHolder.consume(s);
    }

    static WrittenBookContent write(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(Filterable.passThrough(Component.translatable("book.shinobipath.bingo.cover")));
        MutableComponent page = Component.empty();
        int lines = 0;
        for (var e : TARGETS.entrySet()) {
            boolean beaten = d.echoes.contains(e.getKey().id());
            MutableComponent entry = Component.translatable(e.getKey().langKey()).withStyle(ChatFormatting.BOLD)
                    .append(Component.literal("\n"))
                    .append(Component.translatable("book.shinobipath.bingo.bounty", e.getValue()))
                    .append(Component.literal("\n"))
                    .append(Component.translatable(beaten ? "book.shinobipath.bingo.beaten" : "book.shinobipath.bingo.at_large")
                            .withStyle(beaten ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED))
                    .append(Component.literal("\n\n"));
            page.append(entry);
            if (++lines == 3) {
                pages.add(Filterable.passThrough(page));
                page = Component.empty();
                lines = 0;
            }
        }
        if (lines > 0) pages.add(Filterable.passThrough(page));
        MutableComponent rogues = Component.translatable("book.shinobipath.bingo.players").withStyle(ChatFormatting.BOLD).append(Component.literal("\n\n"));
        int n = 0;
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            ShinobiData od = o.getData(ModAttachments.SHINOBI);
            if (!Factions.rogue(od) || n >= 8) continue;
            rogues.append(Component.literal(o.getGameProfile().getName()))
                    .append(Component.translatable("book.shinobipath.bingo.rating", od.arenaElo)).append(Component.literal("\n"));
            n++;
        }
        if (n == 0) rogues.append(Component.translatable("book.shinobipath.bingo.none"));
        pages.add(Filterable.passThrough(rogues));
        return new WrittenBookContent(Filterable.passThrough("Bingo Book"), "Bounty Broker", 0, pages, true);
    }
}
