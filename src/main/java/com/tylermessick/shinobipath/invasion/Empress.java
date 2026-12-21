package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.move.TerrainChange;
import com.tylermessick.shinobipath.move.war.Dims;
import com.tylermessick.shinobipath.village.Bosses;
import com.tylermessick.shinobipath.village.NinjaFoe;
import com.tylermessick.shinobipath.village.Role;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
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
 * The last arc (1.0; GDD: Kaguya, her dimensions, Infinite Tsukuyomi). Our own final boss, the Horned Empress, who came
 * from the moon. The "final" mission opens the gateway in the ancient ruins: the Infinite Tsukuyomi pulls everyone
 * near into a dream, and each dreamer breaks free by cutting down their three dream echoes. Then they stand in her realm,
 * five arenas she swaps between every fifth of her health: desert, lava, ice, acid sea and crushing gravity, each with
 * its own hazard. She fights with lines of ash bones (they leave you withering), a slowly swelling black orb that you
 * must get away from, and a crushing palm. When she falls the dream ends for everyone and the world's moon turns pale.
 * Drops: the Horned Crest; the top damager who is a jinchuriki with Sage Mode unlocks Six Paths Sage Mode.
 */
public final class Empress {
    private Empress() {}

    public static final String[] ARENAS = {"desert", "lava", "ice", "acid", "gravity"};
    static final int SPACING = 400, R = 18;

    public static Vec3 arena(int k) { return new Vec3(k * SPACING + 0.5, 64, 0.5); }

