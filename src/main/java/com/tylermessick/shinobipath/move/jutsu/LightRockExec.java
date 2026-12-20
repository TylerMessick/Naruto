package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Light Weight Rock (toggle): the caster becomes nearly weightless (low gravity, no fall damage, quicker), and a melee
 * hit landed while sneaking is made heavy instead, a crushing blow that slams the target down.
 * Params: gravity, speed, heavy_damage.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class LightRockExec implements MoveExecutor {
    static final ResourceLocation GRAV = ShinobiPath.id("light_rock_gravity"), SPEED = ShinobiPath.id("light_rock_speed"),
            FALL = ShinobiPath.id("light_rock_fall");
    static final Map<UUID, Float> ON = new ConcurrentHashMap<>();
    private SpellFx fx;

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        SpellKit.modify(c, Attributes.GRAVITY, GRAV, ctx.f("gravity", 0.25f) - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPEED, ctx.f("speed", 0.25f), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        SpellKit.modify(c, Attributes.SAFE_FALL_DISTANCE, FALL, 40, AttributeModifier.Operation.ADD_VALUE);
        ON.put(c.getUUID(), ctx.tiered("heavy_damage") * ctx.power());
        fx = ctx.fx("light_rock").follow(c).size(1f).life(0).spawn();
    }

    @Override
    public boolean tick(Ctx ctx) {
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        LivingEntity c = ctx.caster();
        SpellKit.unmodify(c, Attributes.GRAVITY, GRAV);
        SpellKit.unmodify(c, Attributes.MOVEMENT_SPEED, SPEED);
        SpellKit.unmodify(c, Attributes.SAFE_FALL_DISTANCE, FALL);
        ON.remove(c.getUUID());
        if (fx != null) fx.discard();
    }

    @SubscribeEvent
    static void onHit(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof Player p) || !p.isShiftKeyDown()) return;
        Float heavy = ON.get(p.getUUID());
        if (heavy == null) return;
        e.setAmount(e.getAmount() + heavy);
        LivingEntity t = e.getEntity();
        SpellKit.shove(t, t.getDeltaMovement().multiply(0.2, 0, 0.2).add(0, -1.2, 0));
        if (p.level() instanceof ServerLevel sl) {
            SpellFx d = SpellFx.create(sl, "debris", "earth", t.position());
            d.setSize(1.2f).setLife(20);
            sl.addFreshEntity(d);
        }
    }
}
