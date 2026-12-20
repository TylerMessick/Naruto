package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Squad mates (GDD: NPCs): two teammates who join a solo shinobi on every mission and grow with their rank. Haru is a
 * loud earth fighter who charges in; Mika is a careful fire user who keeps her distance. When other players are nearby
 * they stay home, so a real squad takes their place. They go home when the mission is turned in or dropped.
 */
public final class Squad {
    private Squad() {}

    static final String TAG = "shinobipath_squad";
    static final int LIFE_T = 20 * 60 * 40;

    static void join(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.rank.tier() < Rank.GENIN.tier()) return;
        ServerLevel sl = p.serverLevel();
        dismiss(p);
        boolean others = !sl.getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(48), o -> o != p && !o.isSpectator()).isEmpty();
        if (others || !com.tylermessick.shinobipath.squad.Squads.matesOnline(p).isEmpty()) return; // a real squad takes their place
        int tier = Math.min(5, Math.max(1, d.rank.tier() - Rank.GENIN.tier() + 1));
        spawn(sl, p, "haru", 3, tier, p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().yRot(1.2f).scale(2)));
        spawn(sl, p, "mika", 4, tier, p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().yRot(-1.2f).scale(2)));
        p.displayClientMessage(Component.translatable("npc.shinobipath.squad.haru.join").withStyle(ChatFormatting.YELLOW), false);
        p.displayClientMessage(Component.translatable("npc.shinobipath.squad.mika.join").withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    static void spawn(ServerLevel sl, ServerPlayer p, String who, int skin, int tier, Vec3 at) {
        NinjaFoe f = VillageReg.SHINOBI.get().create(sl);
        if (f == null) return;
        f.setup(Role.EXAMINEE, skin, Math.min(4, tier + 1));
        f.allyOf = p.getUUID();
        f.allyUntil = sl.getGameTime() + LIFE_T;
        f.getPersistentData().putBoolean(TAG, true);
        var hp = f.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(40 + tier * 25);
        f.setHealth(f.getMaxHealth());
        f.setPersistenceRequired();
        f.setCustomName(Component.translatable("npc.shinobipath.squad." + who));
        f.setCustomNameVisible(true);
        f.moveTo(at.x, p.getY(), at.z, p.getYRot(), 0);
        sl.addFreshEntity(f);
        com.tylermessick.shinobipath.village.Bosses.fx(sl, "smoke_puff", f.position().add(0, 0.9, 0), 1.2f, 16, null);
    }

    static void dismiss(ServerPlayer p) {
        for (NinjaFoe f : p.serverLevel().getEntitiesOfClass(NinjaFoe.class, new AABB(p.blockPosition()).inflate(512),
                f -> f.getPersistentData().getBoolean(TAG) && p.getUUID().equals(f.allyOf))) {
            com.tylermessick.shinobipath.village.Bosses.fx(p.serverLevel(), "smoke_puff", f.position().add(0, 0.9, 0), 1.2f, 16, null);
            f.discard();
        }
    }

    /** Called from the ally step: squad mates keep up with fast travel by jumping to their leader. */
    static void keepUp(NinjaFoe f, net.minecraft.world.entity.player.Player owner) {
        if (!f.getPersistentData().getBoolean(TAG)) return;
        if (f.distanceTo(owner) > 24 && owner.onGround()) {
            Vec3 at = owner.position().add(owner.getLookAngle().multiply(1, 0, 1).normalize().scale(-2));
            f.teleportTo(at.x, owner.getY(), at.z);
            f.getNavigation().stop();
        }
    }
}
