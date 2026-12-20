package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Hit;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.akatsuki.Eyes;
import com.tylermessick.shinobipath.village.NinjaFoe;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 0.7 Mangekyo powers and forbidden jutsu: Kamui, Kotoamatsukami and Impure World Reincarnation. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class WarExecs {
    private WarExecs() {}

    /** Bodies phased out by Kamui, until game time. */
    public static final Map<UUID, Long> PHASED = new ConcurrentHashMap<>();
    /** Mobs turned by Kotoamatsukami: mob -> the caster they now serve, until game time. */
    static final Map<UUID, UUID> TURNED = new ConcurrentHashMap<>();
    static final Map<UUID, Long> TURNED_UNTIL = new ConcurrentHashMap<>();

    public static void register() {
        Executors.register("kamui", Kamui::new);
        Executors.register("kotoamatsukami", Koto::new);
        Executors.register("impure_world", Impure::new);
    }

    public static boolean phased(LivingEntity e) {
        Long t = PHASED.get(e.getUUID());
        return t != null && e.level().getGameTime() < t;
    }

    /**
     * Kamui. Crouch-cast to phase out for a few seconds (attacks pass through you). Cast at a foe to swirl them into the
     * Kamui void for ten seconds; bosses are too big to take and are torn at instead.
     */
    public static final class Kamui implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Eyes.wear(c, ctx.f("eyesight", 5f));
            if (c.isShiftKeyDown()) {
                int t = (int) ctx.tiered("phase_t");
                PHASED.put(c.getUUID(), ctx.level().getGameTime() + t);
                ctx.fx("kamui_phase").follow(c).size(1f).life(t).spawn();
                ctx.sound("cast", c.position(), 1f, 1.4f);
                return;
            }
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.f("range", 24f));
            if (t == null) return;
            ctx.fx("kamui_swirl").at(t.position().add(0, t.getBbHeight() * 0.5, 0)).size(t.getBbHeight() + 1f).life(24).spawn();
            ctx.sound("cast", t.position(), 1f, 0.6f);
            boolean boss = t instanceof NinjaFoe nf && nf.role().boss() || t instanceof com.tylermessick.shinobipath.invasion.Bijuu
                    || t instanceof net.minecraft.world.entity.boss.wither.WitherBoss || t instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon;
            if (boss || Dims.inPocket(t)) {
                Hit.strike(ctx, t, ctx.tiered("damage") * ctx.power(), Hit.RAW);
                return;
            }
            Vec3 at = new Vec3((ctx.random().nextDouble() - 0.5) * 8, 64, (ctx.random().nextDouble() - 0.5) * 8);
            int hold = (int) ctx.tiered("hold_t");
            Dims.send(t, Dims.KAMUI, at, hold);
            if (t instanceof ServerPlayer tp) tp.displayClientMessage(Component.translatable("kamui.shinobipath.taken").withStyle(ChatFormatting.DARK_GRAY), true);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /**
     * Kotoamatsukami: rewrite a mind. A creature or a lesser ninja fights for you for a minute; a player loses their
     * bearings for a few seconds and forgets who they were fighting.
     */
    public static final class Koto implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            Eyes.wear(c, ctx.f("eyesight", 20f));
            LivingEntity t = Fx.lookTarget(c, ctx.look(), ctx.f("range", 16f));
            ctx.fx("mangekyo_eye").follow(c).size(1f).life(30).spawn();
            if (t == null) return;
            ctx.fx("koto_mark").follow(t).size(t.getBbHeight()).life(40).spawn();
            ctx.sound("cast", t.position(), 1f, 1.6f);
            if (t instanceof ServerPlayer tp) {
                int s = (int) ctx.tiered("stun_t");
                tp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, s * 2, 0));
                tp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, s, 3));
                tp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, s, 1));
                return;
            }
            if (t instanceof Mob m && !(t instanceof NinjaFoe nf && nf.role().boss())) {
                TURNED.put(m.getUUID(), c.getUUID());
                TURNED_UNTIL.put(m.getUUID(), ctx.level().getGameTime() + (long) ctx.tiered("turn_t"));
                m.setTarget(null);
                for (LivingEntity o : Fx.around(ctx.level(), m.position(), 16, m))
                    if (o != c && (o instanceof Enemy) && !TURNED.containsKey(o.getUUID())) { m.setTarget(o); break; }
            }
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    static boolean turnedFor(LivingEntity mob, LivingEntity other) {
        UUID by = TURNED.get(mob.getUUID());
        if (by == null) return false;
        if (mob.level().getGameTime() > TURNED_UNTIL.getOrDefault(mob.getUUID(), 0L)) { TURNED.remove(mob.getUUID()); TURNED_UNTIL.remove(mob.getUUID()); return false; }
        return other.getUUID().equals(by);
    }

    /** A turned mob won't target the one who turned it. */
    @SubscribeEvent
    static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() != null && turnedFor(e.getEntity(), e.getNewAboutToBeSetTarget())) e.setCanceled(true);
    }

    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (phased(v) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { e.setCanceled(true); return; }
        if (e.getSource().getEntity() instanceof LivingEntity att && turnedFor(att, v)) e.setCanceled(true);
    }

    /**
     * Impure World Reincarnation (forbidden). Spend a Soul Coffin to raise the echo of a boss you've beaten; it fights
     * beside you for a minute, then crumbles. Not allowed in the ranked arena.
     */
    public static final class Impure implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer p, JutsuDef j) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (com.tylermessick.shinobipath.village.Arena.inMatch(p.getUUID())) return CastPipeline.Reject.STATE;
            boolean coffin = p.getAbilities().instabuild || p.getInventory().contains(new net.minecraft.world.item.ItemStack(com.tylermessick.shinobipath.invasion.InvasionReg.SOUL_COFFIN.get()));
            return !d.echoes.isEmpty() && coffin ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            if (!(ctx.caster() instanceof ServerPlayer p)) return;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            java.util.List<String> list = new java.util.ArrayList<>(d.echoes);
            if (list.isEmpty()) return;
            if (!p.getAbilities().instabuild) {
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                    var s = p.getInventory().getItem(i);
                    if (s.is(com.tylermessick.shinobipath.invasion.InvasionReg.SOUL_COFFIN.get())) { s.shrink(1); break; }
                }
            }
            String role = list.get(ctx.random().nextInt(list.size()));
            Vec3 at = p.position().add(Fx.flat(ctx.look()).scale(2.5));
            ctx.fx("impure_coffin").at(at).size(1f).life(40).spawn();
            ctx.sound("cast", at, 1f, 0.6f);
            int life = (int) ctx.tiered("life_t");
            ctx.schedule(20, () -> NinjaFoe.raiseEcho(ctx.level(), p, com.tylermessick.shinobipath.village.Role.byId(role), at, life));
            Chakra.sync(p, true);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }
}
