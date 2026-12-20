package com.tylermessick.shinobipath.gear;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** The Heaven and Earth scrolls of the Forest of Death. Opening one before the tower fails the exam. */
public class ExamScrollItem extends Item {
    /** Set by the exam: what happens when a player breaks the seal. */
    public static Consumer<Player> onOpen = p -> {};
    public final boolean heaven;

    public ExamScrollItem(boolean heaven, Properties p) {
        super(p);
        this.heaven = heaven;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (!level.isClientSide) onOpen.accept(p);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
    }
}
