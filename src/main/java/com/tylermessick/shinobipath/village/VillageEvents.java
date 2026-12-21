package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.gear.GearReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Optional;

/** First-join welcome (Leaf map and a compass home), mission ticks, Ryo from defeated foes. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class VillageEvents {
    private VillageEvents() {}

    public static ItemStack homeCompass(ServerPlayer p) {
        ItemStack c = new ItemStack(Items.COMPASS);
        LeafSite s = LeafSite.get(p.server);
        if (s.ready()) c.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(p.serverLevel().dimension(), s.marker("square"))), false));
        c.set(DataComponents.CUSTOM_NAME, Component.translatable("item.shinobipath.home_compass").withStyle(st -> st.withItalic(false)));
        return c;
    }

    /** The Shinobi Handbook: a written book whose pages live in the lang file, given once to every player. */
    public static ItemStack handbook() {
        ItemStack b = new ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK);
        java.util.List<net.minecraft.server.network.Filterable<Component>> pages = new java.util.ArrayList<>();
        for (int i = 1; i <= 10; i++) pages.add(net.minecraft.server.network.Filterable.passThrough(Component.translatable("book.shinobipath.handbook.p" + i)));
        b.set(DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
                net.minecraft.server.network.Filterable.passThrough("Shinobi Handbook"), "The Academy", 0, pages, true));
        b.set(DataComponents.CUSTOM_NAME, Component.translatable("book.shinobipath.handbook").withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GOLD)));
        return b;
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (!p.getPersistentData().getBoolean("shinobipath_handbook")) {
            p.getPersistentData().putBoolean("shinobipath_handbook", true);
            if (!p.getInventory().add(handbook())) p.drop(handbook(), false);
        }
        // the guide: a welcome card and how to enter Ninja Mode, once per player (existing players get them too)
        com.tylermessick.shinobipath.guide.Guide.hint(p, "welcome");
        com.tylermessick.shinobipath.guide.Guide.hint(p, "ninja_mode");
        if (p.getPersistentData().getBoolean("shinobipath_welcomed")) return;
        p.getPersistentData().putBoolean("shinobipath_welcomed", true);
        LeafSite s = LeafSite.get(p.server);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (s.placed()) {
            d.village = "leaf";
            p.getInventory().add(new ItemStack(GearReg.LEAF_MAP.get()));
            p.getInventory().add(homeCompass(p));
            p.displayClientMessage(Component.translatable("shinobipath.welcome").withStyle(ChatFormatting.GOLD), false);
        } else p.displayClientMessage(Component.translatable("shinobipath.welcome_vanilla").withStyle(ChatFormatting.GOLD), false);
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 7) Missions.tick(p);
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof NinjaFoe f && !f.waterClone && f.role() != Role.SPAR && e.getSource().getEntity() instanceof ServerPlayer p) {
            int ryo = switch (f.role()) {
                case BANDIT -> 8 + p.getRandom().nextInt(10);
                case ROGUE -> 20 + p.getRandom().nextInt(20);
                case SWORDSMAN, MIRROR -> 250;
                default -> 0;
            };
            p.getData(ModAttachments.SHINOBI).ryo += ryo;
            com.tylermessick.shinobipath.core.Progression.addXp(p, f.role().boss() ? 400 : f.role() == Role.ROGUE ? 60 : 25);
            if (ryo > 0) p.displayClientMessage(Component.translatable("shinobipath.ryo_gain", ryo).withStyle(ChatFormatting.GOLD), true);
        }
    }
}
