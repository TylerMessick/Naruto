package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.entity.SpellFx;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Flash Bomb (GDD): a blinding burst. Anyone within 16 blocks who is facing it with a clear line of sight is blinded;
 * mobs that see it lose their target and stagger. Looking away, or a wall in between, keeps your eyes.
 */
public class FlashBombEntity extends ThrowableItemProjectile {
    public static final double RANGE = 16;

    public FlashBombEntity(EntityType<? extends FlashBombEntity> type, Level level) { super(type, level); }

    public FlashBombEntity(Level level, LivingEntity owner) { super(GearReg.FLASH_BOMB_ENTITY.get(), owner, level); }

    @Override
    protected Item getDefaultItem() { return GearReg.FLASH_BOMB.get(); }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel sl) {
            burst(sl, hit.getLocation().add(0, 0.3, 0));
            discard();
        }
    }

    public static void burst(ServerLevel sl, Vec3 at) {
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.4f, 1.6f);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 2.0f);
        SpellFx fx = SpellFx.create(sl, "flash_burst", "flash_bomb", at);
        fx.setSize(6f).setLife(14);
        sl.addFreshEntity(fx);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(RANGE))) {
            Vec3 eye = e.getEyePosition();
            Vec3 to = at.subtract(eye);
            double dist = to.length();
            if (dist > RANGE) continue;
            boolean close = dist < 3;
            double facing = e.getViewVector(1f).dot(to.normalize());
            if (!close && facing < 0.35) continue;
            if (sl.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.BLOCK
                    && sl.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e)).getLocation().distanceTo(at) > 0.6) continue;
            int t = (int) (40 + 80 * (1 - dist / RANGE) * Math.max(0.4, facing));
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, t, 0, false, false, true));
            if (e instanceof Mob m) {
                m.setTarget(null);
                m.getNavigation().stop();
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, t, 2, false, false, true));
            }
            if (e instanceof Player) e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, Math.min(60, t), 0, false, false, true));
        }
    }
}
