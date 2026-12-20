package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Scheduler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bursts into a thick white cloud for 8 s. Mobs inside lose their target and players inside are hidden: invisible,
 * which also hides their nameplate (GDD: Smoke Bomb).
 */
public class SmokeBombEntity extends ThrowableItemProjectile {
    public static final float RADIUS = 4.5f;
    public static final int LIFE = 160;

    public SmokeBombEntity(EntityType<? extends SmokeBombEntity> type, Level level) { super(type, level); }

    public SmokeBombEntity(Level level, LivingEntity owner) { super(GearReg.SMOKE_BOMB_ENTITY.get(), owner, level); }

    @Override
    protected Item getDefaultItem() { return GearReg.SMOKE_BOMB.get(); }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel sl) {
            burst(sl, hit.getLocation());
            discard();
        }
    }

    public static void burst(ServerLevel sl, Vec3 at) {
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.5f);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.25f, 1.8f);
        // three layered puffs: a fast pop, then the body of the cloud that hangs and thins
        spawn(sl, "smoke_puff", at, 2.4f, 18);
        spawn(sl, "smoke_cloud", at, RADIUS, LIFE);
        AABB box = new AABB(at, at).inflate(RADIUS, RADIUS * 0.7, RADIUS);
        Scheduler.repeat(5, LIFE / 5, i -> {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e instanceof Mob m) {
                    m.setTarget(null);
                    m.getNavigation().stop();
                }
                if (e instanceof Player p) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false, true));
            }
            // anyone who was targeting someone inside loses them too
            for (Mob m : sl.getEntitiesOfClass(Mob.class, box.inflate(16))) {
                if (m.getTarget() != null && box.contains(m.getTarget().position())) m.setTarget(null);
            }
        });
    }

    private static void spawn(ServerLevel sl, String kind, Vec3 at, float size, int life) {
        SpellFx fx = SpellFx.create(sl, kind, "smoke_bomb", at);
        fx.setSize(size).setLife(life);
        sl.addFreshEntity(fx);
    }
}
