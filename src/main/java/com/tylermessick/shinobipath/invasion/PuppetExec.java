package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Carried;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Puppet Master path (learned from the Sensei). A Battle Puppet scroll in your pack is your puppet: Puppet
 * Technique raises it on chakra threads (a toggle that drains chakra while it fights), Chakra Threads yank an enemy to
 * you, and with a puppet out you can fill the air with poison or shut an enemy inside it. Puppet Army raises a squad of
 * temporary puppets for half a minute.
 */
public final class PuppetExec implements MoveExecutor {
    public enum Mode { SUMMON, THREADS, POISON, MAIDEN, ARMY }

    private final Mode mode;

    public PuppetExec(Mode mode) { this.mode = mode; }

    static boolean hasScroll(Player p) {
        return p.getData(ModAttachments.SHINOBI).testMode || p.getAbilities().instabuild || Carried.has(p, s -> s.is(InvasionReg.BATTLE_PUPPET_SCROLL.get()));
    }

    /** The caster's puppets that are out right now. */
    public static List<Puppet> puppets(LivingEntity c) {
        return c.level().getEntitiesOfClass(Puppet.class, c.getBoundingBox().inflate(48), p -> p.playerPuppet && c.getUUID().equals(p.master));
    }

    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        return switch (mode) {
            case SUMMON, ARMY -> hasScroll(caster) ? CastPipeline.Reject.NONE : reason(caster, "puppet.shinobipath.need_scroll");
            case POISON, MAIDEN -> {
                if (!puppets(caster).isEmpty()) yield CastPipeline.Reject.NONE;
                // test mode and creative: put a puppet out so the jutsu can be tried on its own
                if (caster.getData(ModAttachments.SHINOBI).testMode || caster.getAbilities().instabuild) {
                    Puppet p = InvasionReg.PUPPET.get().create(caster.level());
                    if (p != null) {
                        Vec3 at = caster.position().add(caster.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
                        p.moveTo(at.x, at.y, at.z, caster.getYRot(), 0);
                        p.bindTo(caster, 0);
                        p.expires = caster.level().getGameTime() + 600;
                        caster.level().addFreshEntity(p);
                        yield CastPipeline.Reject.NONE;
                    }
                }
                yield reason(caster, "puppet.shinobipath.need_puppet");
            }
            default -> CastPipeline.Reject.NONE;
        };
    }

