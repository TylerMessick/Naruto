package com.tylermessick.shinobipath.gear;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A crafting table for ninja tools: it crafts everything a table does, plus the Ninja Workbench recipes. */
public class NinjaWorkbenchBlock extends CraftingTableBlock {
    public static final MapCodec<CraftingTableBlock> CODEC = simpleCodec(NinjaWorkbenchBlock::new);

    public NinjaWorkbenchBlock(Properties p) { super(p); }

    @Override
    public MapCodec<? extends CraftingTableBlock> codec() { return CODEC; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (!level.isClientSide) {
            p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new NinjaMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                    Component.translatable("container.shinobipath.ninja_workbench")));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
