package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.TerrainChange;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.6: Pain's Assault (GDD). The Hidden Rain is a city of grey pipe-towers where it never stops raining, built by code
 * a long walk from the Leaf. The S-rank "assault" brings six Vessels (an original stand-in for the Six Paths bodies:
 * Deva, Asura, Human, Animal, Preta, Naraka) down on the Leaf square. Naraka raises fallen Vessels until it falls;
 * Deva ends the fight with a crater-making push; then the chakra threads lead to the Rain Lord, the real body, hiding
 * in a paper shrine. He drops a Rinnegan Fragment.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class RainVillage extends SavedData {
    public static final int R = 40;
    private BlockPos center = BlockPos.ZERO;
    private boolean placed;

    private static final Factory<RainVillage> FACTORY = new Factory<>(RainVillage::new, RainVillage::load, null);

    public static RainVillage get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_rain_village"); }

    private static RainVillage load(CompoundTag t, HolderLookup.Provider p) {
        RainVillage r = new RainVillage();
        r.center = BlockPos.of(t.getLong("center"));
        r.placed = t.getBoolean("placed");
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("center", center.asLong());
        t.putBoolean("placed", placed);
        return t;
    }

    public boolean placed() { return placed; }
    public BlockPos center() { return center; }

    static BlockPos planned(MinecraftServer s) {
        LeafSite leaf = LeafSite.get(s);
        BlockPos base = leaf.placed() ? leaf.marker("square") : s.overworld().getSharedSpawnPos();
        return base.offset(-620, 0, 480);
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 20 != 13 || !com.tylermessick.shinobipath.core.Versions.live("0.6")) return;
        ServerLevel l = s.overworld();
        RainVillage r = get(s);
        if (!r.placed) {
            BlockPos plan = planned(s);
            for (ServerPlayer p : l.players())
                if (p.blockPosition().distSqr(plan.atY(p.getBlockY())) < 200 * 200) {
                    r.center = build(l, plan);
                    r.placed = true;
                    r.setDirty();
                    break;
                }
        }
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            boolean in = r.placed && p.level() == l && p.blockPosition().distSqr(r.center.atY(p.getBlockY())) < (R + 8) * (R + 8);
            String z = in ? "rain" : "";
            if (!z.equals(d.zone)) {
                d.zone = z;
                if (in) p.displayClientMessage(Component.translatable("rain.shinobipath.enter").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), true);
            }
        }
        if (r.placed && s.getTickCount() % 100 == 13) staff(l, r.center);
    }

    /** Grey streets and canals, pipe towers wrapped in chains, and the tall tower at the heart with a statue's head. */
    static BlockPos build(ServerLevel l, BlockPos at) {
        int gy = l.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ());
        BlockPos c = new BlockPos(at.getX(), gy, at.getZ());
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            if (x * x + z * z > R * R) continue;
            for (int y = 0; y < 30; y++) set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            for (int y = -4; y < 0; y++) set(l, c.offset(x, y, z), Blocks.DEEPSLATE.defaultBlockState());
            boolean canal = (Math.abs(x) % 18 == 9 && Math.abs(z) > 6) || (Math.abs(z) % 18 == 9 && Math.abs(x) > 6);
            set(l, c.offset(x, -1, z), canal ? Blocks.WATER.defaultBlockState() : (x + z) % 7 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState());
        }
        int[][] towers = {{-24, -20, 22}, {22, -24, 26}, {-26, 18, 18}, {25, 20, 24}, {0, -30, 16}, {-30, -2, 20}, {30, 0, 17}, {8, 28, 21}};
        for (int[] tw : towers) tower(l, c.offset(tw[0], 0, tw[1]), tw[2], 3);
        tower(l, c, 44, 5);
        // a statue's head of grey blocks set on the top of the tall tower, mouth open toward the city
        BlockPos head = c.above(44);
        for (int x = -4; x <= 4; x++) for (int y = 0; y <= 7; y++) for (int z = -4; z <= 4; z++) {
            boolean mouth = z == 4 && y >= 1 && y <= 2 && Math.abs(x) <= 2;
            if (!mouth) set(l, head.offset(x, y, z), y == 7 || Math.abs(x) == 4 || Math.abs(z) == 4 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        for (int k = -1; k <= 1; k += 2) set(l, head.offset(k * 2, 5, 4), Blocks.SEA_LANTERN.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) set(l, head.offset(x, 0, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
        return c;
    }

    static void tower(ServerLevel l, BlockPos b, int h, int r) {
        for (int y = 0; y < h; y++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            boolean edge = Math.abs(x) == r || Math.abs(z) == r;
            if (!edge) { if (y % 6 == 0) set(l, b.offset(x, y, z), Blocks.GRAY_CONCRETE.defaultBlockState()); continue; }
            BlockState wall = (y % 6 == 3 && (x == 0 || z == 0)) ? Blocks.SEA_LANTERN.defaultBlockState()
                    : (Math.abs(x) == r && Math.abs(z) == r) ? Blocks.IRON_BLOCK.defaultBlockState() : y % 2 == 0 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
            set(l, b.offset(x, y, z), wall);
        }
        for (int y = 0; y < h; y++) set(l, b.offset(r + 1, y, 0), Blocks.CHAIN.defaultBlockState());
        for (int y = 0; y < 3; y++) set(l, b.offset(0, y, r), Blocks.AIR.defaultBlockState());
        for (int y = h; y < h + 3; y++) set(l, b.offset(0, y, 0), Blocks.IRON_BARS.defaultBlockState());
        set(l, b.offset(0, h + 3, 0), Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    static void staff(ServerLevel l, BlockPos c) {
        if (!l.isLoaded(c)) return;
        Object[][] who = {{Role.BROKER, 0, c.offset(6, 0, 6)}, {Role.RAMEN, 0, c.offset(-8, 0, 10)}, {Role.VILLAGER, 0, c.offset(12, 0, -8)},
                {Role.VILLAGER, 1, c.offset(-14, 0, -6)}, {Role.VILLAGER, 2, c.offset(4, 0, 16)}};
        for (Object[] w : who) {
            Role r = (Role) w[0];
            int skin = (int) w[1];
            BlockPos p = (BlockPos) w[2];
            if (!l.getEntitiesOfClass(TownNpc.class, new AABB(p).inflate(r == Role.VILLAGER ? 20 : 4), t -> t.role() == r && t.skin() == skin % r.skins).isEmpty()) continue;
            TownNpc t = VillageReg.TOWN_NPC.get().create(l);
            if (t == null) continue;
            t.setup(r, skin, p, 0f);
            t.moveTo(p.getX() + 0.5, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()), p.getZ() + 0.5, 0f, 0);
            l.addFreshEntity(t);
        }
    }

    // ------------------------------------------------------------- Pain's assault: the six Vessels and the Rain Lord

    static final String[] PATHS = {"deva", "asura", "human", "animal", "preta", "naraka"};

    static CompoundTag tag(NinjaFoe f) { return f.getPersistentData().getCompound("shinobipath_vessel"); }

    static void put(NinjaFoe f, CompoundTag t) { f.getPersistentData().put("shinobipath_vessel", t); }

    /** The Vessels land on the Leaf square, one of each path. */
    static List<NinjaFoe> assault(ServerLevel sl, ServerPlayer p, Vec3 square) {
        List<NinjaFoe> out = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            NinjaFoe f = ArcMissions.spawn(sl, p, Role.VESSEL, i, 5, square.add(Math.cos(a) * 8, 0, Math.sin(a) * 8));
            if (f == null) continue;
            f.setCustomName(Component.translatable("npc.shinobipath.vessel." + PATHS[i]));
            out.add(f);
        }
        for (ServerPlayer o : sl.players())
            if (o.position().distanceTo(square) < 160)
                o.displayClientMessage(Component.translatable("arc.shinobipath.assault.land").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
        return out;
    }

    /** Per-path behavior, once a tick while a Vessel lives. */
    static void tick(NinjaFoe f) {
        ServerLevel sl = (ServerLevel) f.level();
        CompoundTag t = tag(f);
        long now = sl.getGameTime();
        LivingEntity target = f.getTarget();
        if (f.role() == Role.RAIN_LORD) {
            f.setDeltaMovement(0, f.getDeltaMovement().y, 0);
            f.getNavigation().stop();
            return;
        }
        switch (f.skin()) {
            case 0 -> { // Deva: push everything away, every six seconds
                if (now % 120 == 0) {
                    for (LivingEntity e : Fx.around(sl, f.position(), 9, f)) {
                        if (e instanceof NinjaFoe nf && nf.role() == Role.VESSEL) continue;
                        e.hurt(f.damageSources().mobAttack(f), 8f);
                        Fx.knock(e, e.position().subtract(f.position()).normalize().add(0, 0.5, 0), 2.6);
                    }
                    Bosses.fx(sl, "deva_push", f.position().add(0, 1, 0), 9f, 20, null);
                    sl.playSound(null, f.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1f, 0.7f);
                }
            }
            case 2 -> { // Human: grabs close foes and tears at their chakra
                if (now % 80 == 0 && target instanceof ServerPlayer tp && f.distanceTo(tp) < 4) {
                    ShinobiData d = tp.getData(ModAttachments.SHINOBI);
                    d.chakra = Math.max(0, d.chakra - 25);
                    tp.hurt(f.damageSources().mobAttack(f), 6f);
                    tp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
                    com.tylermessick.shinobipath.core.Chakra.sync(tp, true);
                    Bosses.fx(sl, "soul_pull", tp.position().add(0, 1, 0), 1f, 20, null);
                }
            }
            case 3 -> { // Animal: calls a wild giant snake now and then
                if (now % 400 == 0 && target != null && t.getInt("calls") < 3) {
                    t.putInt("calls", t.getInt("calls") + 1);
                    put(f, t);
                    var s = com.tylermessick.shinobipath.invasion.InvasionReg.GIANT_SNAKE.get().create(sl);
                    if (s != null) {
                        s.wild = true;
                        s.wildLife = 600;
                        s.moveTo(f.getX() + 3, f.getY(), f.getZ() + 3, 0, 0);
                        s.setTarget(target);
                        sl.addFreshEntity(s);
                        Bosses.fx(sl, "summon_smoke", s.position().add(0, 1, 0), 3f, 20, null);
                    }
                }
            }
            case 5 -> { // Naraka: raises a fallen Vessel every 25 seconds
                if (now % 500 == 0) {
                    CompoundTag fallen = f.getPersistentData().getCompound("shinobipath_fallen");
                    for (String k : fallen.getAllKeys()) {
                        int skin = fallen.getInt(k);
                        ServerPlayer owner = ArcMissions.playerFor(sl, f);
                        if (owner == null) break;
                        NinjaFoe r = ArcMissions.spawn(sl, owner, Role.VESSEL, skin, 5, f.position().add(2, 0, 0));
                        if (r != null) {
                            r.setCustomName(Component.translatable("npc.shinobipath.vessel." + PATHS[skin]));
                            r.setHealth(r.getMaxHealth() * 0.5f);
                        }
                        fallen.remove(k);
                        ArcMissions.say(owner, "assault.naraka");
                        break;
                    }
                    f.getPersistentData().put("shinobipath_fallen", fallen);
                }
            }
            default -> {}
        }
    }

    /** Preta drinks jutsu: anything but a plain blow heals it instead. Returns the damage left to take. */
    static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        if (f.role() == Role.VESSEL && f.skin() == 4 && src.getDirectEntity() == src.getEntity()
                && src.typeHolder().unwrapKey().map(k -> k.location().getPath().startsWith("jutsu")).orElse(false)) {
            f.heal(amount * 0.5f);
            Bosses.fx((ServerLevel) f.level(), "preta_drink", f.position().add(0, 1, 0), 1.2f, 14, null);
            return 0;
        }
        return amount;
    }

    /** A Vessel falls: Naraka (if alive) remembers it; with Naraka gone and two or fewer left, Deva's last push. */
    static void down(ServerLevel sl, NinjaFoe f, ServerPlayer p, CompoundTag mission) {
        List<NinjaFoe> rest = sl.getEntitiesOfClass(NinjaFoe.class, f.getBoundingBox().inflate(80), o -> o != f && o.isAlive() && o.role() == Role.VESSEL);
        NinjaFoe naraka = rest.stream().filter(o -> o.skin() == 5).findFirst().orElse(null);
        if (naraka != null && f.skin() != 5) {
            CompoundTag fallen = naraka.getPersistentData().getCompound("shinobipath_fallen");
            fallen.putInt(f.getStringUUID(), f.skin());
            naraka.getPersistentData().put("shinobipath_fallen", fallen);
        }
        if (naraka == null && rest.size() <= 2 && !mission.getBoolean("pushed")) {
            mission.putBoolean("pushed", true);
            NinjaFoe deva = rest.stream().filter(o -> o.skin() == 0).findFirst().orElse(rest.isEmpty() ? f : rest.get(0));
            finalPush(sl, deva.position());
            ArcMissions.say(p, "assault.push");
        }
        if (rest.isEmpty()) {
            Vec3 hide = f.position().add(110, 0, 90);
            BlockPos shrine = shrine(sl, BlockPos.containing(hide.x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) hide.x, (int) hide.z), hide.z));
            NinjaFoe lord = ArcMissions.spawn(sl, p, Role.RAIN_LORD, 0, 5, Vec3.atCenterOf(shrine));
            if (lord != null) lord.setCustomName(Component.translatable("npc.shinobipath.rain_lord.name"));
            mission.putInt("stage", 2);
            p.displayClientMessage(Component.translatable("arc.shinobipath.assault.threads", shrine.getX(), shrine.getZ()).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** The last push: a great crater torn out around Deva (it fills back in later) and everything thrown far. */
    static void finalPush(ServerLevel sl, Vec3 at) {
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos c = BlockPos.containing(at);
        int r = 14;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -6; y <= 10; y++) {
            double d = Math.sqrt(x * x + z * z + (y < 0 ? y * y * 4.0 : 0));
            if (d <= r && !(y < -4 + d / 4)) blocks.add(c.offset(x, y, z));
        }
        TerrainChange.set(sl, blocks.stream().collect(java.util.stream.Collectors.toMap(b -> b, b -> Blocks.AIR.defaultBlockState(), (a, b) -> a)),
                TerrainChange.Mode.config(), null, 30f, 20 * 180);
        for (LivingEntity e : Fx.around(sl, at, 22, null)) {
            if (e instanceof NinjaFoe nf && (nf.role() == Role.VESSEL || nf.role() == Role.RAIN_LORD)) continue;
            e.hurt(sl.damageSources().explosion(null, null), 14f);
            Fx.knock(e, e.position().subtract(at).normalize().add(0, 0.8, 0), 3.5);
        }
        Bosses.fx(sl, "deva_push", at.add(0, 1, 0), 22f, 30, null);
        sl.playSound(null, c, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2f, 0.4f);
        sl.playSound(null, c, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2f, 0.5f);
    }

    /** A small shrine of white paper-like blocks among the trees where the Rain Lord sits, fed by chakra threads. */
    static BlockPos shrine(ServerLevel l, BlockPos c) {
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            for (int y = 0; y < 8; y++) {
                boolean wall = (Math.abs(x) == 5 || Math.abs(z) == 5) && y < 6;
                boolean door = z == 5 && Math.abs(x) <= 1 && y < 3;
                set(l, c.offset(x, y, z), wall && !door ? Blocks.WHITE_CONCRETE.defaultBlockState() : y == 6 ? Blocks.WHITE_WOOL.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            set(l, c.offset(x, -1, z), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        set(l, c.offset(0, 0, -3), Blocks.IRON_BLOCK.defaultBlockState());
        for (int k = 0; k < 4; k++) set(l, c.offset(-2 + k, 1 + k % 2, -4), Blocks.CHAIN.defaultBlockState());
        return c.offset(0, 1, -3);
    }

    /** Rinnegan Fragment: a ringed eye shard. In a later chapter it can wake the Rinnegan; for now it hums with power. */
    public static final class Fragment extends Item {
        public Fragment(Properties p) { super(p); }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.rinnegan_fragment.desc").withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public boolean isFoil(ItemStack s) { return true; }

        /** 0.8: sneak-use to try to wake the Rinnegan (one chance in three; the shard is spent either way). */
        @Override
        public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player p, net.minecraft.world.InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (!p.isShiftKeyDown() || !com.tylermessick.shinobipath.core.Versions.live("0.8")) return net.minecraft.world.InteractionResultHolder.pass(s);
            if (p instanceof ServerPlayer sp) com.tylermessick.shinobipath.invasion.War08.awaken(sp, s);
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(s, level.isClientSide);
        }
    }
}
