package com.tylermessick.shinobipath.move.war;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The 0.7 pocket worlds (GDD: Dimensions). Kamui: a pale void scattered with floating stone cubes, where the Kamui user
 * drags a foe for a while. Tsukuyomi: a black ground under a red sky and a huge red moon, where a Tsukuyomi victim is
 * held for a few seconds of "days". Both are built by code at their origin the first time they're used; whoever goes in
 * is brought back where they stood.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Dims {
    private Dims() {}

    public static final ResourceKey<Level> KAMUI = ResourceKey.create(Registries.DIMENSION, ShinobiPath.id("kamui"));
    public static final ResourceKey<Level> TSUKUYOMI = ResourceKey.create(Registries.DIMENSION, ShinobiPath.id("tsukuyomi"));
    /** 0.8: the Pure Land, where a shinobi fallen in the war meets a spirit mentor. */
    public static final ResourceKey<Level> PURE_LAND = ResourceKey.create(Registries.DIMENSION, ShinobiPath.id("pure_land"));
    /** 1.0: the dream of the Infinite Tsukuyomi, and the Horned Empress's realm of five arenas. */
    public static final ResourceKey<Level> DREAM = ResourceKey.create(Registries.DIMENSION, ShinobiPath.id("dream"));
    public static final ResourceKey<Level> EMPRESS = ResourceKey.create(Registries.DIMENSION, ShinobiPath.id("empress"));
    static final String BACK = "shinobipath_pocket_return";

    public static boolean inPocket(Entity e) { return e.level().dimension() == KAMUI || e.level().dimension() == TSUKUYOMI || e.level().dimension() == PURE_LAND
            || e.level().dimension() == DREAM || e.level().dimension() == EMPRESS; }

    static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, y, z), s, 2); }

    static void buildKamui(ServerLevel l) {
        if (l.getBlockState(new BlockPos(0, 63, 0)).is(Blocks.SMOOTH_STONE)) return;
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) set(l, x, 63, z, Blocks.SMOOTH_STONE.defaultBlockState());
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 70; i++) {
            int cx = r.nextInt(120) - 60, cz = r.nextInt(120) - 60, cy = 40 + r.nextInt(60), s = 1 + r.nextInt(4);
            if (Math.abs(cx) < 10 && Math.abs(cz) < 10) continue;
            BlockState b = r.nextInt(4) == 0 ? Blocks.STONE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState();
            for (int x = 0; x < s; x++) for (int y = 0; y < s; y++) for (int z = 0; z < s; z++) set(l, cx + x, cy + y, cz + z, b);
        }
    }

    static void buildTsukuyomi(ServerLevel l) {
        if (l.getBlockState(new BlockPos(0, 63, 0)).is(Blocks.BLACKSTONE)) return;
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) set(l, x, 63, z, (x * 3 + z) % 9 == 0 ? Blocks.CRIMSON_NYLIUM.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
        // a moon of red blocks hanging low in the sky
        for (int x = -7; x <= 7; x++) for (int y = -7; y <= 7; y++) for (int z = -2; z <= 2; z++)
            if (x * x + y * y + z * z * 9 <= 49) set(l, x, 110 + y, -70 + z, Blocks.RED_CONCRETE.defaultBlockState());
        // the crosses
        for (int k = -1; k <= 1; k++) {
            int bx = k * 8;
            for (int y = 64; y < 72; y++) set(l, bx, y, -12, Blocks.DARK_OAK_LOG.defaultBlockState());
            for (int x = -2; x <= 2; x++) set(l, bx + x, 70, -12, Blocks.DARK_OAK_LOG.defaultBlockState());
        }
    }

    static void build(ServerLevel to, ResourceKey<Level> where) {
        if (where == KAMUI) buildKamui(to);
        else if (where == PURE_LAND) buildPureLand(to);
        else if (where == DREAM) buildDream(to);
        else if (where == EMPRESS) com.tylermessick.shinobipath.invasion.Empress.buildAll(to);
        else buildTsukuyomi(to);
    }

    /** Moves {@code e} from one pocket world to another (or within one), keeping where it will return to. */
    public static Entity hop(Entity e, ResourceKey<Level> where, Vec3 at) {
        if (!(e.level() instanceof ServerLevel from)) return null;
        ServerLevel to = from.getServer().getLevel(where);
        if (to == null) return null;
        build(to, where);
        return move(e, to, at);
    }

    /** The dream: a soft pastel garden under a pale sky, pink and white blossom trees and a field of flowers. */
    static void buildDream(ServerLevel l) {
        if (l.getBlockState(new BlockPos(0, 63, 0)).is(Blocks.MOSS_BLOCK)) return;
        java.util.Random r = new java.util.Random(11);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
            set(l, x, 63, z, Blocks.MOSS_BLOCK.defaultBlockState());
            if (r.nextInt(5) == 0) set(l, x, 64, z, (r.nextBoolean() ? Blocks.PINK_TULIP : Blocks.OXEYE_DAISY).defaultBlockState());
        }
        for (int k = 0; k < 9; k++) {
            int tx = r.nextInt(50) - 25, tz = r.nextInt(50) - 25;
            if (Math.abs(tx) < 5 && Math.abs(tz) < 5) continue;
            for (int y = 64; y < 69; y++) set(l, tx, y, tz, Blocks.CHERRY_LOG.defaultBlockState());
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 68; y < 71; y++)
                if (Math.abs(x) + Math.abs(z) + (y - 68) < 5) set(l, tx + x, y, tz + z, (k % 2 == 0 ? Blocks.CHERRY_LEAVES : Blocks.WHITE_WOOL).defaultBlockState());
        }
    }

    /** A white floor of calcite and quartz, a still pool, and tall pale pillars with glowing caps reaching into white light. */
    static void buildPureLand(ServerLevel l) {
        if (l.getBlockState(new BlockPos(0, 63, 0)).is(Blocks.CALCITE)) return;
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++)
            set(l, x, 63, z, Math.abs(x) + Math.abs(z) < 3 ? Blocks.CALCITE.defaultBlockState()
                    : (x + z) % 4 == 0 ? Blocks.QUARTZ_BLOCK.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
        for (int x = -3; x <= 3; x++) for (int z = -10; z <= -6; z++) set(l, x, 63, z, Blocks.WATER.defaultBlockState());
        int[][] pillars = {{-12, -12}, {12, -12}, {-12, 12}, {12, 12}, {0, -16}, {-16, 0}, {16, 0}};
        for (int[] pc : pillars) {
            for (int y = 64; y < 78; y++) set(l, pc[0], y, pc[1], Blocks.QUARTZ_PILLAR.defaultBlockState());
            set(l, pc[0], 78, pc[1], Blocks.SEA_LANTERN.defaultBlockState());
        }
        set(l, 0, 64, -2, Blocks.SEA_LANTERN.defaultBlockState());
    }

    /** Sends {@code e} into a pocket world at {@code at} (local to its origin), back where it was after {@code ticks}. */
    public static boolean send(Entity e, ResourceKey<Level> where, Vec3 at, int ticks) {
        if (!(e.level() instanceof ServerLevel from) || inPocket(e)) return false;
        ServerLevel to = from.getServer().getLevel(where);
        if (to == null) return false;
        build(to, where);
        CompoundTag r = new CompoundTag();
        r.putString("dim", from.dimension().location().toString());
        r.putDouble("x", e.getX()); r.putDouble("y", e.getY()); r.putDouble("z", e.getZ());
        e.getPersistentData().put(BACK, r);
        Entity moved = move(e, to, at);
        if (moved == null) return false;
        java.util.UUID id = moved.getUUID();
        com.tylermessick.shinobipath.move.Scheduler.schedule(ticks, () -> {
            Entity now = to.getEntity(id);
            if (now == null && e instanceof ServerPlayer sp) now = sp.server.getPlayerList().getPlayer(id);
            if (now != null && now.isAlive()) bringBack(now);
        });
        return true;
    }

    static Entity move(Entity e, ServerLevel to, Vec3 at) {
        if (e instanceof ServerPlayer p) { p.teleportTo(to, at.x, at.y, at.z, p.getYRot(), p.getXRot()); return p; }
        return e.changeDimension(new DimensionTransition(to, at, Vec3.ZERO, e.getYRot(), e.getXRot(), DimensionTransition.DO_NOTHING));
    }

    public static void bringBack(Entity e) {
        if (!(e.level() instanceof ServerLevel here)) return;
        CompoundTag r = e.getPersistentData().getCompound(BACK);
        e.getPersistentData().remove(BACK);
        ServerLevel back = here.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(r.getString("dim").isEmpty() ? "minecraft:overworld" : r.getString("dim"))));
        if (back == null) back = here.getServer().overworld();
        BlockPos sp = back.getSharedSpawnPos();
        Vec3 at = r.contains("x") ? new Vec3(r.getDouble("x"), r.getDouble("y"), r.getDouble("z")) : Vec3.atBottomCenterOf(sp);
        if (!inPocket(e)) return;
        move(e, back, at);
    }

    /** A player who logs back in while stranded in a pocket world is sent home. */
    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && inPocket(p)) bringBack(p);
    }

    /** Nobody dies in a pocket world: they wake up at home, badly hurt. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onDeath(LivingDeathEvent e) {
        LivingEntity v = e.getEntity();
        if (!(v instanceof ServerPlayer p) || !inPocket(p)) return;
        e.setCanceled(true);
        p.setHealth(Math.max(4, p.getMaxHealth() * 0.2f));
        p.displayClientMessage(Component.translatable("pocket.shinobipath.wake").withStyle(ChatFormatting.GRAY), false);
        bringBack(p);
    }
}
