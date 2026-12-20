package com.tylermessick.shinobipath.gear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Fuma Shuriken (GDD: Thrown tools): a big four-bladed star that flies out on a curving path, bending to the side the
 * thrower chose, then turns and comes back to the thrower's hand. It cuts everything along the way, once per pass.
 */
public class FumaEntity extends Projectile implements ItemSupplier {
    static final int OUT_T = 14, MAX_T = 90;
    static final double SPEED = 1.35;

    private ItemStack stack = new ItemStack(GearReg.FUMA_SHURIKEN.get());
    private float bend = 1f;
    private boolean back;
    private final Map<Integer, Integer> hitAt = new HashMap<>();

    public FumaEntity(EntityType<? extends FumaEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public FumaEntity(Level level, LivingEntity owner, ItemStack stack, boolean bendLeft) {
        this(GearReg.FUMA_ENTITY.get(), level);
        setOwner(owner);
        this.stack = stack.copyWithCount(1);
        this.bend = bendLeft ? -1f : 1f;
        setPos(owner.getX(), owner.getEyeY() - 0.25, owner.getZ());
        setDeltaMovement(owner.getLookAngle().scale(SPEED));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    public ItemStack getItem() { return stack; }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        Entity owner = getOwner();
        if (!back) {
            // turn steadily to one side: about 7 degrees a tick traces a wide arc
            double a = Math.toRadians(7.0) * bend, c = Math.cos(a), s = Math.sin(a);
            v = new Vec3(v.x * c - v.z * s, v.y * 0.96, v.x * s + v.z * c);
            if (tickCount >= OUT_T) back = true;
        } else if (owner != null && owner.isAlive()) {
            Vec3 to = owner.getEyePosition().add(0, -0.4, 0).subtract(position());
            v = v.scale(0.75).add(to.normalize().scale(SPEED * 0.45));
            if (v.length() > SPEED * 1.15) v = v.normalize().scale(SPEED * 1.15);
            if (to.lengthSqr() < 1.6 * 1.6) { catchBy(owner); return; }
        }
        // walls stop the outward flight and send it home
        Vec3 from = position(), next = from.add(v);
        if (!back) {
            HitResult hr = level().clip(new ClipContext(from, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hr.getType() == HitResult.Type.BLOCK) {
                back = true;
                v = v.scale(-0.5);
                next = from;
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.8f, 0.7f);
            }
        }
        setDeltaMovement(v);
        setPos(next.x, next.y, next.z);
        setYRot(getYRot() + 40f);
        if (!level().isClientSide) {
            cut(from, next);
            if (tickCount % 4 == 0) level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35f, 0.6f);
            if (tickCount > MAX_T || owner == null || !owner.isAlive()) drop();
        }
    }

    void cut(Vec3 from, Vec3 to) {
        AABB box = new AABB(from, to).inflate(0.9);
        Entity owner = getOwner();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive() && !e.isSpectator())) {
            Integer last = hitAt.get(e.getId());
            if (last != null && tickCount - last < 10) continue;
            hitAt.put(e.getId(), tickCount);
            e.hurt(damageSources().thrown(this, owner), 7f);
            e.knockback(0.35, -getDeltaMovement().x, -getDeltaMovement().z);
            com.tylermessick.shinobipath.village.Bosses.fx((ServerLevel) level(), "block_sweep", new net.minecraft.world.phys.Vec3(e.getX(), e.getY(0.6), e.getZ()), 1.2f, 6, getDeltaMovement());
        }
    }

    void catchBy(Entity owner) {
        if (level().isClientSide) return;
        if (owner instanceof Player p && !p.getAbilities().instabuild) {
            if (!p.getInventory().add(stack.copy())) p.drop(stack.copy(), false);
        }
        level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
        discard();
    }

    void drop() {
        if (!(getOwner() instanceof Player p && p.getAbilities().instabuild))
            level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), stack.copy()));
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("Back", back);
        t.putFloat("Bend", bend);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        back = t.getBoolean("Back");
        bend = t.getFloat("Bend");
    }
}
