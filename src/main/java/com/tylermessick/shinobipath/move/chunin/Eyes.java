package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The two eye abilities of 0.2. Byakugan (toggle): night vision, and every living thing in range glows through walls
 * for the wearer (client side); Gentle Fist melee hits drain chakra and weaken. Sharingan (toggle): a chance to slip an
 * incoming strike or projectile with an afterimage, genjutsu resistance, and at two tomoe it copies jutsu it watches.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Eyes {
    private Eyes() {}

    static final Map<UUID, Float> SHARINGAN = new ConcurrentHashMap<>();
    static final Map<UUID, Boolean> BYAKUGAN = new ConcurrentHashMap<>();

    public static boolean resistsGenjutsu(Player p) {
        return SHARINGAN.containsKey(p.getUUID()) || BYAKUGAN.containsKey(p.getUUID());
    }

    /** Byakugan toggle. */
    public static final class ByakuganExec implements MoveExecutor {
        private SpellFx veins;

        @Override
        public void start(Ctx ctx) {
            BYAKUGAN.put(ctx.caster().getUUID(), true);
            veins = ctx.fx("eye_veins").follow(ctx.caster()).style(0).size(1f).life(0).spawn();
            ctx.sound("cast", ctx.caster().position(), 0.6f, 1.6f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            // the Byakugan sees through walls: everything alive nearby gets an outline; the view itself stays clean
            if (ctx.activeTicks() % 20 == 0)
                for (net.minecraft.world.entity.LivingEntity e : ctx.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        ctx.caster().getBoundingBox().inflate(24), e -> e != ctx.caster()))
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
            return true;
        }

        @Override
        public void stop(Ctx ctx, StopReason reason) {
            BYAKUGAN.remove(ctx.caster().getUUID());
            if (veins != null) veins.discard();
        }
    }

    /** Sharingan toggle. */
    public static final class SharinganExec implements MoveExecutor {
        private SpellFx eyes;

        @Override
        public void start(Ctx ctx) {
            SHARINGAN.put(ctx.caster().getUUID(), ctx.tiered("dodge"));
            eyes = ctx.fx("eye_veins").follow(ctx.caster()).style(1).size(1f).life(0).spawn();
            ctx.sound("cast", ctx.caster().position(), 0.6f, 0.8f);
        }

        @Override
        public boolean tick(Ctx ctx) { return true; }

        @Override
        public void stop(Ctx ctx, StopReason reason) {
            SHARINGAN.remove(ctx.caster().getUUID());
            if (eyes != null) eyes.discard();
        }
    }

    /** Sharingan reads the blow: a chance to slip it with an afterimage left behind. Byakugan users' melee closes tenketsu. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        Float dodge = SHARINGAN.get(v.getUUID());
        if (dodge != null && e.getSource().getEntity() instanceof LivingEntity && v.getRandom().nextFloat() < dodge
                && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && v.level() instanceof ServerLevel sl) {
            Vec3 from = e.getSource().getSourcePosition() != null ? e.getSource().getSourcePosition() : v.position();
            Vec3 away = v.position().subtract(from).multiply(1, 0, 1);
            Vec3 side = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize().cross(new Vec3(0, 1, 0)).scale(v.getRandom().nextBoolean() ? 1.6 : -1.6);
            SpellFx blur = SpellFx.create(sl, "dash_blur", "sharingan", v.position());
            blur.setDir(side.normalize()).setLen(1.6f).setSize(1f).setLife(8);
            sl.addFreshEntity(blur);
            Fx.teleport(v, v.position().add(side));
            e.setCanceled(true);
            return;
        }
        if (e.getSource().getDirectEntity() instanceof ServerPlayer att && att == e.getSource().getEntity() && BYAKUGAN.containsKey(att.getUUID())
                && "gentle_fist".equals(att.getData(ModAttachments.SHINOBI).style)) {
            v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            if (v instanceof ServerPlayer vp) {
                ShinobiData d = vp.getData(ModAttachments.SHINOBI);
                d.chakra = Math.max(0, d.chakra - 4);
                Chakra.sync(vp, false);
            }
        }
    }

    /** Called when anyone starts a jutsu: two-tomoe Sharingan users who can see it copy it. */
    public static void saw(LivingEntity caster, JutsuDef j) {
        if (j.isRare() || SHARINGAN.isEmpty() || !(caster.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) {
            if (p == caster || !SHARINGAN.containsKey(p.getUUID()) || p.distanceTo(caster) > 24 || !p.hasLineOfSight(caster)) continue;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.rareStage < 1 || j.id().equals(d.copied)) continue;
            d.copied = j.id();
            p.displayClientMessage(Component.translatable("shinobipath.sharingan.copied", Component.translatable(j.langKey())).withStyle(ChatFormatting.RED), true);
            Chakra.sync(p, true);
        }
    }
}
