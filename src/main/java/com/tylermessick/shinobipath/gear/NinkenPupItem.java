package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.village.NinkenEntity;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** A ninken from the Leaf kennels (GDD: Summoning, Ninken), carried home in a basket: use on the ground to let it out. */
public class NinkenPupItem extends Item {
    public NinkenPupItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p == null || !(c.getLevel() instanceof ServerLevel sl)) return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        NinkenEntity dog = VillageReg.NINKEN.get().create(sl);
        if (dog == null) return InteractionResult.FAIL;
        var at = c.getClickedPos().relative(c.getClickedFace());
        dog.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot() + 180, 0);
        dog.finalizeSpawn(sl, sl.getCurrentDifficultyAt(at), MobSpawnType.SPAWN_EGG, null);
        dog.tame(p);
        dog.setCustomName(c.getItemInHand().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)
                ? c.getItemInHand().getHoverName() : Component.translatable("entity.shinobipath.ninken"));
        sl.addFreshEntity(dog);
        sl.playSound(null, at, SoundEvents.WOLF_AMBIENT, SoundSource.NEUTRAL, 1f, 1.5f);
        c.getItemInHand().consume(1, p);
        return InteractionResult.CONSUME;
    }
}
