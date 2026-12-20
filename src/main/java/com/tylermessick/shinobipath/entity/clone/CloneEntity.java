package com.tylermessick.shinobipath.entity.clone;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.entity.SpellFx;
import com.tylermessick.shinobipath.move.Clones;
import com.tylermessick.shinobipath.move.Mastery;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

/**
 * A clone of a ninja, drawn with its owner's skin and gear. Shadow Clones are solid: one hit point, they fight
 * whatever their owner fights, and the mastery they earn goes to their owner. Illusory clones (Clone Jutsu) cannot
 * hurt anything; nearby enemies turn on them instead of the owner. Either kind vanishes in a puff of smoke when hit
 * or when its time runs out. Never saved.
 */
public class CloneEntity extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> ILLUSORY = SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.BOOLEAN);

    private int life = 400;
    private String masteryId = "shadow_clone";

    public CloneEntity(EntityType<? extends CloneEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OWNER, Optional.empty());
        b.define(ILLUSORY, false);
    }

    public void setup(Player owner, boolean illusory, int life, float damage, String masteryId) {
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(ILLUSORY, illusory);
        this.life = life;
        this.masteryId = masteryId;
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(illusory ? 0 : damage);
        for (EquipmentSlot s : EquipmentSlot.values()) {
            setItemSlot(s, owner.getItemBySlot(s).copy());
            setDropChance(s, 0);
        }
        setCustomName(owner.getName());
        setCustomNameVisible(false);
    }

    @Nullable public UUID ownerId() { return entityData.get(OWNER).orElse(null); }
    public boolean illusory() { return entityData.get(ILLUSORY); }

    @Nullable
    public Player owner() {
        UUID id = ownerId();
        return id == null ? null : level().getPlayerByUUID(id);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true) {
            @Override
            public boolean canUse() { return !illusory() && super.canUse(); }
        });
        goalSelector.addGoal(2, new FollowOwner());
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnersFight());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Player o = owner();
        if (o == null || !o.isAlive() || --life <= 0) { poof(); return; }
        if (illusory() && tickCount % 10 == 0) {
            for (Mob m : level().getEntitiesOfClass(Mob.class, new AABB(blockPosition()).inflate(14), m -> m instanceof Enemy)) {
                if (m.getTarget() == o && random.nextFloat() < 0.6f) m.setTarget(this);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isInvulnerableTo(src)) return false;
        if (src.getEntity() != null && src.getEntity() == owner()) return false;
        poof();
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && owner() instanceof Player p) Mastery.add(p.getData(ModAttachments.SHINOBI), masteryId, Mastery.HIT_XP);
        return hit;
    }

    public void poof() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel sl) {
            SpellFx puff = SpellFx.create(sl, "smoke_puff", "none", position().add(0, 0.9, 0));
            puff.setLife(16).setSize(1.2f);
            sl.addFreshEntity(puff);
            sl.playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_BLAST, getSoundSource(), 0.6f, 1.6f);
        }
        discard();
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public void addAdditionalSaveData(CompoundTag tag) {}
    @Override public void readAdditionalSaveData(CompoundTag tag) { discard(); }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    /** Clones stay near their owner. */
    final class FollowOwner extends Goal {
        FollowOwner() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() {
            Player o = owner();
            return o != null && getTarget() == null && distanceToSqr(o) > 25;
        }

        @Override public void tick() {
            Player o = owner();
            if (o == null) return;
            if (distanceToSqr(o) > 400) teleportTo(o.getX() + random.nextGaussian(), o.getY(), o.getZ() + random.nextGaussian());
            else getNavigation().moveTo(o, 1.2);
        }
    }

    /** Clones fight whatever their owner is fighting (the last thing it hit, or the last thing that hit it). */
    final class OwnersFight extends Goal {
        OwnersFight() { setFlags(EnumSet.of(Flag.TARGET)); }

        @Override public boolean canUse() {
            if (illusory()) return false;
            LivingEntity t = pick();
            return t != null && t != getTarget();
        }

        @Override public void start() { setTarget(pick()); }

        @Nullable LivingEntity pick() {
            Player o = owner();
            if (o == null) return null;
            LivingEntity a = o.getLastHurtMob(), b = o.getLastHurtByMob();
            for (LivingEntity t : new LivingEntity[]{a, b}) {
                if (t != null && t.isAlive() && !Clones.sameSide(CloneEntity.this, t) && t.distanceToSqr(CloneEntity.this) < 900) return t;
            }
            return null;
        }
    }
}
