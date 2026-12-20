package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * The Valley clash (GDD 0.4): once, at a quarter health, Kuro charges a last Chidori and locks you in a clash for five
 * seconds. Every hit you land in that window pushes back; ten or more and his Chidori breaks against yours and he takes a
 * huge blow. Fewer, and the blast throws everyone near him across the water.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class ValleyClash {
    private ValleyClash() {}

    public static final int NEED = 10, TIME = 100;

    static boolean clashing(NinjaFoe f) { return f.getPersistentData().getLong("clash_until") > f.level().getGameTime(); }

    /** Starts the clash if it is due. Returns true while a clash runs (the boss does nothing else). */
    static boolean check(NinjaFoe f) {
        var tag = f.getPersistentData();
        if (clashing(f)) return true;
        if (tag.getBoolean("clashed") || f.getHealth() > f.getMaxHealth() * 0.25f) return false;
        ServerLevel sl = (ServerLevel) f.level();
        tag.putBoolean("clashed", true);
        tag.putLong("clash_until", sl.getGameTime() + TIME);
        tag.putInt("clash_hits", 0);
        Fx.root(f, TIME);
        SpellFx hand = SpellFx.create(sl, "chidori_hand", "lightning", f.position());
        hand.setSize(1.6f).setLife(TIME);
        hand.setFollow(f);
        sl.addFreshEntity(hand);
        sl.playSound(null, f.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.2f, 1.6f);
        for (ServerPlayer p : near(sl, f)) {
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("arc.shinobipath.clash.title").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("arc.shinobipath.clash.sub", NEED)));
        }
        Scheduler.schedule(TIME, () -> resolve(f));
        return true;
    }

    static List<ServerPlayer> near(ServerLevel sl, NinjaFoe f) { return sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(24)); }

    static void resolve(NinjaFoe f) {
        if (!f.isAlive() || !(f.level() instanceof ServerLevel sl)) return;
        int hits = f.getPersistentData().getInt("clash_hits");
        Vec3 c = f.position().add(0, 1, 0);
        SpellFx burst = SpellFx.create(sl, "chidori_stream", "lightning", f.position());
        burst.setSize(6f).setLife(16);
        sl.addFreshEntity(burst);
        if (hits >= NEED) {
            f.setHealth(Math.max(1f, f.getHealth() - f.getMaxHealth() * 0.2f));
            for (ServerPlayer p : near(sl, f)) p.displayClientMessage(Component.translatable("arc.shinobipath.clash.won").withStyle(ChatFormatting.AQUA), false);
        } else {
            for (ServerPlayer p : near(sl, f)) {
                p.hurt(f.damageSources().mobAttack(f), 14f);
                Fx.knock(p, p.position().subtract(c).normalize().add(0, 0.5, 0), 2.5);
                p.displayClientMessage(Component.translatable("arc.shinobipath.clash.lost").withStyle(ChatFormatting.RED), false);
            }
        }
        sl.playSound(null, f.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2f, 1.2f);
    }

    /** During the clash, your hits on him count instead of hurting him. */
    @SubscribeEvent
    static void hit(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof NinjaFoe f) || f.role() != Role.AWAKENED || !clashing(f)) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        e.setCanceled(true);
        int n = f.getPersistentData().getInt("clash_hits") + 1;
        f.getPersistentData().putInt("clash_hits", n);
        f.invulnerableTime = 0;
        p.displayClientMessage(Component.translatable("arc.shinobipath.clash.count", Math.min(n, NEED), NEED).withStyle(n >= NEED ? ChatFormatting.GREEN : ChatFormatting.AQUA), true);
    }
}
