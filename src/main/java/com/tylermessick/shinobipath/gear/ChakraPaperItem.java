package com.tylermessick.shinobipath.gear;

import com.tylermessick.shinobipath.core.Actions;
import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Chakra paper: channel chakra into it and it reacts to your nature, burning, splitting, crumpling, soaking or turning to
 * dust. Every shinobi has a fixed order of natures; the test reveals the next one and, if your rank has a free element
 * slot, makes it yours (GDD: Chakra natures).
 */
public class ChakraPaperItem extends Item {
    public ChakraPaperItem(Properties p) { super(p); }

    /** This player's natures, strongest first. Fixed per player so the test cannot be rerolled. */
    public static List<Element> order(Player p) {
        RandomSource r = RandomSource.create(p.getUUID().getMostSignificantBits() ^ 0x5EA1C0DEL);
        List<Element> l = new ArrayList<>(List.of(Element.BASE));
        for (int i = l.size() - 1; i > 0; i--) java.util.Collections.swap(l, i, r.nextInt(i + 1));
        return l;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        ShinobiData d = sp.getData(ModAttachments.SHINOBI);
        Element next = null;
        for (Element e : order(p)) if (!d.elements.contains(e)) { next = e; break; }
        if (next == null) {
            p.displayClientMessage(Component.translatable("shinobipath.paper.all").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        react((ServerLevel) level, sp, next);
        if (d.elements.size() < d.elementSlots()) {
            Actions.chooseElement(sp, d, next);
        } else {
            p.displayClientMessage(Component.translatable(d.elementSlots() == 0 ? "shinobipath.paper.hint_academy" : "shinobipath.paper.hint",
                    Component.translatable(next.langKey())), false);
        }
        p.getCooldowns().addCooldown(this, 40);
        stack.consume(1, p);
        return InteractionResultHolder.consume(stack);
    }

    static void react(ServerLevel sl, ServerPlayer p, Element e) {
        Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.35, 0);
        String kind = switch (e) {
            case FIRE -> "ember_burst";
            case WIND -> "air_cut";
            case LIGHTNING -> "bolt_burst";
            case WATER -> "water_burst";
            default -> "mud_burst";
        };
        SpellFx fx = SpellFx.create(sl, kind, "chakra_paper", hand);
        fx.setSize(0.45f).setLife(16).setDir(p.getLookAngle());
        sl.addFreshEntity(fx);
        var snd = switch (e) {
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case WIND -> SoundEvents.SHEEP_SHEAR;
            case LIGHTNING -> SoundEvents.FIREWORK_ROCKET_TWINKLE;
            case WATER -> SoundEvents.BUCKET_EMPTY;
            default -> SoundEvents.GRAVEL_BREAK;
        };
        sl.playSound(null, hand.x, hand.y, hand.z, snd, SoundSource.PLAYERS, 0.8f, 1.3f);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.shinobipath.chakra_paper.desc").withStyle(ChatFormatting.GRAY));
    }
}
