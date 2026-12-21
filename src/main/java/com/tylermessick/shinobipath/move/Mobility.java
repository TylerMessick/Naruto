package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.core.Stat;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Chakra control movement (GDD: Chakra system): Chakra Dash (5), tree and wall walking (1/s, Genin training), water
 * walking (1/s, Chunin training; lava drains 5/s), Chakra Leap (8), Substitution (15, 6 s cooldown).
 * Wall and water walking are client physics; the server tracks who is doing it, drains chakra and stops it on
 * exhaustion. Dash and leap set the server velocity, which the client follows.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Mobility {
    private Mobility() {}

    public static final float DASH_COST = 5, LEAP_COST = 8, SUB_COST = 15, WALK_PER_S = 1, LAVA_PER_S = 5;
    public static final int DASH_CD = 12, SUB_CD = 120, SUB_WINDOW = 10;

    private static final Map<UUID, Long> SUB_PRIMED = new HashMap<>();
    private static final Map<UUID, Boolean> WALL = new HashMap<>();
    private static final Map<UUID, Boolean> WATER = new HashMap<>();

    public static boolean canWallWalk(ShinobiData d) {
        return d.treeWalk || d.rank.tier() >= Rank.GENIN.tier();
    }

    public static boolean canWaterWalk(ShinobiData d) {
        return d.waterWalk || d.rank.tier() >= Rank.CHUNIN.tier();
    }

    /** Says why a move didn't happen: out of chakra (and how to get it back), or exhausted. */
    static void lowChakra(ServerPlayer p, ShinobiData d, long now) {
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable(d.exhausted(now) ? "shinobipath.move.exhausted" : "shinobipath.move.low_chakra")
                .withStyle(net.minecraft.ChatFormatting.GRAY), true);
        com.tylermessick.shinobipath.guide.Guide.hint(p, "chakra");
    }

    public static void dash(ServerPlayer p, ShinobiData d, Vec3 dir) {
        long now = p.level().getGameTime();
        if (d.dashReady > now) return;
        if (d.exhausted(now) || !Chakra.spend(p, d, DASH_COST * com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.global(d, "dash")))) { lowChakra(p, d, now); return; }
        Vec3 v = dir.lengthSqr() < 1e-4 ? Fx.flat(p.getLookAngle()) : dir.normalize();
        double speed = 1.25 + 0.006 * d.eff(Stat.SPEED);
        p.setDeltaMovement(v.x * speed, Math.max(0.1, v.y * speed * 0.4 + 0.12), v.z * speed);
        p.hurtMarked = true;
        p.fallDistance = 0;
        d.dashReady = now + Math.round(DASH_CD * com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.global(d, "dash")));
        ServerLevel lvl = (ServerLevel) p.level();
        SpellFx fx = SpellFx.create(lvl, "dash_blur", "none", p.position()).setFollow(p);
        fx.setLife(8);
        fx.setDir(v);
        lvl.addFreshEntity(fx);
        lvl.playSound(null, p.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.5f, 1.8f);
    }

    public static void leap(ServerPlayer p, ShinobiData d) {
        long now = p.level().getGameTime();
        if (d.rank == Rank.ACADEMY) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("shinobipath.move.leap_genin").withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return;
        }
        if (d.exhausted(now)) { lowChakra(p, d, now); return; }
        boolean wall = p.horizontalCollision;
        if (!p.onGround() && !wall) return;
        if (!Chakra.spend(p, d, LEAP_COST)) { lowChakra(p, d, now); return; }
        Vec3 look = Fx.flat(p.getLookAngle());
        double up = 0.95 + 0.002 * d.eff(Stat.SPEED);
        Vec3 v = wall ? look.scale(-0.55).add(0, up * 0.9, 0) : look.scale(0.35).add(0, up, 0);
        p.setDeltaMovement(v);
        p.hurtMarked = true;
        p.fallDistance = 0;
        com.tylermessick.shinobipath.village.Bosses.fxAt((ServerLevel) p.level(), "step_puff", p.position().add(0, 0.1, 0), 0.5f, 10);
        p.level().playSound(null, p.blockPosition(), SoundEvents.GOAT_LONG_JUMP, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    public static void primeSubstitution(ServerPlayer p, ShinobiData d) {
        SUB_PRIMED.put(p.getUUID(), p.level().getGameTime() + SUB_WINDOW);
    }

    public static void setWallWalking(ServerPlayer p, boolean on) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        WALL.put(p.getUUID(), on && canWallWalk(d) && !d.exhausted(p.level().getGameTime()));
    }

    public static void setWaterWalking(ServerPlayer p, boolean on) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        WATER.put(p.getUUID(), on && canWaterWalk(d) && !d.exhausted(p.level().getGameTime()));
    }

    public static void serverTick(ServerPlayer p, ShinobiData d) {
        UUID id = p.getUUID();
        long now = p.level().getGameTime();
        if (WALL.getOrDefault(id, false)) {
            if (d.exhausted(now) || !Chakra.drain(p, d, WALK_PER_S / 20f)) WALL.put(id, false);
            p.fallDistance = 0;
        }
        if (WATER.getOrDefault(id, false)) {
            float per = p.isInLava() || p.level().getBlockState(p.blockPosition().below()).getFluidState().is(net.minecraft.tags.FluidTags.LAVA)
                    ? LAVA_PER_S : WALK_PER_S;
            if (d.exhausted(now) || !Chakra.drain(p, d, per / 20f)) WATER.put(id, false);
            p.fallDistance = 0;
        }
    }

    // ---------------------------------------------------------------- substitution

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onIncoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Long until = SUB_PRIMED.get(p.getUUID());
        long now = p.level().getGameTime();
        if (until == null || until < now) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.substitutionReady > now || d.exhausted(now) || !Chakra.spend(p, d, SUB_COST)) return;
        SUB_PRIMED.remove(p.getUUID());
        d.substitutionReady = now + Math.round(SUB_CD * com.tylermessick.shinobipath.core.Perks.cut(com.tylermessick.shinobipath.core.Perks.global(d, "sub_cd")));
        e.setCanceled(true);
        substitute(p, e.getSource().getEntity());
        Chakra.sync(p, true);
    }

    /** Swaps the player with a log: the log takes the hit where they stood, they reappear behind the attacker. */
    public static void substitute(LivingEntity p, Entity attacker) {
        ServerLevel lvl = (ServerLevel) p.level();
        Vec3 from = p.position();
        SpellFx log = SpellFx.create(lvl, "sub_log", "none", from);
        log.setLife(60);
        log.setDir(Fx.flat(p.getLookAngle()));
        lvl.addFreshEntity(log);
        SpellFx puff = SpellFx.create(lvl, "smoke_puff", "none", from.add(0, 0.9, 0));
        puff.setLife(16).setSize(1.3f);
        lvl.addFreshEntity(puff);
        Vec3 to;
        if (attacker != null && attacker != p) {
            Vec3 back = Fx.flat(attacker.getLookAngle()).scale(-2.2);
            to = Fx.surface(lvl, attacker.position().add(back).add(0, 1.5, 0));
        } else {
            to = Fx.surface(lvl, from.add(Fx.flat(p.getLookAngle()).scale(-4)).add(0, 1.5, 0));
        }
        Fx.teleport(p, to);
        if (attacker != null) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, attacker.getEyePosition());
        SpellFx puff2 = SpellFx.create(lvl, "smoke_puff", "none", to.add(0, 0.9, 0));
        puff2.setLife(14).setSize(1.0f);
        lvl.addFreshEntity(puff2);
        lvl.playSound(null, from.x, from.y, from.z, SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.9f, 0.8f);
        lvl.playSound(null, to.x, to.y, to.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.6f);
    }
}
