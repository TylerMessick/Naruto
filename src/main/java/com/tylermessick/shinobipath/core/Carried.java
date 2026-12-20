package com.tylermessick.shinobipath.core;

import com.tylermessick.shinobipath.compat.CuriosCompat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * What a player carries, including what's inside a carried container item: a Sophisticated Backpack in the inventory or
 * worn on the back (Curios), a shulker-style pouch, anything that exposes an item handler. Mission hand-ins, exam scrolls
 * and the like count and take from there too, so packing your gear away never fails a check.
 */
public final class Carried {
    private Carried() {}

    /** The player's own inventory stacks (main, armor, offhand) plus Curios slots. */
    static List<ItemStack> top(Player p) {
        List<ItemStack> out = new ArrayList<>(p.getInventory().items);
        out.addAll(p.getInventory().offhand);
        out.addAll(CuriosCompat.worn(p));
        return out;
    }

    /** Item handlers of carried containers, one level deep. */
    static List<IItemHandler> packs(Player p) {
        List<IItemHandler> out = new ArrayList<>();
        for (ItemStack s : top(p)) {
            if (s.isEmpty() || s.getCount() != 1) continue;
            IItemHandler h = s.getCapability(Capabilities.ItemHandler.ITEM);
            if (h != null) out.add(h);
        }
        return out;
    }

    public static int count(Player p, Predicate<ItemStack> match) {
        int n = 0;
        for (ItemStack s : top(p)) if (match.test(s)) n += s.getCount();
        for (IItemHandler h : packs(p)) for (int i = 0; i < h.getSlots(); i++) {
            ItemStack s = h.getStackInSlot(i);
            if (!s.isEmpty() && match.test(s)) n += s.getCount();
        }
        return n;
    }

    public static boolean has(Player p, Predicate<ItemStack> match) { return count(p, match) > 0; }

    /** Removes up to {@code n} matching items, inventory first, then carried containers. Returns how many were taken. */
    public static int take(Player p, Predicate<ItemStack> match, int n) {
        int left = n;
        for (ItemStack s : top(p)) {
            if (left <= 0) break;
            if (match.test(s)) { int k = Math.min(left, s.getCount()); s.shrink(k); left -= k; }
        }
        for (IItemHandler h : packs(p)) for (int i = 0; i < h.getSlots() && left > 0; i++) {
            ItemStack s = h.getStackInSlot(i);
            if (s.isEmpty() || !match.test(s)) continue;
            ItemStack got = h.extractItem(i, Math.min(left, s.getCount()), false);
            left -= got.getCount();
        }
        return n - left;
    }
}
