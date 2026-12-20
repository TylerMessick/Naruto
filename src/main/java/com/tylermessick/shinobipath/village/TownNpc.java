package com.tylermessick.shinobipath.village;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A Hidden Leaf villager. Service roles stand at their post; plain villagers walk the streets near home. */
public class TownNpc extends PathfinderMob implements HasRole {
    private static final EntityDataAccessor<String> ROLE = SynchedEntityData.defineId(TownNpc.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(TownNpc.class, EntityDataSerializers.INT);
    private BlockPos home = BlockPos.ZERO;
    private float homeYaw;

    public TownNpc(EntityType<? extends TownNpc> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ROLE, Role.VILLAGER.id());
        b.define(SKIN, 0);
    }

    public Role role() { return Role.byId(entityData.get(ROLE)); }
    public int skin() { return entityData.get(SKIN); }

    public TownNpc setup(Role r, int skin, BlockPos home, float yaw) {
        entityData.set(ROLE, r.id());
        entityData.set(SKIN, Math.floorMod(skin, r.skins));
        this.home = home;
        this.homeYaw = yaw;
        restrictTo(home, r == Role.VILLAGER ? 14 : 1);
        setCustomName(Component.translatable(r.langKey()));
        setCustomNameVisible(r != Role.VILLAGER);
        return this;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6f, 0.9f));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5) {
            @Override
            public boolean canUse() { return role() == Role.VILLAGER && super.canUse(); }
        });
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && role() != Role.VILLAGER && tickCount % 40 == 0 && !home.equals(BlockPos.ZERO)
                && distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 2.5) {
            moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, homeYaw, 0);
        }
        if (!level().isClientSide && role() != Role.VILLAGER && getNavigation().isDone() && tickCount % 20 == 0
                && level().getNearestPlayer(this, 6) == null) {
            setYBodyRot(homeYaw);
            setYHeadRot(homeYaw);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p instanceof ServerPlayer sp) Services.open(sp, this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        return !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(src);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public boolean isPushable() { return role() == Role.VILLAGER; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Role", entityData.get(ROLE));
        t.putInt("Skin", skin());
        t.putLong("Home", home.asLong());
        t.putFloat("HomeYaw", homeYaw);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        setup(Role.byId(t.getString("Role")), t.getInt("Skin"), BlockPos.of(t.getLong("Home")), t.getFloat("HomeYaw"));
    }
}
