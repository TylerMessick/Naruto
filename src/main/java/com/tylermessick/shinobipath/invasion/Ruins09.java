package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.move.Fx;
import com.tylermessick.shinobipath.move.Scheduler;
import com.tylermessick.shinobipath.village.Bosses;
import com.tylermessick.shinobipath.village.NinjaFoe;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Ancient ruins (0.9; GDD: Locations, "clues to the final arcs; dimension gateways"). An S-rank mission leads to a
 * white-stone plaza of broken pillars under two great horn-shaped arches, guarded by the Horned Sentinel, a construct
 * that drinks jutsu and throws them back. Behind it stands a dead gateway of black stone. Clearing the ruins gives the
 * tablet (lore for the last arc) and tells the world the moon has changed.
 */
public final class Ruins09 {
    private Ruins09() {}

    /** World flags for the last arc: the ruins were cleared and where their gateway stands. */
    public static final class State extends SavedData {
        public boolean cleared, empressDown;
        public long gate;
        private static final Factory<State> FACTORY = new Factory<>(State::new, State::load, null);

        public static State get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_ruins"); }

        static State load(CompoundTag t, HolderLookup.Provider p) {
            State s = new State();
            s.cleared = t.getBoolean("cleared");
            s.gate = t.getLong("gate");
            s.empressDown = t.getBoolean("empressDown");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
            t.putBoolean("cleared", cleared);
            t.putLong("gate", gate);
            t.putBoolean("empressDown", empressDown);
            return t;
        }
    }

