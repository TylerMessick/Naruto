package com.tylermessick.shinobipath.gear;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/**
 * The Ninja Workbench's 3x3 grid. It is a crafting table menu, but while it computes or hands out a result the Ninja
 * Workbench recipes are allowed to match (NinjaRecipe checks {@link #ACTIVE}), so those only craft here.
 */
public class NinjaMenu extends CraftingMenu {
    static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);
    private final ContainerLevelAccess where;

    public NinjaMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public NinjaMenu(int id, Inventory inv, ContainerLevelAccess where) {
        super(id, inv, where);
        this.where = where;
    }

    @Override
    public MenuType<?> getType() { return GearReg.NINJA_MENU.get(); }

    @Override
    public boolean stillValid(Player p) { return stillValid(where, p, GearReg.NINJA_WORKBENCH.get()); }

    private static <T> T active(java.util.function.Supplier<T> fn) {
        boolean was = ACTIVE.get();
        ACTIVE.set(true);
        try { return fn.get(); } finally { ACTIVE.set(was); }
    }

    @Override
    public void slotsChanged(Container c) { active(() -> { super.slotsChanged(c); return null; }); }

    @Override
    public void clicked(int slot, int button, ClickType type, Player p) { active(() -> { super.clicked(slot, button, type, p); return null; }); }

    @Override
    public ItemStack quickMoveStack(Player p, int slot) { return active(() -> super.quickMoveStack(p, slot)); }
}
