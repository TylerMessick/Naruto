package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.List;

/**
 * Akatsuki rings (GDD 0.5): ten per server. A rogue who has brought down three or more bosses may put one on and join;
 * a ring-holder gets 25% more chakra and may wear the red-cloud cloak. Killing a ring-holder drops the ring.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class Rings extends SavedData {
    public static final List<String> NAMES = List.of("zero", "blue", "vermilion", "white", "north", "south", "three", "jewel", "void", "black");
    public static final int BOSS_KILLS = 3;
    public static final String KILLS = "shinobipath_boss_kills";

    private final CompoundTag held = new CompoundTag();
    private static final Factory<Rings> FACTORY = new Factory<>(Rings::new, Rings::load, null);

    static Rings get(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(FACTORY, "shinobipath_rings"); }

    private static Rings load(CompoundTag t, HolderLookup.Provider p) { Rings r = new Rings(); r.held.merge(t.getCompound("held")); return r; }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider p) { t.put("held", held.copy()); return t; }

    /** A ring not worn by anyone and not lying around as an item already handed out, or "" if all ten are out. */
    public static String free(MinecraftServer s) {
        Rings r = get(s);
        for (String n : NAMES) if (!r.held.contains(n)) return n;
        return "";
    }

    public static ItemStack stack(String name) {
        ItemStack s = new ItemStack(InvasionReg.AKATSUKI_RING.get());
        CompoundTag t = new CompoundTag();
        t.putString("ring", name);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    static String nameOf(ItemStack s) {
        CustomData c = s.get(DataComponents.CUSTOM_DATA);
        return c == null ? "" : c.copyTag().getString("ring");
    }

    /** Hands out a fresh ring (marked taken as an item) as a reward, or nothing if all ten are out. */
    public static ItemStack reward(MinecraftServer s) {
        String n = free(s);
        if (n.isEmpty()) return ItemStack.EMPTY;
        Rings r = get(s);
        r.held.putString(n, "item");
        r.setDirty();
        return stack(n);
    }

    /** The bound ring a member keeps after joining: taken back when they lose membership, so it never duplicates. */
    static void unbind(ServerPlayer p) {
        com.tylermessick.shinobipath.core.Carried.take(p, st -> {
            if (!st.is(InvasionReg.AKATSUKI_RING.get())) return false;
            CustomData c = st.get(DataComponents.CUSTOM_DATA);
            return c != null && c.copyTag().hasUUID("owner") && c.copyTag().getUUID("owner").equals(p.getUUID());
        }, 64);
    }

    /** Takes the ring off a player (pardon or death) and gives it back as an item. */
    static void give(ServerPlayer p, ShinobiData d) {
        unbind(p);
        ItemStack ring = stack(d.ring);
        Rings r = get(p.server);
        r.held.putString(d.ring, "item");
        r.setDirty();
        d.ring = "";
        if (!p.getInventory().add(ring)) p.drop(ring, false);
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isCanceled()) return;
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (d.ring.isEmpty()) return;
        unbind(p);
        ItemStack ring = stack(d.ring);
        Rings r = get(p.server);
        r.held.putString(d.ring, "item");
        r.setDirty();
        d.ring = "";
        d.faction = Factions.ROGUE;
        p.drop(ring, true, false);
    }

    /** Count a boss kill for the player who landed the last blow. */
    public static void bossKilled(ServerPlayer p) {
        p.getPersistentData().putInt(KILLS, p.getPersistentData().getInt(KILLS) + 1);
    }

    public static final class RingItem extends Item {
        public RingItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
            ItemStack s = pl.getItemInHand(hand);
            if (!(pl instanceof ServerPlayer p)) return InteractionResultHolder.success(s);
            ShinobiData d = p.getData(ModAttachments.SHINOBI);
            String name = nameOf(s);
            int kills = p.getPersistentData().getInt(KILLS);
            CustomData cd = s.get(DataComponents.CUSTOM_DATA);
            boolean othersRing = cd != null && cd.copyTag().hasUUID("owner") && !cd.copyTag().getUUID("owner").equals(p.getUUID());
            String why = name.isEmpty() ? "blank" : othersRing ? "taken" : !d.ring.isEmpty() ? "already" : !Factions.rogue(d) ? "loyal" : kills < BOSS_KILLS ? "unproven" : null;
            if (why != null) {
                p.displayClientMessage(Component.translatable("item.shinobipath.akatsuki_ring." + why, BOSS_KILLS, kills).withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(s);
            }
            d.ring = name;
            d.faction = Factions.AKATSUKI;
            Rings r = get(p.server);
            r.held.putUUID(name, p.getUUID());
            r.setDirty();
            // the ring stays yours to wear (a Curios ring slot shows it); it's bound so nobody else can join with it
            CompoundTag bound = cd == null ? new CompoundTag() : cd.copyTag();
            bound.putUUID("owner", p.getUUID());
            s.set(DataComponents.CUSTOM_DATA, CustomData.of(bound));
            ItemStack cloak = new ItemStack(InvasionReg.AKATSUKI_CLOAK.get());
            if (!p.getInventory().add(cloak)) p.drop(cloak, false);
            com.tylermessick.shinobipath.guide.Guide.hint(p, "akatsuki");
            p.displayClientMessage(Component.translatable("item.shinobipath.akatsuki_ring.joined", Component.translatable("ring.shinobipath." + name))
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            level.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8f, 0.6f);
            Chakra.sync(p, true);
            return InteractionResultHolder.consume(s);
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            String n = nameOf(s);
            if (!n.isEmpty()) out.add(Component.translatable("ring.shinobipath." + n).withStyle(ChatFormatting.RED));
            out.add(Component.translatable("item.shinobipath.akatsuki_ring.desc", BOSS_KILLS).withStyle(ChatFormatting.GRAY));
        }
    }
}
