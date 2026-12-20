package com.tylermessick.shinobipath.compat;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Curios API, soft. With Curios loaded, headbands and the ANBU mask can be worn in the head slot and the Akatsuki ring in a
 * ring slot (data/curios/tags/item, data/shinobipath/curios/entities); every check that asks "is this worn" looks in the
 * Curios slots too. Without Curios every call falls back to the vanilla armor slot. Reflection only, so no hard dependency.
 */
public final class CuriosCompat {
    private CuriosCompat() {}

    private static Boolean loaded;
    private static Method getInv, getCurios, getStacks;

    public static boolean loaded() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded("curios");
        return loaded;
    }

    /** Every stack worn in a Curios slot (empty without Curios). */
    public static List<ItemStack> worn(LivingEntity e) {
        List<ItemStack> out = new ArrayList<>();
        if (!loaded()) return out;
        try {
            if (getInv == null) {
                Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                getInv = api.getMethod("getCuriosInventory", LivingEntity.class);
            }
            Optional<?> inv = (Optional<?>) getInv.invoke(null, e);
            if (inv.isEmpty()) return out;
            Object h = inv.get();
            if (getCurios == null) {
                getCurios = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler").getMethod("getCurios");
                getStacks = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler").getMethod("getStacks");
            }
            java.util.Map<?, ?> curios = (java.util.Map<?, ?>) getCurios.invoke(h);
            for (Object handler : curios.values()) {
                if (!(getStacks.invoke(handler) instanceof net.neoforged.neoforge.items.IItemHandler stacks)) continue;
                for (int i = 0; i < stacks.getSlots(); i++) {
                    ItemStack s = stacks.getStackInSlot(i);
                    if (!s.isEmpty()) out.add(s);
                }
            }
        } catch (Throwable t) {
            // Curios changed shape: fall back to vanilla slots rather than break the check
            getInv = null;
            loaded = false;
            com.mojang.logging.LogUtils.getLogger().warn("Shinobi Path: Curios lookup failed, using armor slots only: {}", t.toString());
        }
        return out;
    }

    /** The head-slot stack if it matches, else the first matching Curios stack, else empty. */
    public static ItemStack wornOnHead(LivingEntity e, Predicate<ItemStack> match) {
        ItemStack head = e.getItemBySlot(EquipmentSlot.HEAD);
        if (!head.isEmpty() && match.test(head)) return head;
        for (ItemStack s : worn(e)) if (match.test(s)) return s;
        return ItemStack.EMPTY;
    }

    public static boolean wearing(LivingEntity e, Predicate<ItemStack> match) { return !wornOnHead(e, match).isEmpty(); }
}
