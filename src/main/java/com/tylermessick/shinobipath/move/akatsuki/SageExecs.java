package com.tylermessick.shinobipath.move.akatsuki;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Executors;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sage Mode (toads, GDD 0.5): stand still to gather natural energy (past 100 you start turning to stone; past 115 you
 * do), then spend it in Sage Mode for more damage and longer reach. A toad-sage trainee who fills the bar to 100 and
 * stops in time earns the mode.
 */
public final class SageExecs {
    private SageExecs() {}

    static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    public static boolean active(LivingEntity e) { return ACTIVE.contains(e.getUUID()); }

    public static void register() {
        Executors.register("gather_nature", Gather::new);
        Executors.register("sage_mode", Mode::new);
    }

    /** Gather Natural Energy (channel): +4 a second while you stand still; moving breaks it. */
    public static final class Gather implements MoveExecutor {
        SpellFx fx;
        Vec3 at;
        boolean warned;

        @Override
        public void start(Ctx ctx) {
            at = ctx.caster().position();
            fx = ctx.fx("nature_gather").follow(ctx.caster()).size(1f).life(0).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (!(ctx.caster() instanceof ServerPlayer p)) return false;
            if (ctx.released() || p.position().distanceToSqr(at) > 0.04) return false;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            d.nature += 4f / 20f;
            if (d.nature > 100 && !warned) {
                warned = true;
                p.displayClientMessage(Component.translatable("sage.shinobipath.overfill").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
                fx.setStyle(1);
            }
            if (d.nature > 100) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, (int) ((d.nature - 100) / 4), true, false));
            if (d.nature >= 115) {
                d.nature = 0;
                p.displayClientMessage(Component.translatable("sage.shinobipath.stone").withStyle(ChatFormatting.DARK_GRAY), false);
                p.hurt(p.damageSources().magic(), Float.MAX_VALUE);
                return false;
            }
            if (ctx.activeTicks() % 10 == 0) Chakra.sync(p, true);
            return true;
        }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            if (fx != null) fx.discard();
            if (!(ctx.caster() instanceof ServerPlayer p)) return;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.nature > 100) d.nature = 100;
            if (d.sage.endsWith("_trial") && d.nature >= 100) {
                d.sage = d.sage.substring(0, d.sage.length() - "_trial".length());
                p.displayClientMessage(Component.translatable("sage.shinobipath.learned").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            }
            Chakra.sync(p, true);
        }
    }

    /** Sage Mode (toggle): toad marks round the eyes, +30% damage and longer reach while natural energy lasts. */
    public static final class Mode implements MoveExecutor {
        static final ResourceLocation DMG = ShinobiPath.id("sage_damage"), REACH = ShinobiPath.id("sage_reach"), ARM = ShinobiPath.id("sage_armor");
        SpellFx fx;
        String kind = "toad";

        @Override
        public CastPipeline.Reject precheck(ServerPlayer p, JutsuDef j) {
            return p.getData(ModAttachments.SHINOBI).nature >= 20 ? CastPipeline.Reject.NONE : CastPipeline.Reject.NEEDS;
        }

        @Override
        public void start(Ctx ctx) {
            LivingEntity c = ctx.caster();
            kind = c instanceof ServerPlayer sp && !sp.getData(ModAttachments.SHINOBI).sage.isEmpty() ? sp.getData(ModAttachments.SHINOBI).sage : "toad";
            // toad: +30% damage and reach; snake: less damage, fast regen and poison immunity, but softer; slug: healing
            // aura for you and allies, but weaker blows
            float dmg = switch (kind) { case "snake" -> 0.15f; case "slug" -> -0.1f; default -> ctx.f("damage", 0.3f); };
            SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DMG, dmg, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            if (kind.equals("toad")) SpellKit.modify(c, Attributes.ENTITY_INTERACTION_RANGE, REACH, ctx.f("reach", 1.5f), AttributeModifier.Operation.ADD_VALUE);
            if (kind.equals("snake")) SpellKit.modify(c, Attributes.ARMOR, ARM, -4, AttributeModifier.Operation.ADD_VALUE);
            ACTIVE.add(c.getUUID());
            fx = ctx.fx("sage_marks").follow(c).size(1f).style(kind.equals("snake") ? 1 : kind.equals("slug") ? 2 : 0).life(0).spawn();
        }

        @Override
        public boolean tick(Ctx ctx) {
            if (!(ctx.caster() instanceof ServerPlayer p)) return true;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            d.nature -= ctx.f("drain_per_s", 1.5f) / 20f;
            if (ctx.activeTicks() % 20 == 0) {
                Chakra.sync(p, true);
                if (kind.equals("snake")) { p.heal(1.5f); p.removeEffect(MobEffects.POISON); }
                if (kind.equals("slug"))
                    for (LivingEntity e : com.tylermessick.shinobipath.move.Fx.around(ctx.level(), p.position(), 8, null))
                        if (e == p || e instanceof net.minecraft.world.entity.player.Player || e.isAlliedTo(p)) e.heal(1f);
                // Sage Sensing: hostile chakra nearby shows through walls for a moment
                for (LivingEntity e : com.tylermessick.shinobipath.move.Fx.around(ctx.level(), p.position(), 32, p))
                    if (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof net.minecraft.world.entity.player.Player)
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false));
            }
            return d.nature > 0;
        }

        @Override
        public void stop(Ctx ctx, StopReason r) {
            LivingEntity c = ctx.caster();
            SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DMG);
            SpellKit.unmodify(c, Attributes.ENTITY_INTERACTION_RANGE, REACH);
            SpellKit.unmodify(c, Attributes.ARMOR, ARM);
            ACTIVE.remove(c.getUUID());
            if (fx != null) fx.discard();
            if (c instanceof ServerPlayer p) { ShinobiData d = p.getData(ModAttachments.SHINOBI); d.nature = Math.max(0, d.nature); Chakra.sync(p, true); }
        }
    }
}
