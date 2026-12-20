package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.resources.ResourceLocation;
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
 * Wind Chakra Blade (toggle): wind chakra flows along the weapon or the bare hand. Longer reach (entity interaction
 * range) and a bonus on every melee hit, each hit costing a little chakra. Params: reach, bonus, hit_cost.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class BladeAuraExec implements MoveExecutor {
    static final ResourceLocation REACH = ShinobiPath.id("wind_blade_reach");
    static final Map<UUID, float[]> ON = new ConcurrentHashMap<>();
    private SpellFx fx;

    @Override
    public void start(Ctx ctx) {
        float reach = ctx.tiered("reach");
        SpellKit.modify(ctx.caster(), Attributes.ENTITY_INTERACTION_RANGE, REACH, reach, AttributeModifier.Operation.ADD_VALUE);
        ON.put(ctx.caster().getUUID(), new float[]{ctx.tiered("bonus") * ctx.power(), ctx.f("hit_cost", 2)});
        fx = ctx.fx("wind_blade").follow(ctx.caster()).size(1.2f + reach).life(0).spawn();
    }

    @Override
    public boolean tick(Ctx ctx) {
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        SpellKit.unmodify(ctx.caster(), Attributes.ENTITY_INTERACTION_RANGE, REACH);
        ON.remove(ctx.caster().getUUID());
        if (fx != null) fx.discard();
    }

    @SubscribeEvent
    static void onHit(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof Player p) || e.getSource().getDirectEntity() != e.getSource().getEntity()) return;
        float[] b = ON.get(p.getUUID());
        if (b == null) return;
        var d = p.getData(com.tylermessick.shinobipath.core.ModAttachments.SHINOBI);
        if (d.chakra < b[1]) return;
        d.chakra -= b[1];
        e.setAmount(e.getAmount() + b[0]);
        LivingEntity t = e.getEntity();
        if (p.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            SpellFx cut = SpellFx.create(sl, "air_cut", "wind", t.position().add(0, t.getBbHeight() * 0.6, 0));
            cut.setDir(p.getLookAngle()).setSize(1.2f).setLife(8);
            sl.addFreshEntity(cut);
        }
    }
}