    static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, 2); }

    /** Builds the ruins on the surface at {@code at}; returns where the guardian stands. */
    public static BlockPos build(ServerLevel l, BlockPos at) {
        BlockPos c = new BlockPos(at.getX(), l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX(), at.getZ()), at.getZ());
        java.util.Random r = new java.util.Random(c.asLong());
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            for (int y = 0; y < 12; y++) set(l, c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            for (int y = -3; y < 0; y++) {
                BlockState s = (x + z) % 5 == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                        : (x * 7 + z * 3) % 4 == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
                if (Math.abs(x) > 12 && r.nextInt(3) == 0) s = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                set(l, c.offset(x, y, z), s);
            }
        }
        // broken pillars along both sides
        for (int k = 0; k < 6; k++) for (int sx = -1; sx <= 1; sx += 2) {
            BlockPos base = c.offset(sx * 10, 0, -10 + k * 4);
            int h = 2 + r.nextInt(6);
            for (int y = 0; y < h; y++) set(l, base.above(y), Blocks.QUARTZ_PILLAR.defaultBlockState());
            if (h < 5) set(l, base.offset(sx, 0, 1), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        }
        // two horn arches leaning in over the plaza
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int y = 0; y < 14; y++) {
                int lean = y < 6 ? 0 : (y - 5) / 2;
                set(l, c.offset(sx * (6 - lean), y, 4), Blocks.CALCITE.defaultBlockState());
                set(l, c.offset(sx * (6 - lean), y, 5), Blocks.CALCITE.defaultBlockState());
            }
            set(l, c.offset(sx * 2, 14, 4), Blocks.END_ROD.defaultBlockState());
        }
        // the dead gateway: a black frame around crying stone
        BlockPos g = c.offset(0, 0, 12);
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 7; y++) {
            boolean frame = Math.abs(x) == 3 || y == 0 || y == 7;
            set(l, g.offset(x, y, 0), frame ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.CRYING_OBSIDIAN.defaultBlockState());
        }
        State.get(l.getServer()).gate = g.asLong();
        State.get(l.getServer()).setDirty();
        return c.offset(0, 0, 6);
    }

    // ------------------------------------------------------------- the Horned Sentinel

    static CompoundTag tag(NinjaFoe f) {
        if (!f.getPersistentData().contains("shinobipath_sentinel")) f.getPersistentData().put("shinobipath_sentinel", new CompoundTag());
        return f.getPersistentData().getCompound("shinobipath_sentinel");
    }

    static void say(ServerLevel sl, NinjaFoe f, String key, ChatFormatting c) {
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, f.getBoundingBox().inflate(48)))
            p.displayClientMessage(Component.translatable("ruins.shinobipath." + key).withStyle(c), false);
    }

    public static void tick(NinjaFoe f) {
        if (f.allyOf != null) return;
        ServerLevel sl = (ServerLevel) f.level();
        long now = sl.getGameTime();
        LivingEntity t = f.getTarget();
        if (t == null || !t.isAlive()) return;
        // horn beam: a straight white line, telegraphed for a second
        if (now % 120 == 0) {
            Vec3 from = f.position().add(0, f.getBbHeight() * 0.9, 0), dir = t.position().add(0, 1, 0).subtract(from).normalize();
            Bosses.fx(sl, "horn_beam_mark", from, 24f, 20, dir);
            Scheduler.schedule(20, () -> {
                if (!f.isAlive()) return;
                Bosses.fx(sl, "horn_beam", from, 24f, 14, dir);
                for (LivingEntity e : Fx.line(sl, from, from.add(dir.scale(24)), 1.3, f)) e.hurt(f.damageSources().indirectMagic(f, f), 18f);
                sl.playSound(null, f.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5f, 1.6f);
            });
        }
        // gravity well: drags everyone in, then throws them out
        if (now % 220 == 60) {
            say(sl, f, "well", ChatFormatting.LIGHT_PURPLE);
            Bosses.fxPublic(sl, "sentinel_well", f, 40);
            for (int k = 0; k < 8; k++) Scheduler.schedule(k * 4, () -> {
                if (!f.isAlive()) return;
                for (LivingEntity e : Fx.around(sl, f.position(), 16, f)) Fx.pull(e, f.position(), 0.5);
            });
            Scheduler.schedule(40, () -> {
                if (!f.isAlive()) return;
                for (LivingEntity e : Fx.around(sl, f.position(), 5, f)) {
                    e.hurt(f.damageSources().mobAttack(f), 12f);
                    Fx.knock(e, e.position().subtract(f.position()).normalize().add(0, 0.6, 0), 2.0);
                }
                Bosses.fxAt(sl, "deva_push", f.position().add(0, 1, 0), 5f, 16);
            });
        }
    }

    /** It drinks jutsu: every third one that lands is thrown back at its caster. */
    public static float onHurt(NinjaFoe f, DamageSource src, float amount) {
        if (f.allyOf != null || !(src.getEntity() instanceof LivingEntity att)) return amount;
        boolean jutsu = src.is(com.tylermessick.shinobipath.move.Hit.JUTSU) || src.is(com.tylermessick.shinobipath.move.Hit.JUTSU_PIERCE);
        if (!jutsu) return amount;
        CompoundTag t = tag(f);
        int n = t.getInt("drunk") + 1;
        t.putInt("drunk", n);
        if (n % 3 != 0) return amount * 0.5f;
        ServerLevel sl = (ServerLevel) f.level();
        Vec3 from = f.position().add(0, f.getBbHeight() * 0.7, 0), dir = att.position().add(0, 1, 0).subtract(from).normalize();
        Bosses.fx(sl, "sentinel_return", from, (float) from.distanceTo(att.position()), 12, dir);
        att.hurt(f.damageSources().indirectMagic(f, f), Math.min(24f, amount * 1.2f));
        if (att instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("ruins.shinobipath.return").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return 0f;
    }

    /** The ruins are cleared for the first time on this world: the last arc begins to stir. */
    public static void cleared(ServerPlayer p) {
        State s = State.get(p.server);
        if (s.cleared) return;
        s.cleared = true;
        s.setDirty();
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            o.displayClientMessage(Component.translatable("ruins.shinobipath.moon").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), false);
            o.level().playSound(null, o.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1f, 0.5f);
        }
    }

    /** The ruins' tablet: use it to read what the carvings say. */
    public static final class Tablet extends Item {
        public Tablet(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            if (!level.isClientSide)
                for (int i = 1; i <= 5; i++) p.displayClientMessage(Component.translatable("item.shinobipath.otsutsuki_tablet.line" + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY), false);
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.otsutsuki_tablet.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
