package com.tylermessick.shinobipath.compat;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Waystones (optional): every shinobi village gets a waystone by its bell, named for the village, so a player who has
 * visited can warp back. If Waystones already generated one in the village, that one is renamed instead of adding a
 * second. Called through reflection so the mod needs nothing from Waystones to build or run without it.
 */
public final class WaystonesCompat {
    private WaystonesCompat() {}

    public static boolean loaded() { return ModList.get() != null && ModList.get().isLoaded("waystones"); }

    /** Gives the village by {@code bell} a waystone called {@code name}. Returns where it stands, or null. */
    public static BlockPos village(ServerLevel l, BlockPos bell, Component name) {
        if (!loaded()) return null;
        try {
            Class<?> api = Class.forName("net.blay09.mods.waystones.api.WaystonesAPI");
            Class<?> wsType = Class.forName("net.blay09.mods.waystones.api.Waystone");
            Method getPos = wsType.getMethod("getPos"), getDim = wsType.getMethod("getDimension");
            // one already in the village (Waystones makes its own in some villages): name it for the village
            @SuppressWarnings("unchecked")
            Stream<Object> all = (Stream<Object>) api.getMethod("getAllWaystones", net.minecraft.server.MinecraftServer.class).invoke(null, l.getServer());
            Object near = all.filter(w -> {
                try {
                    return l.dimension().equals(getDim.invoke(w)) && ((BlockPos) getPos.invoke(w)).closerThan(bell, 64);
                } catch (Exception e) { return false; }
            }).findFirst().orElse(null);
            if (near != null) {
                rename(near, name);
                return (BlockPos) getPos.invoke(near);
            }
            BlockPos at = spot(l, bell);
            if (at == null) return null;
            Class<?> styles = Class.forName("net.blay09.mods.waystones.api.WaystoneStyles");
            Class<?> styleType = Class.forName("net.blay09.mods.waystones.api.WaystoneStyle");
            Object style = styles.getField("DEFAULT").get(null);
            Optional<?> made = (Optional<?>) api.getMethod("placeWaystone", net.minecraft.world.level.Level.class, BlockPos.class, styleType).invoke(null, l, at, style);
            if (made.isEmpty()) return null;
            rename(made.get(), name);
            ShinobiPath.LOG.info("Waystone placed for {} at {}", name.getString(), at);
            return at;
        } catch (Throwable t) {
            ShinobiPath.LOG.warn("Waystones integration skipped: {}", t.toString());
            return null;
        }
    }

    private static void rename(Object waystone, Component name) throws Exception {
        Class<?> mutable = Class.forName("net.blay09.mods.waystones.api.MutableWaystone");
        if (mutable.isInstance(waystone)) mutable.getMethod("setName", Component.class).invoke(waystone, name);
    }

    /** Open ground three to five blocks from the bell, two blocks of air above solid footing. */
    static BlockPos spot(ServerLevel l, BlockPos bell) {
        for (int r = 3; r <= 6; r++)
            for (Direction d : Direction.Plane.HORIZONTAL)
                for (int dy = 2; dy >= -3; dy--) {
                    BlockPos p = bell.relative(d, r).above(dy);
                    if (!l.isLoaded(p)) continue;
                    if (l.getBlockState(p).canBeReplaced() && l.getBlockState(p.above()).canBeReplaced()
                            && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP)) return p;
                }
        return null;
    }
}
