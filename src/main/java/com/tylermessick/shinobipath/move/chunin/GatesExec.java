package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Eight Gates, gates 1 to 3 (toggle, Strong Fist): +20% speed and melee damage, steam rising off the body, and 0.5 HP
 * a second. It never kills: at 2 HP the gates close. Reverse Lotus needs them open.
 */
public final class GatesExec implements MoveExecutor {
    static final ResourceLocation SPEED = ShinobiPath.id("gates_speed"), DAMAGE = ShinobiPath.id("gates_damage");
    public static final Set<UUID> OPEN = ConcurrentHashMap.newKeySet(), HIGH = ConcurrentHashMap.newKeySet(), SEVEN = ConcurrentHashMap.newKeySet();

    /** Gate 7 (Wonder) is open: Daytime Tiger can be thrown. */
    public static boolean seventh(LivingEntity e) { return SEVEN.contains(e.getUUID()); }
    private SpellFx steam;
    private float owed;

    public static boolean open(LivingEntity e) { return OPEN.contains(e.getUUID()); }
    /** Gates 4 to 6 open. */
    public static boolean high(LivingEntity e) { return HIGH.contains(e.getUUID()); }

    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        if (!"strong_fist".equals(caster.getData(ModAttachments.SHINOBI).style)) return CastPipeline.Reject.NEEDS;
        return CastPipeline.Reject.NONE;
    }

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPEED, ctx.f("speed", 0.2f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DAMAGE, ctx.f("damage", 0.2f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        OPEN.add(c.getUUID());
        boolean hi = ctx.i("high", 0) > 0;
        if (hi) HIGH.add(c.getUUID());
        if (ctx.i("high", 0) >= 2) SEVEN.add(c.getUUID());
        steam = ctx.fx(ctx.i("high", 0) >= 2 ? "gate_steam_seven" : hi ? "gate_steam_high" : "gate_steam").follow(c).size(1f).life(0).spawn();
        ctx.fx("air_burst").at(c.position().add(0, 1, 0)).size(1.6f).life(12).spawn();
        com.tylermessick.shinobipath.move.jutsu.Feel.shake(ctx.level(), c.position(), 0.6f, 10);
    }

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        owed += ctx.f("hp_per_s", 0.5f) / 20f;
        if (owed >= 0.5f) {
            if (c.getHealth() - owed <= 2f) return false;
            c.setHealth(c.getHealth() - owed);
            owed = 0;
        }
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        LivingEntity c = ctx.caster();
        SpellKit.unmodify(c, Attributes.MOVEMENT_SPEED, SPEED);
        SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DAMAGE);
        OPEN.remove(c.getUUID());
        HIGH.remove(c.getUUID());
        SEVEN.remove(c.getUUID());
        if (steam != null) steam.discard();
        int weak = ctx.i("weak_after_t", 0);
        if (weak > 0) {
            c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, weak, 1));
            c.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, weak, 0));
        }
    }
}
