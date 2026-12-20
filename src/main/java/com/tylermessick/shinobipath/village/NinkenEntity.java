package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Ninken tracking pup (GDD: Summoning, Ninken, 0.2). A tame ninja hound that stays pup-sized, follows, sits and fights
 * like a tame wolf. Sneak-use it with an empty hand to have it track: it picks up the scent of the nearest foe within
 * 128 blocks (your mission's quarry first), marks it so it shows through walls for 15 s and tells you where it is.
 */
public class NinkenEntity extends Wolf {
    private long trackReady;
    /** A summoned hound goes back in a puff after this many ticks (0 for a kennel pup that stays). */
    private int summonLeft;

    public void summonedFor(int ticks) { summonLeft = ticks; }

    public NinkenEntity(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
        setAge(-24000);
    }

    public static AttributeSupplier.Builder attributes() {
        return Wolf.createAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.34);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && getAge() > -20000) setAge(-24000);
        if (!level().isClientSide && summonLeft > 0 && --summonLeft == 0) {
            com.tylermessick.shinobipath.entity.SpellFx f = com.tylermessick.shinobipath.entity.SpellFx.create((net.minecraft.server.level.ServerLevel) level(),
                    "summon_smoke", "summoning", position().add(0, 0.4, 0));
            f.setSize(1.2f).setLife(20);
            level().addFreshEntity(f);
            discard();
        }
    }

    @Override
    public boolean canBreed() { return false; }

    @Nullable
    @Override
    public Wolf getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (isTame() && isOwnedBy(p) && p.isShiftKeyDown() && p.getItemInHand(hand).isEmpty()) {
            if (p instanceof ServerPlayer sp) track(sp);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(p, hand);
    }

    void track(ServerPlayer p) {
        long now = level().getGameTime();
        if (now < trackReady) {
            p.displayClientMessage(Component.translatable("entity.shinobipath.ninken.resting"), true);
            return;
        }
        trackReady = now + 20 * 20;
        String quarry = null;
        var t = Missions.active(p);
        if (t != null && t.getString("kind").equals("hunt")) quarry = t.getString("target");
        final String q = quarry;
        AABB box = getBoundingBox().inflate(128, 48, 128);
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && (e instanceof Enemy || e instanceof NinjaFoe))) {
            double d = e.distanceToSqr(this);
            if (q != null && e instanceof NinjaFoe f && f.role().id().equals(q)) d *= 0.05;
            if (d < bestD) { bestD = d; best = e; }
        }
        level().playSound(null, blockPosition(), SoundEvents.WOLF_SHAKE, SoundSource.NEUTRAL, 1f, 1.4f);
        if (best == null) {
            p.displayClientMessage(Component.translatable("entity.shinobipath.ninken.nothing"), false);
            return;
        }
        best.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false));
        Vec3 to = best.position().subtract(p.position());
        p.displayClientMessage(Component.translatable("entity.shinobipath.ninken.found", best.getDisplayName(), (int) to.horizontalDistance(),
                Component.translatable("dir.shinobipath." + compass(to))).withStyle(ChatFormatting.GOLD), false);
        getLookControl().setLookAt(best, 30, 30);
        level().playSound(null, blockPosition(), SoundEvents.WOLF_AMBIENT, SoundSource.NEUTRAL, 1.2f, 1.6f);
    }

    static String compass(Vec3 to) {
        double a = Math.toDegrees(Math.atan2(-to.x, to.z));
        String[] n = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};
        return n[(int) Math.floorMod(Math.round(a / 45.0), 8)];
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putLong("TrackReady", trackReady);
        t.putInt("SummonLeft", summonLeft);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        trackReady = t.getLong("TrackReady");
        summonLeft = t.getInt("SummonLeft");
    }
}
