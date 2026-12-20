package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.NpcCast;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.village.Bosses;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Ten-Tails raid (GDD: Bosses, 0.8). A giant world boss for a whole server: it can't be sealed, its health grows with
 * the number of shinobi who come, and it fights in four phases.
 * <ol>
 *   <li>Stone spires burst out of the ground in straight lines toward everyone it sees.</li>
 *   <li>(below two thirds) Husks pour off its hide and join the fight.</li>
 *   <li>(below a third) Beast-Bomb barrages: its mouth glows for two seconds, then a bomb flies at every shinobi in reach.</li>
 *   <li>(below an eighth) The bloom: roots tear out of the ground and drink chakra from everyone near it.</li>
 * </ol>
 * Everyone who dealt a real share of the damage is paid; the top damager takes the God Tree Seed.
 */
public final class TenTails {
    private TenTails() {}

    static final String TAG = "shinobipath_ten";
    static final int BASE_HP = 6000;

    static CompoundTag tag(Bijuu b) {
        if (!b.getPersistentData().contains(TAG)) b.getPersistentData().put(TAG, new CompoundTag());
        return b.getPersistentData().getCompound(TAG);
    }

    static void tell(ServerLevel sl, Vec3 at, double r, String key, ChatFormatting c, Object... args) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(at, at).inflate(r)))
            p.displayClientMessage(Component.translatable("raid.shinobipath.ten_tails." + key, args).withStyle(c, ChatFormatting.BOLD), false);
    }

    /** Raises the Ten-Tails at {@code at} and tells the whole server where the raid is. */
    public static Bijuu spawn(ServerLevel sl, BlockPos at) {
        Bijuu b = InvasionReg.TEN_TAILS.get().create(sl);
        if (b == null) return null;
        b.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, sl.random.nextFloat() * 360, 0);
        b.setMode(Bijuu.Mode.WILD);
        sl.addFreshEntity(b);
        Bosses.fxAt(sl, "ten_rise", Vec3.atBottomCenterOf(at), 10f, 80);
        for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
            p.displayClientMessage(Component.translatable("raid.shinobipath.ten_tails.open", at.getX(), at.getZ()).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.7f, 0.5f);
        }
        return b;
    }

    public static boolean aliveNear(ServerLevel sl, Vec3 at, double r) {
        return !sl.getEntitiesOfClass(Bijuu.class, new AABB(at, at).inflate(r), b -> b.kind() == BeastKind.TEN_TAILS && b.isAlive()).isEmpty();
    }

    static List<ServerPlayer> near(Bijuu b, double r) {
        return ((ServerLevel) b.level()).getEntitiesOfClass(ServerPlayer.class, b.getBoundingBox().inflate(r), p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
    }

    static void tick(Bijuu b) {
        ServerLevel sl = (ServerLevel) b.level();
        CompoundTag t = tag(b);
        long now = sl.getGameTime();
        // health scales with the raid: more shinobi, a bigger beast (checked every few seconds, it only ever grows)
        if (b.tickCount % 100 == 1) {
            int n = Math.max(1, near(b, 96).size());
            double want = Math.min(BASE_HP * 4.0, BASE_HP * (0.6 + 0.4 * n));
            double have = Math.max(b.getAttribute(Attributes.MAX_HEALTH).getBaseValue(), t.getDouble("hp"));
            if (want > have) {
                float frac = b.getHealth() / b.getMaxHealth();
                b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(want);
                b.setHealth((float) want * frac);
                t.putDouble("hp", want);
            } else if (t.contains("hp") && b.getAttribute(Attributes.MAX_HEALTH).getBaseValue() < t.getDouble("hp")) {
                b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(t.getDouble("hp"));
            }
        }
        float hp = b.getHealth() / b.getMaxHealth();
        int phase = hp < 0.125f ? 4 : hp < 0.33f ? 3 : hp < 0.66f ? 2 : 1;
        if (phase > t.getInt("phase")) {
            t.putInt("phase", phase);
            tell(sl, b.position(), 96, "phase" + phase, phase >= 3 ? ChatFormatting.DARK_RED : ChatFormatting.LIGHT_PURPLE);
            sl.playSound(null, b.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2f, 0.4f);
            if (phase == 2) husks(sl, b, 6);
            if (phase == 4) Bosses.fxPublic(sl, "ten_bloom", b, 0);
        }
        List<ServerPlayer> ps = near(b, 48);
        if (ps.isEmpty()) {
            if (b.tickCount % 40 == 0 && hp < 1f) b.heal(b.getMaxHealth() * 0.01f);
            return;
        }
        // 1: stone spires in straight lines toward each shinobi
        if (now % 160 == 0) for (ServerPlayer p : ps.subList(0, Math.min(6, ps.size()))) spires(sl, b, p);
        // 2: husks keep coming
        if (phase >= 2 && now % 400 == 200 && sl.getEntitiesOfClass(NinjaFoe.class, b.getBoundingBox().inflate(40), f -> f.role() == Role.SPORE).size() < 12) husks(sl, b, 3);
        // 3: beast-bomb barrage, telegraphed by a glowing mouth
        if (phase >= 3) {
            long k = now % 140;
            if (k == 0) {
                Bosses.fxPublic(sl, "ten_charge", b, 40);
                tell(sl, b.position(), 64, "charge", ChatFormatting.RED);
                sl.playSound(null, b.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2f, 0.5f);
            }
            if (k == 40) for (ServerPlayer p : ps.subList(0, Math.min(6, ps.size()))) NpcCast.cast(b, "tailed_beast_bomb", p);
        }
        // 4: roots drink chakra from everyone close
        if (phase >= 4 && now % 40 == 0) {
            for (ServerPlayer p : near(b, 32)) {
                ShinobiData d = p.getData(ModAttachments.SHINOBI);
                d.chakra = Math.max(0, d.chakra - Chakra.max(d) * 0.06f);
                Chakra.sync(p, true);
                p.hurt(b.damageSources().mobAttack(b), 3f);
                Bosses.fxAt(sl, "ten_root", p.position(), 1.2f, 30);
                b.heal(8f);
            }
        }
    }

    /** A straight line of stone spires bursting up from the beast toward {@code p}. Telegraphed: the ground cracks first. */
    static void spires(ServerLevel sl, Bijuu b, ServerPlayer p) {
        Vec3 from = b.position(), dir = Fx.flat(p.position().subtract(from));
        double len = Math.min(40, from.distanceTo(p.position()) + 6);
        List<Vec3> path = Fx.groundPath(sl, from.add(dir.scale(b.getBbWidth() * 0.5)), dir, len, 2.0);
        Bosses.fx(sl, "ten_crack", from, (float) len, 24, dir);
        com.tylermessick.shinobipath.move.Scheduler.schedule(24, () -> {
            if (!b.isAlive()) return;
            Map<BlockPos, BlockState> spikes = new HashMap<>();
            for (int i = 0; i < path.size(); i++) {
                BlockPos base = BlockPos.containing(path.get(i));
                int h = 2 + (i % 3);
                for (int y = 0; y < h; y++) spikes.put(base.above(y), (y == h - 1 ? Blocks.POINTED_DRIPSTONE : Blocks.DEEPSLATE).defaultBlockState());
            }
            TerrainChange.set(sl, spikes, TerrainChange.Mode.TEMPORARY, b, 0f, 100);
            for (var e : Fx.alongGround(sl, path, 1.4, 3.5, b)) {
                if (e instanceof Bijuu) continue;
                e.hurt(b.damageSources().mobAttack(b), 14f);
                Fx.knock(e, new Vec3(0, 1, 0), 1.1);
            }
            sl.playSound(null, p.blockPosition(), SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.HOSTILE, 1.6f, 0.5f);
        });
    }

    /** Husks (the 0.7 spore foes) drop off its hide. */
    static void husks(ServerLevel sl, Bijuu b, int n) {
        for (int i = 0; i < n; i++) {
            NinjaFoe f = VillageReg.SHINOBI.get().create(sl);
            if (f == null) continue;
            f.setup(Role.SPORE, i % 2, 4);
            double a = sl.random.nextDouble() * Math.PI * 2, r = b.getBbWidth() * 0.6 + 3;
            Vec3 at = Fx.surface(sl, b.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            f.moveTo(at.x, at.y, at.z, sl.random.nextFloat() * 360, 0);
            sl.addFreshEntity(f);
            Bosses.fxAt(sl, "spore_split", at.add(0, 1, 0), 1f, 16);
        }
    }

    /** It falls: pay everyone who fought, the top damager takes the seed, and war missions on it are done. */
    static void defeated(ServerLevel sl, Bijuu b, Map<UUID, Float> damageBy) {
        float total = 0;
        for (float v : damageBy.values()) total += v;
        ServerPlayer best = null;
        float most = 0;
        Bosses.fxAt(sl, "ten_fall", b.position(), b.getBbWidth(), 80);
        for (var e : damageBy.entrySet()) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
            if (p == null) continue;
            float share = total <= 0 ? 0 : e.getValue() / total;
            if (e.getValue() > most) { most = e.getValue(); best = p; }
            if (share < 0.03f) continue;
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            int pay = 1500 + Math.round(share * 6000);
            d.ryo += pay;
            Chakra.sync(p, true);
            p.displayClientMessage(Component.translatable("raid.shinobipath.ten_tails.paid", pay, Math.round(share * 100)).withStyle(ChatFormatting.GOLD), false);
            com.tylermessick.shinobipath.village.ArcMissions.tenTailsDown(p);
        }
        if (best != null) {
            ItemStack seed = new ItemStack(InvasionReg.GOD_TREE_SEED.get());
            if (!best.getInventory().add(seed)) best.drop(seed, false);
            for (ServerPlayer o : sl.getServer().getPlayerList().getPlayers())
                o.displayClientMessage(Component.translatable("raid.shinobipath.ten_tails.won", best.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
        }
        sl.playSound(null, b.blockPosition(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 2f, 0.6f);
    }
}
