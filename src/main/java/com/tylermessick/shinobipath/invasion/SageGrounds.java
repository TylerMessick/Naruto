package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.Rank;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.village.Role;
import com.tylermessick.shinobipath.village.TownNpc;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The two hidden Sage questlines of 0.6 (GDD: Sage Mode). Ryuchi Cave opens to a snake-contract Jonin who wanders the
 * dripstone caves; Shikkotsu Forest opens to any Jonin without a sage art who walks the dark forest. Each holds an
 * elder (original designs) who sets the same trial as Mount Myoboku: fill the natural energy bar to 100 and stop.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class SageGrounds extends SavedData {
    private BlockPos cave = BlockPos.ZERO, forest = BlockPos.ZERO, toads = BlockPos.ZERO;
    private boolean hasCave, hasForest, hasToads;

    private static final Factory<SageGrounds> FACTORY = new Factory<>(SageGrounds::new, SageGrounds::load, null);

    static SageGrounds get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_sage_grounds"); }

    private static SageGrounds load(CompoundTag t, HolderLookup.Provider p) {
        SageGrounds g = new SageGrounds();
        g.cave = BlockPos.of(t.getLong("cave"));
        g.forest = BlockPos.of(t.getLong("forest"));
        g.hasCave = t.getBoolean("hasCave");
        g.hasForest = t.getBoolean("hasForest");
        g.toads = BlockPos.of(t.getLong("toads"));
        g.hasToads = t.getBoolean("hasToads");
        return g;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("cave", cave.asLong());
        t.putLong("forest", forest.asLong());
        t.putBoolean("hasCave", hasCave);
        t.putBoolean("hasForest", hasForest);
        t.putLong("toads", toads.asLong());
        t.putBoolean("hasToads", hasToads);
        return t;
    }

    /** Where an animal's home stands, if it has been found: snake cave, slug forest, toad mountain. */
    public static BlockPos home(MinecraftServer s, String contract) {
        SageGrounds g = get(s);
        return switch (contract) {
            case "snake" -> g.hasCave ? g.cave : null;
            case "slug" -> g.hasForest ? g.forest : null;
            case "toad" -> g.hasToads ? g.toads : null;
            default -> null;
        };
    }

    public static void toadsAt(MinecraftServer s, BlockPos p) {
        SageGrounds g = get(s);
        g.toads = p;
        g.hasToads = true;
        g.setDirty();
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    static boolean jonin(ShinobiData d) { return d.rank.tier() >= Rank.JONIN.tier() && d.sage.isEmpty(); }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 100 != 33 || !com.tylermessick.shinobipath.core.Versions.live("0.6")) return;
        ServerLevel l = server.overworld();
        SageGrounds g = get(server);
        for (ServerPlayer p : l.players()) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (!g.hasCave && jonin(d) && d.contract.equals("snake") && l.getBiome(p.blockPosition()).is(Biomes.DRIPSTONE_CAVES)) {
                g.cave = cave(l, p.blockPosition().offset(12, 0, 12));
                g.hasCave = true;
                g.setDirty();
                p.displayClientMessage(Component.translatable("sage.shinobipath.cave.found").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC), false);
            }
            if (!g.hasForest && jonin(d) && l.getBiome(p.blockPosition()).is(Biomes.DARK_FOREST)) {
                BlockPos at = p.blockPosition().offset(30, 0, 30);
                g.forest = forest(l, new BlockPos(at.getX(), Dens.ground(l, at.getX(), at.getZ()), at.getZ()));
                g.hasForest = true;
                g.setDirty();
                p.displayClientMessage(Component.translatable("sage.shinobipath.forest.found").withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC), false);
            }
        }
        if (g.hasCave) staff(l, g.cave, Role.SNAKE_SAGE);
        if (g.hasForest) staff(l, g.forest, Role.SLUG_SAGE);
    }

    static void staff(ServerLevel l, BlockPos p, Role r) {
        if (!l.isLoaded(p)) return;
        if (!l.getEntitiesOfClass(TownNpc.class, new AABB(p).inflate(10), t -> t.role() == r).isEmpty()) return;
        TownNpc t = VillageReg.TOWN_NPC.get().create(l);
        if (t == null) return;
        t.setup(r, 0, p, 0f);
        t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0f, 0);
        l.addFreshEntity(t);
    }

    /** A hollow in the rock: white calcite walls, pale serpent pillars of bone, a still pool, a stone seat. */
    static BlockPos cave(ServerLevel l, BlockPos at) {
        BlockPos c = at;
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = -1; y <= 9; y++) {
            double d = Math.sqrt(x * x + z * z + (y - 3) * (y - 3) * 1.6);
            if (d > 10.5) continue;
            BlockPos q = c.offset(x, y, z);
            if (d > 9.3) set(l, q, (x + y + z) % 4 == 0 ? Blocks.SMOOTH_BASALT.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
            else set(l, q, y == -1 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        int[][] pillars = {{-6, -6}, {6, -6}, {-6, 6}, {6, 6}};
        for (int[] pl : pillars) for (int y = 0; y < 8; y++)
            set(l, c.offset(pl[0], y, pl[1]), y % 3 == 2 ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int z = 3; z <= 6; z++) set(l, c.offset(x, -1, z), Blocks.WATER.defaultBlockState());
        set(l, c.offset(0, 0, -6), Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState());
        set(l, c.offset(0, 8, 0), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        return c;
    }

    /** A ring of huge mossy mushrooms around a damp clearing of moss and clay, with a slime pool at its heart. */
    static BlockPos forest(ServerLevel l, BlockPos c) {
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            if (x * x + z * z > 196) continue;
            for (int y = 0; y < 16; y++) set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            set(l, c.offset(x, -1, z), (x * 7 + z * 3) % 5 == 0 ? Blocks.CLAY.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState());
        }
        for (int k = 0; k < 7; k++) {
            double a = Math.PI * 2 * k / 7;
            BlockPos b = c.offset((int) (Math.cos(a) * 10), 0, (int) (Math.sin(a) * 10));
            int h = 6 + k % 3 * 2;
            for (int y = 0; y < h; y++) set(l, b.above(y), Blocks.MUSHROOM_STEM.defaultBlockState());
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                if (dx * dx + dz * dz <= 10) set(l, b.offset(dx, h, dz), k % 2 == 0 ? Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (x * x + z * z <= 5) set(l, c.offset(x, -1, z + 5), Blocks.SLIME_BLOCK.defaultBlockState());
        return c;
    }
}
