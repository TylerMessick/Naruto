package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** The one-tail's jutsu, known to its jinchuriki (and used by Shukaku itself). */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class BijuuJutsu {
    private BijuuJutsu() {}

    /** Sand Coffin holds a target until this game time; Sand Burial crushes a held target for double. */
    static final Map<UUID, Long> COFFINED = new ConcurrentHashMap<>();
    static final Set<UUID> SHIELDED = ConcurrentHashMap.newKeySet(), CLOAKED = ConcurrentHashMap.newKeySet();

    static boolean coffined(Entity e) {
        Long u = COFFINED.get(e.getUUID());
        return u != null && u > e.level().getGameTime();
    }

    static LivingEntity aim(Ctx ctx, double range) {
        Entity t = ctx.target();
        if (t instanceof LivingEntity le && le.isAlive() && le.distanceTo(ctx.caster()) < range) return le;
        return Fx.lookTarget(ctx.caster(), ctx.look(), range);
    }

    /** Sand Coffin: sand pours over the target and packs tight: rooted, slowly crushed for 3 s (4 s at Master). */
    public static final class Coffin implements MoveExecutor {
        LivingEntity t;
        SpellFx shell;

        @Override
        public void start(Ctx ctx) {
            t = aim(ctx, ctx.f("range", 24));
            if (t == null) return;
            int hold = (int) ctx.tiered("hold_t");
            Fx.root(t, hold);
            COFFINED.put(t.getUUID(), ctx.level().getGameTime() + hold);
            shell = ctx.fx("sand_coffin").follow(t).size(t.getBbHeight() * 0.7f + 0.4f).life(hold).spawn();
            ctx.sound("impact", t.position(), 1f, 0.7f);
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (t == null || !t.isAlive() || !coffined(t)) return false;
            if (ctx.activeTicks() % 10 == 0) Hit.strike(ctx, t, ctx.tiered("damage") * ctx.power(), Hit.RAW);
            return true;
        }
    }

    /** Sand Burial: the sand around the target crushes inward. On a coffined target it hits twice as hard. */
    public static final class Burial implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            LivingEntity t = aim(ctx, ctx.f("range", 24));
            Vec3 at = t != null ? t.position() : Fx.lookPoint(ctx.caster(), ctx.look(), ctx.f("range", 24));
            float r = ctx.tiered("radius");
            ctx.fx("sand_burial").at(at).size(r).life(24).spawn();
            ctx.sound("impact", at, 1.4f, 0.5f);
            for (LivingEntity e : Fx.around(ctx.level(), at.add(0, 1, 0), r, ctx.caster())) {
                float dmg = ctx.tiered("damage") * ctx.power() * (coffined(e) ? 2f : 1f);
                Hit.strike(ctx, e, dmg, Hit.RAW);
                COFFINED.remove(e.getUUID());
            }
            com.tylermessick.shinobipath.move.jutsu.Feel.shake(ctx.level(), at, 0.8f, r * 4);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Sand Shield (toggle): sand rises on its own to meet blows: 60% of every hit is stopped, 2 chakra a block. */
    public static final class Shield implements MoveExecutor {
        SpellFx fx;

        @Override
        public void start(Ctx ctx) {
            SHIELDED.add(ctx.caster().getUUID());
            fx = ctx.fx("sand_shield").follow(ctx.caster()).size(1f).life(0).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) { return true; }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            SHIELDED.remove(ctx.caster().getUUID());
            if (fx != null) fx.discard();
        }
    }

    /** One-Tail Cloak (toggle, bond 1): a coat of sand and a tail: +30% damage, +4 armor, faster, drains chakra. */
    public static final class Cloak implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("cloak_damage"), ARM = ShinobiPath.id("cloak_armor"), SPD = ShinobiPath.id("cloak_speed");
        SpellFx fx;
        boolean regen;
        BeastKind kind;

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            SpellKit.modify(c, Attributes.ARMOR, ARM, 4, AttributeModifier.Operation.ADD_VALUE);
            SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPD, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            CLOAKED.add(c.getUUID());
            BeastKind k = BeastKind.of(c instanceof Player p ? p.getData(ModAttachments.SHINOBI).bijuu : "shukaku");
            // a cloak jutsu names its beast (kurama_cloak carries bijuu_kurama), which matters in test mode
            for (String t : ctx.jutsu().tags()) if (t.startsWith("bijuu_")) k = BeastKind.of(t.substring(6));
            fx = ctx.fx(k.id + "_cloak").follow(c).size(1f).life(0).spawn();
            ctx.fx(k.burstFx).at(c.position().add(0, 1, 0)).size(2f).life(16).spawn();
            regen = k == BeastKind.KURAMA;
            kind = k;
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (regen && ctx.activeTicks() % 20 == 0) ctx.caster().heal(1f);
            if (ctx.activeTicks() % 20 == 0) {
                LivingEntity c = ctx.caster();
                if (kind == BeastKind.CHOMEI) c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 40, 0, false, false));
                if (kind == BeastKind.MATATABI || kind == BeastKind.SON_GOKU)
                    c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 40, 0, false, false));
                if (kind == BeastKind.ISOBU) c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 40, 0, false, false));
                if (kind == BeastKind.SAIKEN) c.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
            }
            return true;
        }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            LivingEntity c = ctx.caster();
            SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
            SpellKit.unmodify(c, Attributes.ARMOR, ARM);
            SpellKit.unmodify(c, Attributes.MOVEMENT_SPEED, SPD);
            CLOAKED.remove(c.getUUID());
            if (fx != null) fx.discard();
        }
    }

    /** Tailed Beast Transformation (bond 2): become Shukaku for a minute; ride from its head. */
    public static final class Transform implements MoveExecutor {
        @Override
        public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
            return caster.isPassenger() ? CastPipeline.Reject.STATE : CastPipeline.Reject.NONE;
        }

        @Override
        public void start(Ctx ctx) {
            if (!(ctx.caster() instanceof ServerPlayer p)) return;
            BeastKind k = BeastKind.of(p.getData(ModAttachments.SHINOBI).bijuu);
            Bijuu b = k.type().create(ctx.level());
            if (b == null) return;
            b.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
            ctx.level().addFreshEntity(b);
            b.startForm(p, (int) ctx.tiered("life_t"));
            float scale = ctx.f("scale", 1f);
            if (scale > 1f) {
                // Full Tailed Beast Mode (0.7): the beast at full size, much tougher
                b.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(scale);
                b.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(k.hp * 1.5);
                b.setHealth(k.hp * 1.5f);
            }
            ctx.fx(k.burstFx).at(p.position().add(0, 2, 0)).size(8f).life(30).spawn();
            com.tylermessick.shinobipath.move.jutsu.Feel.shake(ctx.level(), p.position(), 1f, 40);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    /** Meditate: enter (or leave) your Mindscape. */
    public static final class Meditate implements MoveExecutor {
        @Override
        public void start(Ctx ctx) {
            if (ctx.caster() instanceof ServerPlayer p) Mindscape.toggle(p);
        }

        @Override
        public boolean tick(Ctx ctx) { return false; }
    }

    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity v = e.getEntity();
        if (!SHIELDED.contains(v.getUUID()) || !(v instanceof Player p) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.chakra < 2f) return;
        d.chakra -= 2f;
        e.setAmount(e.getAmount() * 0.4f);
        if (v.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            Entity src = e.getSource().getEntity();
            Vec3 dir = src != null ? src.position().subtract(v.position()).normalize() : v.getLookAngle();
            SpellFx f = SpellFx.create(sl, "sand_block", "shukaku", v.position().add(0, 1, 0).add(dir.scale(0.8)));
            f.setSize(1.2f).setLife(10);
            f.setDir(dir);
            sl.addFreshEntity(f);
        }
        if (p instanceof ServerPlayer sp) Chakra.sync(sp, false);
    }
}
