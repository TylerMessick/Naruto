package com.tylermessick.shinobipath.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Shinobi XP, levels inside a rank, stat points, promotions (GDD: Core loop and progression). */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.tylermessick.shinobipath.ShinobiPath.MOD_ID)
public final class Progression {
    private Progression() {}

    /**
     * Any hostile mob you kill gives a little Shinobi XP (about 4 for a zombie, more for tougher mobs), so an Academy
     * student levels from ordinary fighting. Shinobi foes already pay their own XP.
     */
    @net.neoforged.bus.api.SubscribeEvent
    static void onKill(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy)) return;
        if (e.getEntity() instanceof com.tylermessick.shinobipath.village.NinjaFoe) return;
        long xp = 2 + Math.round(Math.min(200f, e.getEntity().getMaxHealth()) / 10f);
        addXp(p, xp);
        // squadmates fighting beside you get the same
        for (ServerPlayer m : com.tylermessick.shinobipath.squad.Squads.matesNear(p, 32)) addXp(m, xp);
    }

    /** Adds Shinobi XP. Levels stop at 10 until the rank exam is passed; XP past that is banked. */
    public static void addXp(ServerPlayer p, long amount) {
        if (amount <= 0) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.xp += amount;
        boolean up = false;
        while (d.level < Rank.MAX_LEVEL && d.xp >= d.rank.xpToNext(d.level)) {
            d.xp -= d.rank.xpToNext(d.level);
            d.level++;
            d.statPoints += d.rank.statPerLevel;
            up = true;
            if (d.level >= Rank.MAX_LEVEL && d.rank != Rank.KAGE) com.tylermessick.shinobipath.guide.Guide.remind(p, d.rank == Rank.GENIN ? "chunin_exam" : "academy");
        }
        if (d.level >= Rank.MAX_LEVEL) d.xp = Math.min(d.xp, d.rank.xpToNext(Rank.MAX_LEVEL - 1));
        if (up) {
            p.displayClientMessage(Component.translatable("shinobipath.level_up", Component.translatable(d.rank.langKey()), d.level)
                    .withStyle(ChatFormatting.GOLD), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.2f);
        }
        Chakra.sync(p, true);
    }

    /** True when the player may take the exam for the next rank. */
    public static boolean examReady(ShinobiData d) {
        return d.level >= Rank.MAX_LEVEL && d.rank != Rank.KAGE;
    }

    /** Promotes to {@code to}: level 1, keeps banked stats, respec available again. */
    public static void promote(ServerPlayer p, Rank to) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        d.rank = to;
        d.level = 1;
        d.xp = 0;
        d.examFlags = 0;
        d.respecUsed = false;
        d.statPoints += to.statPerLevel;
        d.chakra = Chakra.max(d);
        p.displayClientMessage(Component.translatable("shinobipath.promoted", Component.translatable(to.langKey()))
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
        com.tylermessick.shinobipath.rare.RareRolls.onPromote(p, d);
        switch (to) {
            case GENIN -> { com.tylermessick.shinobipath.guide.Guide.hint(p, "genin"); com.tylermessick.shinobipath.guide.Guide.hint(p, "elements"); com.tylermessick.shinobipath.guide.Guide.hint(p, "stats"); com.tylermessick.shinobipath.guide.Guide.hint(p, "walls"); com.tylermessick.shinobipath.guide.Guide.hint(p, "chunin_exam"); }
            case CHUNIN -> com.tylermessick.shinobipath.guide.Guide.hint(p, "chunin");
            case JONIN, ANBU -> com.tylermessick.shinobipath.guide.Guide.hint(p, "jonin");
            default -> {}
        }
        Chakra.sync(p, true);
    }

    /** Spends one point on {@code s}. */
    public static boolean spend(ServerPlayer p, Stat s, int n) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        n = Math.min(n, d.statPoints);
        if (n <= 0) return false;
        d.statPoints -= n;
        d.stats.merge(s, n, Integer::sum);
        Chakra.sync(p, true);
        return true;
    }
}
