package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Transformation (toggle): the caster takes the look of the creature under the crosshair (a villager if none). The
 * caster's own body is hidden and a still copy of that creature moves with them; mobs that were hunting the caster
 * lose track of them. It breaks in a puff when the caster is hit or attacks. Params: range.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class TransformExec implements MoveExecutor {
    static final Map<UUID, Ctx> ON = new ConcurrentHashMap<>();
    private Mob disguise;

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        LivingEntity look = SpellKit.pick(ctx, SpellKit.look(ctx), ctx.f("range", 16), 6);
        EntityType<?> type = look instanceof Mob && !(look instanceof Player) ? look.getType() : EntityType.VILLAGER;
        Entity made = type.create(ctx.level());
        if (made instanceof Mob m) {
            disguise = m;
            m.setNoAi(true);
            m.setInvulnerable(true);
            m.setSilent(true);
            m.setPersistenceRequired();
            m.moveTo(c.getX(), c.getY(), c.getZ(), c.getYRot(), 0);
            ctx.level().addFreshEntity(m);
            ctx.own(m);
        }
        c.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
        ctx.fx("smoke_puff").at(c.position().add(0, 0.9, 0)).size(1.4f).life(16).spawn();
        ON.put(c.getUUID(), ctx);
    }

    @Override
    public boolean tick(Ctx ctx) {
        LivingEntity c = ctx.caster();
        c.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
        if (disguise != null) {
            if (disguise.isRemoved()) return false;
            disguise.moveTo(c.getX(), c.getY(), c.getZ(), c.getYRot(), c.getXRot());
            disguise.setYHeadRot(c.getYHeadRot());
            disguise.yBodyRot = c.yBodyRot;
            disguise.setDeltaMovement(c.getDeltaMovement());
        }
        if (ctx.activeTicks() % 10 == 0) {
            for (Mob m : ctx.level().getEntitiesOfClass(Mob.class, new AABB(c.blockPosition()).inflate(24), m -> m.getTarget() == c)) {
                if (m.getLastHurtByMob() != c) m.setTarget(null);
            }
        }
        return true;
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        LivingEntity c = ctx.caster();
        ON.remove(c.getUUID());
        c.removeEffect(MobEffects.INVISIBILITY);
        if (disguise != null) disguise.discard();
        ctx.fx("smoke_puff").at(c.position().add(0, 0.9, 0)).size(1.4f).life(16).spawn();
    }

    /** Taking a hit or landing one breaks the disguise. */
    @SubscribeEvent
    static void onHurt(LivingIncomingDamageEvent e) {
        for (LivingEntity who : new LivingEntity[]{e.getEntity(), e.getSource().getEntity() instanceof LivingEntity l ? l : null}) {
            if (who == null) continue;
            Ctx ctx = ON.get(who.getUUID());
            if (ctx != null && who instanceof net.minecraft.server.level.ServerPlayer sp) {
                com.tylermessick.shinobipath.move.CastPipeline.toggleOff(sp, ctx.jutsu().id());
            }
        }
    }

}
