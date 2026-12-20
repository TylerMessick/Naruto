package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Mindscape (GDD: Mindscape): a jinchuriki's inner world, a flooded stone hall with the beast's cage at the far
 * end. Meditate to go in. Each visit, the beast's will comes out to test you: beat it and your bond grows (bond 1
 * unlocks the cloak and its Air Bullet, bond 2 the full beast). Fall in there and you simply wake up. Meditate again
 * inside to leave.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Mindscape {
    private Mindscape() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, ShinobiPath.id("mindscape"));
    static final String RETURN = "shinobipath_mind_return";

    static boolean inside(ServerPlayer p) { return p.level().dimension() == KEY; }

    public static void toggle(ServerPlayer p) {
        if (inside(p)) { leave(p); return; }
        ServerLevel ms = p.server.getLevel(KEY);
        if (ms == null) return;
        CompoundTag r = new CompoundTag();
        r.putString("dim", p.level().dimension().location().toString());
        r.putDouble("x", p.getX()); r.putDouble("y", p.getY()); r.putDouble("z", p.getZ());
        p.getPersistentData().put(RETURN, r);
        build(ms);
        p.teleportTo(ms, 0.5, 66, 14.5, 180, 0);
        ms.playSound(null, p.blockPosition(), SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.PLAYERS, 1f, 0.6f);
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.bijuuBond < 2) {
            for (Bijuu old : ms.getEntitiesOfClass(Bijuu.class, new net.minecraft.world.phys.AABB(-40, 50, -40, 40, 100, 40))) old.discard();
            Bijuu will = BeastKind.of(d.bijuu).type().create(ms);
            if (will != null) {
                will.moveTo(0.5, 66, -12.5, 0, 0);
                will.setMode(Bijuu.Mode.WILL);
                will.setTarget(p);
                ms.addFreshEntity(will);
            }
            p.displayClientMessage(Component.translatable("bijuu.shinobipath.mind_enter").withStyle(ChatFormatting.GOLD), false);
        } else if (d.bijuuBond == 2 && com.tylermessick.shinobipath.core.Versions.live("0.7")) {
            // the bond quest (GDD): before the beast will lend you its full body, face your own dark self
            for (var old : ms.getEntitiesOfClass(com.tylermessick.shinobipath.village.NinjaFoe.class, new net.minecraft.world.phys.AABB(-40, 50, -40, 40, 100, 40))) old.discard();
            var dark = com.tylermessick.shinobipath.village.VillageReg.SHINOBI.get().create(ms);
            if (dark != null) {
                dark.setup(com.tylermessick.shinobipath.village.Role.DARK_SELF, 0, 5);
                dark.moveTo(0.5, 66, -6.5, 0, 0);
                dark.setTarget(p);
                dark.setCustomName(Component.translatable("npc.shinobipath.dark_self.name", p.getDisplayName()));
                ms.addFreshEntity(dark);
            }
            p.displayClientMessage(Component.translatable("bijuu.shinobipath.mind_dark").withStyle(ChatFormatting.DARK_PURPLE), false);
        } else {
            p.displayClientMessage(Component.translatable("bijuu.shinobipath.mind_calm").withStyle(ChatFormatting.GOLD), false);
        }
    }

    static void leave(ServerPlayer p) {
        CompoundTag r = p.getPersistentData().getCompound(RETURN);
        ServerLevel back = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(r.getString("dim").isEmpty() ? "minecraft:overworld" : r.getString("dim"))));
        if (back == null) back = p.server.overworld();
        BlockPos sp = back.getSharedSpawnPos();
        double x = r.contains("x") ? r.getDouble("x") : sp.getX(), y = r.contains("y") ? r.getDouble("y") : sp.getY(), z = r.contains("z") ? r.getDouble("z") : sp.getZ();
        p.teleportTo(back, x, y, z, p.getYRot(), 0);
        p.getPersistentData().remove(RETURN);
    }

    static void willBeaten(ServerPlayer p) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.bijuu.isEmpty()) return;
        d.bijuuBond = Math.min(2, d.bijuuBond + 1);
        p.displayClientMessage(Component.translatable("bijuu.shinobipath.bond_" + d.bijuuBond).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 0.8f);
        Chakra.sync(p, true);
        com.tylermessick.shinobipath.move.Scheduler.schedule(60, () -> { if (inside(p)) leave(p); });
    }

    /** The dark self falls: the beast trusts you fully (bond 3), and Full Tailed Beast Mode opens. */
    public static void darkBeaten(ServerLevel ms) {
        for (ServerPlayer p : ms.players()) {
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            if (d.bijuu.isEmpty() || d.bijuuBond != 2) continue;
            d.bijuuBond = 3;
            p.displayClientMessage(Component.translatable("bijuu.shinobipath.bond_3").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 0.6f);
            Chakra.sync(p, true);
            com.tylermessick.shinobipath.move.Scheduler.schedule(60, () -> { if (inside(p)) leave(p); });
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && inside(p)) {
            e.setCanceled(true);
            p.setHealth(p.getMaxHealth() * 0.5f);
            p.removeAllEffects();
            p.displayClientMessage(Component.translatable("bijuu.shinobipath.mind_wake"), false);
            leave(p);
        }
    }

    static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, y, z), s, 2); }

    /** The hall: 25 wide, 45 long, a shallow water floor, columns, and the barred cage with its paper seal. */
    static void build(ServerLevel l) {
        if (l.getBlockState(new BlockPos(0, 64, 0)).is(Blocks.DEEPSLATE_TILES)) return;
        int hw = 12, h = 14;
        for (int x = -hw - 1; x <= hw + 1; x++) for (int z = -24; z <= 20; z++) for (int y = 63; y <= 64 + h; y++) {
            boolean wall = Math.abs(x) > hw || z == -24 || z == 20 || y == 63 || y == 64 + h;
            BlockState s = wall ? (y == 63 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState())
                    : y == 64 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : y == 65 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
            set(l, x, y, z, s);
        }
        for (int z = -16; z <= 16; z += 8) for (int sx = -1; sx <= 1; sx += 2) for (int y = 65; y < 64 + h; y++) {
            set(l, sx * 8, y, z, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            if (y == 64 + h - 2) set(l, sx * 8, y, z + (sx > 0 ? 0 : 0), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // the cage across the far end, its gate standing open, and the seal over the gate
        for (int x = -hw; x <= hw; x++) for (int y = 65; y < 64 + h; y++) {
            if (Math.abs(x) <= 2 && y <= 70) continue;
            set(l, x, y, -6, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int x = -1; x <= 1; x++) for (int y = 71; y <= 73; y++) set(l, x, y, -6, Blocks.WHITE_WOOL.defaultBlockState());
        set(l, 0, 72, -6, Blocks.RED_WOOL.defaultBlockState());
        for (int y = 65; y < 64 + h; y += 3) { set(l, -hw, y, 0, Blocks.SEA_LANTERN.defaultBlockState()); set(l, hw, y, 0, Blocks.SEA_LANTERN.defaultBlockState()); }
    }
}
