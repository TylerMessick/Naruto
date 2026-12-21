package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A summoning contract (GDD: Summoning): use it to sign in blood (two hearts) and bind yourself to its animals. One
 * contract at a time; signing a new one replaces the old. Summoning Jutsu then calls that contract's animals.
 */
public class ContractScrollItem extends Item {
    public final String animal;

    public ContractScrollItem(String animal, Properties p) {
        super(p);
        this.animal = animal;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(s);
        ShinobiData d = sp.getData(ModAttachments.SHINOBI);
        if (animal.equals(d.contract)) {
            sp.displayClientMessage(Component.translatable("item.shinobipath.contract.already"), true);
            return InteractionResultHolder.fail(s);
        }
        d.contract = animal;
        sp.hurt(sp.damageSources().generic(), 4f);
        sp.displayClientMessage(Component.translatable("item.shinobipath.contract.signed", Component.translatable("contract.shinobipath." + animal))
                .withStyle(ChatFormatting.GOLD), false);
        level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.6f);
        com.tylermessick.shinobipath.guide.Guide.hint(sp, "summon");
        level.playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 0.8f);
        Chakra.sync(sp, true);
        if (!sp.getAbilities().instabuild) s.shrink(1);
        return InteractionResultHolder.consume(s);
    }
}
