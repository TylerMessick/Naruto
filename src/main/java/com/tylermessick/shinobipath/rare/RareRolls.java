package com.tylermessick.shinobipath.rare;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.RareDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.net.S2CBanner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Rare ability rolls (GDD: Rare abilities). Every player rolls one at random when they graduate to Genin; nobody picks.
 * Only abilities that exist in this build can be rolled, by their weights. Awakening stages unlock by rank.
 */
public final class RareRolls {
    private RareRolls() {}

    public static void onPromote(ServerPlayer p, ShinobiData d) {
        if (!d.rareRolled && d.rank.tier() >= Rank.GENIN.tier()) roll(p, d, p.getRandom());
        updateStage(p, d);
    }

    /** Rolls a rare ability and shows the banner. Returns the id, or null when none can be rolled. */
    public static ResourceLocation roll(ServerPlayer p, ShinobiData d, RandomSource rnd) {
        List<RareDef> pool = SpRegistries.rares(p.registryAccess()).stream().filter(r -> com.tylermessick.shinobipath.core.Versions.live(r.version()) && r.weight() > 0)
                .filter(r -> !"mythic".equals(r.tier()) || !Unique.taken(p.server, r.id(), p.getUUID())).toList();
        if (pool.isEmpty()) return null;
        int total = pool.stream().mapToInt(RareDef::weight).sum();
        int pick = rnd.nextInt(total);
        RareDef chosen = pool.get(0);
        for (RareDef r : pool) {
            pick -= r.weight();
            if (pick < 0) {
                chosen = r;
                break;
            }
        }
        set(p, d, ShinobiPath.id(chosen.id()));
        return d.rare;
    }

    public static void set(ServerPlayer p, ShinobiData d, ResourceLocation id) {
        d.rare = id;
        d.rareRolled = true;
        SpRegistries.rare(p.registryAccess(), id).ifPresent(r -> { if ("mythic".equals(r.tier())) Unique.claim(p.server, r.id(), p.getUUID()); });
        d.rareStage = 0;
        updateStage(p, d);
        SpRegistries.rare(p.registryAccess(), id).ifPresent(r ->
                PacketDistributor.sendToPlayer(p, new S2CBanner("rare", r.langKey(), "tier.shinobipath." + r.tier(), r.palette().lightRgb())));
        com.tylermessick.shinobipath.guide.Guide.hint(p, "rare");
        Chakra.sync(p, true);
    }

    /** Highest stage whose rank the player has reached. */
    public static void updateStage(ServerPlayer p, ShinobiData d) {
        SpRegistries.rare(p.registryAccess(), d.rare).ifPresent(r -> {
            int s = 0;
            for (int i = 0; i < r.stages().size(); i++) {
                if (d.level >= Rank.byName(r.stages().get(i).rank()).unlockLevel()) s = i;
            }
            d.rareStage = Math.max(d.rareStage, s);
            if ("byakugan".equals(r.id())) d.styles.add("gentle_fist");
        });
    }
}