    static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, y, z), s, 2); }

    public static void buildAll(ServerLevel l) {
        if (l.getBlockState(new BlockPos(0, 62, 0)).is(Blocks.SANDSTONE)) return;
        for (int k = 0; k < ARENAS.length; k++) buildArena(l, k);
    }

    static void buildArena(ServerLevel l, int k) {
        int cx = k * SPACING;
        java.util.Random r = new java.util.Random(31 + k);
        for (int x = -R - 2; x <= R + 2; x++) for (int z = -R - 2; z <= R + 2; z++) {
            if (x * x + z * z > (R + 2) * (R + 2)) continue;
            boolean edge = x * x + z * z > R * R;
            BlockState floor, under = Blocks.BEDROCK.defaultBlockState();
            switch (k) {
                case 0 -> floor = edge ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : r.nextInt(6) == 0 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.SAND.defaultBlockState();
                case 1 -> floor = edge ? Blocks.BASALT.defaultBlockState() : r.nextInt(5) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
                case 2 -> floor = edge ? Blocks.PACKED_ICE.defaultBlockState() : r.nextInt(4) == 0 ? Blocks.BLUE_ICE.defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState();
                case 3 -> floor = edge ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : (Math.abs(x) % 7 < 3 && Math.abs(z) % 7 < 3) ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.WATER.defaultBlockState();
                default -> floor = edge ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : (x + z) % 3 == 0 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            }
            set(l, cx + x, 61, z, under);
            set(l, cx + x, 62, z, k == 3 && !edge ? Blocks.SLIME_BLOCK.defaultBlockState() : under);
            set(l, cx + x, 63, z, floor);
        }
        // a few landmarks of each world, blocky and low so the fight stays readable
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int px = cx + (int) Math.round(Math.cos(a) * (R - 4)), pz = (int) Math.round(Math.sin(a) * (R - 4));
            BlockState pillar = switch (k) {
                case 0 -> Blocks.BONE_BLOCK.defaultBlockState();
                case 1 -> Blocks.BASALT.defaultBlockState();
                case 2 -> Blocks.PACKED_ICE.defaultBlockState();
                case 3 -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                default -> Blocks.OBSIDIAN.defaultBlockState();
            };
            for (int y = 64; y < 64 + 2 + (i % 3); y++) set(l, px, y, pz, pillar);
        }
    }

    // ------------------------------------------------------------- the final mission and the dream

    /** The gateway opens: the Infinite Tsukuyomi takes everyone near {@code gate} into the dream, and the Empress wakes in her realm. */
    public static void begin(ServerLevel sl, Vec3 gate) {
        MinecraftServer s = sl.getServer();
        for (ServerPlayer o : s.getPlayerList().getPlayers()) {
            o.displayClientMessage(Component.translatable("final.shinobipath.moon").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            o.level().playSound(null, o.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 0.6f, 0.4f);
        }
        ServerLevel realm = s.getLevel(Dims.EMPRESS);
        if (realm != null) buildAll(realm);
        int i = 0;
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(gate, gate).inflate(96))) {
            double a = i++ * 1.3;
            if (Dims.send(p, Dims.DREAM, new Vec3(Math.cos(a) * 6 + 0.5, 64, Math.sin(a) * 6 + 0.5), 3600)) dream(p);
        }
    }

    /** A dreamer gets three echoes of people they know; cut them down to wake. */
    static void dream(ServerPlayer p) {
        p.displayClientMessage(Component.translatable("final.shinobipath.dream").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        ServerLevel dl = (ServerLevel) p.level();
        for (int k = 0; k < 3; k++) {
            NinjaFoe f = VillageReg.SHINOBI.get().create(dl);
            if (f == null) continue;
            f.setup(Role.DREAM_ECHO, k % Role.DREAM_ECHO.skins, 3);
            f.getPersistentData().putUUID("shinobipath_dream_of", p.getUUID());
            double a = k * Math.PI * 2 / 3;
            Vec3 at = p.position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
            f.moveTo(at.x, at.y, at.z, 0, 0);
            f.setTarget(p);
            dl.addFreshEntity(f);
        }
    }

    /** A dream echo fell; the dreamer wakes into her realm when all three are gone. */
    public static void echoDown(NinjaFoe f) {
        if (!(f.level() instanceof ServerLevel dl) || !f.getPersistentData().hasUUID("shinobipath_dream_of")) return;
        UUID who = f.getPersistentData().getUUID("shinobipath_dream_of");
        long left = dl.getEntitiesOfClass(NinjaFoe.class, f.getBoundingBox().inflate(64),
                o -> o != f && o.isAlive() && o.role() == Role.DREAM_ECHO && o.getPersistentData().hasUUID("shinobipath_dream_of") && o.getPersistentData().getUUID("shinobipath_dream_of").equals(who)).size();
        if (left > 0) return;
        ServerPlayer p = dl.getServer().getPlayerList().getPlayer(who);
        if (p == null || p.level().dimension() != Dims.DREAM) return;
        p.displayClientMessage(Component.translatable("final.shinobipath.wake").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        int k = currentArena(dl.getServer());
        Vec3 at = arena(k).add(dl.random.nextInt(9) - 4, 0, -10);
        Dims.hop(p, Dims.EMPRESS, at);
        // she wakes once someone stands in her realm (and its entities have loaded), unless she's already there
        Scheduler.schedule(40, () -> ensure(dl.getServer(), at));
    }

    static void ensure(MinecraftServer s, Vec3 near) {
        ServerLevel realm = s.getLevel(Dims.EMPRESS);
        if (realm == null) return;
        if (!realm.getEntitiesOfClass(NinjaFoe.class, new AABB(near, near).inflate(SPACING), f -> f.role() == Role.EMPRESS && f.isAlive()).isEmpty()) return;
        NinjaFoe e = VillageReg.SHINOBI.get().create(realm);
        if (e == null) return;
        e.setup(Role.EMPRESS, 0, 5);
        e.setPersistenceRequired();
        e.setCustomName(Component.translatable("npc.shinobipath.empress.name"));
        int k = (int) Math.round(near.x / SPACING);
        tag(e).putInt("arena", Math.max(0, Math.min(4, k)));
        Vec3 at = arena(tag(e).getInt("arena")).add(0, 0, 10);
        e.moveTo(at.x, at.y, at.z, 180, 0);
        realm.addFreshEntity(e);
        Bosses.fxPublic(realm, "empress_aura", e, 0);
        realm.playSound(null, BlockPos.containing(at), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5f, 0.8f);
    }

    static int currentArena(MinecraftServer s) {
        ServerLevel realm = s.getLevel(Dims.EMPRESS);
        if (realm == null) return 0;
        for (NinjaFoe f : realm.getEntitiesOfClass(NinjaFoe.class, new AABB(arena(0), arena(0)).inflate(SPACING * 5, 64, 64), f -> f.role() == Role.EMPRESS))
            return tag(f).getInt("arena");
        return 0;
    }

    // ------------------------------------------------------------- the fight

    static CompoundTag tag(NinjaFoe f) {
        if (!f.getPersistentData().contains("shinobipath_empress")) f.getPersistentData().put("shinobipath_empress", new CompoundTag());
        return f.getPersistentData().getCompound("shinobipath_empress");
    }

    static List<ServerPlayer> fighters(NinjaFoe f, double r) {
        return ((ServerLevel) f.level()).getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(r), p -> p.isAlive() && !p.isSpectator());
    }

    static void say(NinjaFoe f, String key, ChatFormatting c) {
        for (ServerPlayer p : fighters(f, 96)) p.displayClientMessage(Component.translatable("final.shinobipath." + key).withStyle(c, ChatFormatting.BOLD), false);
    }

    public static void tick(NinjaFoe f) {
        if (f.allyOf != null || !(f.level() instanceof ServerLevel sl)) return;
        // only one of her: a stale copy from an abandoned fight steps aside for the oldest
        if (f.tickCount % 40 == 5 && !sl.getEntitiesOfClass(NinjaFoe.class, f.getBoundingBox().inflate(96), o -> o != f && o.role() == Role.EMPRESS && o.isAlive() && o.getId() < f.getId()).isEmpty()) {
            f.discard();
            return;
        }
        CompoundTag t = tag(f);
        long now = sl.getGameTime();
        // health grows with the number of shinobi in her realm (only ever up)
        if (f.tickCount % 100 == 2) {
            int n = Math.max(1, fighters(f, 96).size());
            double want = Math.min(4000 * 4.0, 4000 * (0.6 + 0.4 * n));
            if (want > f.getAttribute(Attributes.MAX_HEALTH).getBaseValue()) {
                float frac = f.getHealth() / f.getMaxHealth();
                f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(want);
                f.setHealth((float) want * frac);
            }
        }
        float hp = f.getHealth() / f.getMaxHealth();
        int want = Math.min(4, (int) ((1f - hp) * 5f));
        int k = t.getInt("arena");
        if (want > k) swap(sl, f, want);
        k = t.getInt("arena");
        hazards(sl, f, k, now);
        LivingEntity tg = f.getTarget();
        if (tg == null || !tg.isAlive()) return;
        if (now % 100 == 0) {
            List<ServerPlayer> near = fighters(f, 40);
            for (ServerPlayer p : near.subList(0, Math.min(4, near.size()))) ashBones(sl, f, p);
        }
        if (now % 600 == 300) orb(sl, f, tg.position());
        if (now % 60 == 30 && f.distanceTo(tg) < 4.5) {
            Bosses.fxAt(sl, "empress_palm", tg.position().add(0, 1, 0), 1.6f, 12);
            tg.hurt(f.damageSources().mobAttack(f), 16f);
            Fx.knock(tg, tg.position().subtract(f.position()).normalize().add(0, 0.5, 0), 1.6);
        }
    }

    /** Next arena: everyone in her realm and she herself move there. */
    static void swap(ServerLevel sl, NinjaFoe f, int k) {
        tag(f).putInt("arena", k);
        Vec3 c = arena(k);
        for (ServerPlayer p : fighters(f, SPACING)) {
            Vec3 at = c.add(sl.random.nextInt(9) - 4, 0, -10);
            Bosses.fxAt(sl, "empress_gate", p.position().add(0, 1, 0), 1.5f, 20);
            p.teleportTo(at.x, at.y, at.z);
            p.displayClientMessage(Component.translatable("final.shinobipath.arena." + ARENAS[k]).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
        }
        Bosses.fxAt(sl, "empress_gate", f.position().add(0, 1, 0), 2f, 20);
        f.teleportTo(c.x, c.y, c.z + 10);
        sl.playSound(null, BlockPos.containing(c), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1f, 1.4f);
        orb(sl, f, c.add(sl.random.nextBoolean() ? 9 : -9, 0, 0));
    }

    /** Each arena's own danger. */
    static void hazards(ServerLevel sl, NinjaFoe f, int k, long now) {
        List<ServerPlayer> ps = fighters(f, 48);
        switch (k) {
            case 0 -> { if (now % 200 == 0) for (ServerPlayer p : ps) { p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0)); Bosses.fxAt(sl, "sand_gust", p.position().add(0, 1, 0), 3f, 30); } }
            case 1 -> {
                if (now % 160 == 80) for (ServerPlayer p : ps) {
                    Vec3 g = p.position();
                    Bosses.fxAt(sl, "lava_mark", g, 1.8f, 30);
                    Scheduler.schedule(30, () -> {
                        Bosses.fxAt(sl, "lava_geyser", g, 1.8f, 24);
                        for (LivingEntity e : Fx.around(sl, g, 1.8, f)) { e.hurt(sl.damageSources().lava(), 8f); e.igniteForSeconds(5); }
                    });
                }
            }
            case 2 -> {
                for (ServerPlayer p : ps) if (now % 20 == 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                if (now % 200 == 100) for (ServerPlayer p : ps) if (!p.isSprinting()) { Fx.root(p, 30); p.setTicksFrozen(Math.max(p.getTicksFrozen(), 160)); Bosses.fxAt(sl, "ice_lock", p.position(), 1f, 30); }
            }
            case 3 -> { if (now % 20 == 0) for (ServerPlayer p : ps) if (p.isInWater()) { p.hurt(sl.damageSources().magic(), 2f); p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0)); } }
            default -> {
                for (ServerPlayer p : ps) {
                    if (now % 20 == 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                    if (!p.onGround() && p.getDeltaMovement().y > -1.2) { p.setDeltaMovement(p.getDeltaMovement().add(0, -0.12, 0)); p.hurtMarked = true; }
                }
            }
        }
    }

    /** All-Killing Ash Bones: a line of bone spikes bursts from the floor toward {@code p}; anyone pierced withers. */
    static void ashBones(ServerLevel sl, NinjaFoe f, ServerPlayer p) {
        Vec3 from = f.position(), dir = Fx.flat(p.position().subtract(from));
        double len = Math.min(26, from.distanceTo(p.position()) + 4);
        List<Vec3> path = Fx.groundPath(sl, from.add(dir), dir, len, 1.5);
        Bosses.fx(sl, "bone_mark", from, (float) len, 20, dir);
        Scheduler.schedule(20, () -> {
            if (!f.isAlive()) return;
            Map<BlockPos, BlockState> bones = new HashMap<>();
            for (int i = 0; i < path.size(); i++) {
                BlockPos b = BlockPos.containing(path.get(i));
                for (int y = 0; y < 1 + i % 3; y++) bones.put(b.above(y), Blocks.BONE_BLOCK.defaultBlockState());
            }
            TerrainChange.set(sl, bones, TerrainChange.Mode.TEMPORARY, f, 0f, 60);
            for (LivingEntity e : Fx.alongGround(sl, path, 1.2, 3, f)) {
                e.hurt(f.damageSources().mobAttack(f), 10f);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            }
            sl.playSound(null, BlockPos.containing(from), SoundEvents.SKELETON_HURT, SoundSource.HOSTILE, 1.4f, 0.5f);
        });
    }

    /** Expansive orb: a black cube swells at {@code at} for six seconds; anyone still inside when it bursts loses 40% of their health. */
    static void orb(ServerLevel sl, NinjaFoe f, Vec3 at) {
        Vec3 c = Fx.surface(sl, at).add(0, 1, 0);
        Bosses.fxAt(sl, "empress_orb", c, 12f, 120);
        say(f, "orb", ChatFormatting.DARK_PURPLE);
        Scheduler.schedule(120, () -> {
            if (!f.isAlive()) return;
            for (LivingEntity e : Fx.around(sl, c, 12, f)) e.hurt(sl.damageSources().magic(), e.getMaxHealth() * 0.4f);
            Bosses.fxAt(sl, "empress_orb_burst", c, 12f, 20);
            sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2f, 0.4f);
        });
    }

    public static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        if (src.getEntity() instanceof ServerPlayer p) {
            CompoundTag dmg = tag(f).getCompound("dmg");
            dmg.putFloat(p.getUUID().toString(), dmg.getFloat(p.getUUID().toString()) + Math.min(amount, f.getHealth()));
            tag(f).put("dmg", dmg);
        }
        return amount;
    }

    /** She falls: the dream ends for everyone, rewards are handed out, and the moon turns pale again. */
    public static void defeated(NinjaFoe f) {
        if (!(f.level() instanceof ServerLevel sl)) return;
        MinecraftServer s = sl.getServer();
        CompoundTag dmg = tag(f).getCompound("dmg");
        ServerPlayer best = null;
        float most = 0;
        for (String k : dmg.getAllKeys()) {
            ServerPlayer p = s.getPlayerList().getPlayer(UUID.fromString(k));
            if (p == null) continue;
            if (dmg.getFloat(k) > most) { most = dmg.getFloat(k); best = p; }
            ItemStack crest = new ItemStack(InvasionReg.HORN_CREST.get());
            if (!p.getInventory().add(crest)) p.drop(crest, false);
            com.tylermessick.shinobipath.village.ArcMissions.empressDown(p);
        }
        if (best != null) sixPaths(best);
        Ruins09.State st = Ruins09.State.get(s);
        st.empressDown = true;
        st.setDirty();
        for (ServerPlayer o : s.getPlayerList().getPlayers()) {
            o.displayClientMessage(Component.translatable("final.shinobipath.won").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            if (o.level().dimension() == Dims.DREAM || o.level().dimension() == Dims.EMPRESS) {
                ServerPlayer op = o;
                Scheduler.schedule(60, () -> { if (op.isAlive()) Dims.bringBack(op); });
            }
        }
    }

    /** The top damager earns Six Paths Sage Mode if they're a jinchuriki who knows Sage Mode (one holder on the server). */
    static void sixPaths(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.bijuu.isEmpty() || d.sage.isEmpty()) {
            p.displayClientMessage(Component.translatable("final.shinobipath.six_needs").withStyle(ChatFormatting.GRAY), false);
            return;
        }
        if (com.tylermessick.shinobipath.rare.Unique.held(p.server, "six_paths", p.getUUID())) {
            p.displayClientMessage(Component.translatable("final.shinobipath.six_taken").withStyle(ChatFormatting.GRAY), false);
            return;
        }
        com.tylermessick.shinobipath.rare.Unique.claimPublic(p.server, "six_paths", p.getUUID());
        d.sixPaths = true;
        com.tylermessick.shinobipath.guide.Guide.hint(p, "six_paths");
        com.tylermessick.shinobipath.core.Chakra.sync(p, true);
        p.displayClientMessage(Component.translatable("final.shinobipath.six").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
    }

    static boolean unused() { return ShinobiPath.MOD_ID == null; }
}
