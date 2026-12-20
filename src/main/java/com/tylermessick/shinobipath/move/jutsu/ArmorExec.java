package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightning Armor (toggle): lightning coats the body. Faster movement and harder melee hits, damage taken cut, and
 * anyone who strikes the wearer in melee is shocked and briefly stunned. Params: speed, damage_bonus, shock, reduce.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class ArmorExec implements MoveExecutor {
    static final ResourceLocation SPEED = ShinobiPath.id("lightning_armor_speed"), DAMAGE = ShinobiPath.id("lightning_armor_damage");
    /** wearer -> {reduce, shock} */
    static final Map<UUID, float[]> ON = new ConcurrentHashMap<>();
    private SpellFx fx;

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        SpellKit.modify(c, Attributes.MOVEMENT_SPEED, SPEED, ctx.tiered("speed"), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        SpellKit.modify(c, Attributes.ATTACK_DAMAGE, DAMAGE, ctx.tiered("damage_bonus") * ctx.power(), AttributeModifier.Operation.ADD_VALUE);
        ON.put(c.getUUID(), new float[]{ctx.tiered("reduce"), ctx.f("shock", 3f)});
        fx = ctx.fx("lightning_armor").follow(c).size(1f).life(0).spawn();
        ctx.fx("bolt_burst").at(c.position().add(0, 1, 0)).size(1.4f).life(12).spawn();
        Feel.shake(ctx.level(), c.position(), 0.5f, 8);
    }

    @Override
    public boolean tick(Ctx ctx) {
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        LivingEntity c = ctx.caster();
        SpellKit.unmodify(c, Attributes.MOVEMENT_SPEED, SPEED);
        SpellKit.unmodify(c, Attributes.ATTACK_DAMAGE, DAMAGE);
        ON.remove(c.getUUID());
        if (fx != null) fx.discard();
    }

    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        float[] a = ON.get(e.getEntity().getUUID());
        if (a == null) return;
        e.setAmount(e.getAmount() * (1 - a[0]));
        if (e.getSource().getDirectEntity() instanceof LivingEntity att && att == e.getSource().getEntity() && att.distanceTo(e.getEntity()) < 4) {
            att.hurt(e.getEntity().damageSources().lightningBolt(), a[1]);
            Fx.root(att, 12);
            if (e.getEntity().level() instanceof ServerLevel sl) {
                SpellFx b = SpellFx.create(sl, "bolt_burst", "lightning", att.position().add(0, att.getBbHeight() * 0.5, 0));
                b.setSize(0.7f).setLife(10);
                sl.addFreshEntity(b);
            }
        }
    }
}