    static CastPipeline.Reject reason(ServerPlayer p, String key) {
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable(key).withStyle(net.minecraft.ChatFormatting.GRAY), true);
        return CastPipeline.Reject.NEEDS;
    }

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        ServerLevel sl = ctx.level();
        Vec3 look = c.getLookAngle().multiply(1, 0, 1).normalize();
        switch (mode) {
            case SUMMON -> {
                for (Puppet p : puppets(c)) if (p.expires == 0) p.collapse();
                int n = ctx.tier() >= 3 ? 2 : 1;
                for (int i = 0; i < n; i++) raise(ctx, c.position().add(look.scale(2)).add(look.yRot(i == 0 ? 1.4f : -1.4f).scale(n > 1 ? 1.3 : 0)), 0);
                sl.playSound(null, c.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1f, 1.5f);
            }
            case ARMY -> {
                int n = ctx.i("count", 4) + (ctx.master() ? 2 : 0);
                long until = sl.getGameTime() + ctx.i("life_t", 600);
                for (int i = 0; i < n; i++) {
                    double a = Math.PI * 2 * i / n;
                    raise(ctx, c.position().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5), until);
                }
                sl.playSound(null, c.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.2f, 0.9f);
            }
            case THREADS -> {
                LivingEntity le = ctx.target() instanceof LivingEntity tl && tl != c ? tl : null;
                if (le == null) {
                    // no lock-on: catch the first thing along your look
                    Vec3 eye = c.getEyePosition(), dir = c.getLookAngle();
                    double best = 1e9;
                    for (LivingEntity o : sl.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye.add(dir.scale(16))).inflate(1.5), o -> o != c && o.isAlive())) {
                        Vec3 to = o.getBoundingBox().getCenter().subtract(eye);
                        double along = to.dot(dir);
                        if (along < 0 || to.subtract(dir.scale(along)).length() > 1.6) continue;
                        if (along < best && !(o instanceof Puppet pp && c.getUUID().equals(pp.master))) { best = along; le = o; }
                    }
                }
                if (le == null) return;
                Vec3 pull = c.position().subtract(le.position()).normalize().scale(1.1).add(0, 0.35, 0);
                le.setDeltaMovement(pull);
                le.hurtMarked = true;
                le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                ctx.hit(le, ctx.f("damage", 3f));
                for (Puppet p : puppets(c)) p.setTarget(le);
                ctx.fx("chakra_thread").at(c.getEyePosition().add(0, -0.4, 0)).target(le.getBoundingBox().getCenter()).life(10).spawn();
                sl.playSound(null, le.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1f, 1.6f);
            }
            case POISON -> {
                for (Puppet p : puppets(c)) {
                    Vec3 at = p.position().add(0, 1, 0);
                    ctx.fx("poison_cloud").at(at).size(ctx.f("radius", 4f)).life(80).spawn();
                    ctx.repeat(20, 4, k -> {
                        for (LivingEntity o : ctx.around(at, ctx.f("radius", 4f))) {
                            if (o instanceof Puppet pp && c.getUUID().equals(pp.master)) continue;
                            if (c instanceof ServerPlayer sp && o instanceof ServerPlayer op && com.tylermessick.shinobipath.squad.Squads.together(sp.server, sp.getUUID(), op.getUUID())) continue;
                            o.addEffect(new MobEffectInstance(MobEffects.POISON, 80, ctx.tier() >= 3 ? 2 : 1));
                            ctx.hit(o, ctx.f("damage", 1.5f));
                        }
                    });
                }
                sl.playSound(null, c.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1f, 0.6f);
            }
            case MAIDEN -> {
                for (Puppet p : puppets(c)) {
                    LivingEntity victim = null;
                    double best = 6;
                    for (LivingEntity o : ctx.around(p.position(), 6)) {
                        if (o instanceof Puppet pp && c.getUUID().equals(pp.master)) continue;
                        if (p.distanceTo(o) < best) { best = p.distanceTo(o); victim = o; }
                    }
                    if (victim == null) continue;
                    LivingEntity v = victim;
                    p.teleportTo(v.getX(), v.getY(), v.getZ());
                    v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6));
                    ctx.fx("smoke_puff").at(v.position().add(0, 1, 0)).size(1f).life(10).spawn();
                    ctx.repeat(10, 4, k -> { if (v.isAlive()) ctx.hit(v, ctx.f("damage", 4f)); });
                    sl.playSound(null, v.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 1f, 0.7f);
                }
            }
        }
    }

    void raise(Ctx ctx, Vec3 at, long expires) {
        LivingEntity c = ctx.caster();
        if (!(c instanceof Player owner)) return;
        Puppet p = InvasionReg.PUPPET.get().create(ctx.level());
        if (p == null) return;
        p.moveTo(at.x, at.y, at.z, c.getYRot(), 0);
        p.bindTo(owner, ctx.tier());
        p.expires = expires;
        ctx.level().addFreshEntity(p);
        ctx.fx("smoke_puff").at(at.add(0, 1, 0)).size(1.2f).life(14).spawn();
    }

    @Override
    public boolean tick(Ctx ctx) {
        if (mode != Mode.SUMMON) return false;
        // the toggle holds while at least one puppet still stands
        return puppets(ctx.caster()).stream().anyMatch(p -> p.expires == 0);
    }

    @Override
    public void stop(Ctx ctx, StopReason reason) {
        if (mode == Mode.SUMMON) for (Puppet p : puppets(ctx.caster())) if (p.expires == 0) p.collapse();
    }
}
