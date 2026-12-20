package com.tylermessick.shinobipath.village;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Read it for the way to the Hidden Leaf and to your current mission's destination. Sneak-use for a fresh compass home. */
public class LeafMapItem extends Item {
    public LeafMapItem(Properties p) { super(p); }

    static Component bearing(Player p, BlockPos to) {
        double dx = to.getX() + 0.5 - p.getX(), dz = to.getZ() + 0.5 - p.getZ();
        int dist = (int) Math.sqrt(dx * dx + dz * dz);
        String[] dirs = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};
        double ang = Math.toDegrees(Math.atan2(-dx, dz));
        int i = Math.floorMod((int) Math.round(ang / 45.0), 8);
        return Component.translatable("shinobipath.map.bearing", dist, Component.translatable("shinobipath.dir." + dirs[i]), to.getX(), to.getZ());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        if (p.isShiftKeyDown()) {
            ItemStack c = VillageEvents.homeCompass(sp);
            if (!p.getInventory().add(c)) p.drop(c, false);
            p.getCooldowns().addCooldown(this, 100);
            return InteractionResultHolder.success(stack);
        }
        LeafSite s = LeafSite.get(sp.server);
        if (s.placed()) p.displayClientMessage(Component.translatable("shinobipath.map.leaf").append(bearing(p, s.marker("square"))).withStyle(ChatFormatting.GREEN), false);
        CompoundTag m = Missions.active(p);
        if (m != null) {
            String kind = m.getString("kind");
            if (kind.equals("deliver") || kind.equals("waves")) {
                p.displayClientMessage(Component.translatable("shinobipath.map.mission").append(bearing(p, BlockPos.of(m.getLong("at")))).withStyle(ChatFormatting.AQUA), false);
            }
        }
        p.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(stack);
    }
}
