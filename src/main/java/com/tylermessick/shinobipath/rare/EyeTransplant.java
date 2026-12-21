package com.tylermessick.shinobipath.rare;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Chakra;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.data.RareDef;
import com.tylermessick.shinobipath.data.SpRegistries;
import com.tylermessick.shinobipath.gear.GearReg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Eye harvesting and transplants. Killing a dojutsu holder (a player whose rare is an eye, a player carrying transplanted
 * eyes, or a shinobi foe who fights with eye jutsu) can leave a Preserved Eye. Holding use on a Preserved Eye for two
 * seconds transplants it: its jutsu go on your Rare bar beside your own rare, unlocking stage by stage with your rank.
 * At most two transplanted eyes; a third replaces the oldest, which comes back out as an item. Transplanted eyes cost far
 * more chakra (activation x2, upkeep x2.5) unless they match your own clan eye; test mode makes them free like
 * everything else. A Mythic eye (Rinnegan, Tenseigan) can't be transplanted while another shinobi holds it. A Mangekyo
 * eye needs a Sharingan first: it awakens the victim's Mangekyo, or turns your own Mangekyo Eternal.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID)
public final class EyeTransplant {
    private EyeTransplant() {}

    public static final List<String> DOJUTSU = List.of("sharingan", "byakugan", "rinnegan", "tenseigan", "jogan");
    public static final int MAX = 2;
    public static final float COST_MULT = 2.0f, DRAIN_MULT = 2.5f, KIN_MULT = 1.25f;

    public static final DeferredItem<EyeItem> SHARINGAN = eye("sharingan", Rarity.RARE);
    public static final DeferredItem<EyeItem> MANGEKYO = eye("mangekyo", Rarity.EPIC);
    public static final DeferredItem<EyeItem> BYAKUGAN = eye("byakugan", Rarity.RARE);
    public static final DeferredItem<EyeItem> RINNEGAN = eye("rinnegan", Rarity.EPIC);
    public static final DeferredItem<EyeItem> TENSEIGAN = eye("tenseigan", Rarity.EPIC);
    public static final DeferredItem<EyeItem> JOGAN = eye("jogan", Rarity.RARE);

    private static DeferredItem<EyeItem> eye(String id, Rarity r) {
        return GearReg.ITEMS.register("preserved_" + id, () -> new EyeItem(id, new Item.Properties().stacksTo(1).rarity(r)));
    }

    public static List<DeferredItem<EyeItem>> all() { return List.of(SHARINGAN, MANGEKYO, BYAKUGAN, RINNEGAN, TENSEIGAN, JOGAN); }

    public static void init() {}

    static ItemStack stack(String id) {
        for (DeferredItem<EyeItem> e : all()) if (e.get().eye.equals(id)) return new ItemStack(e.get());
        return ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------ jutsu from transplanted eyes

    /** Highest stage index a transplanted rare has reached: every stage whose rank you have. */
    static int stage(ShinobiData d, RareDef r) {
        int s = 0;
        for (int i = 0; i < r.stages().size(); i++)
            if (d.level >= rankOf(r.stages().get(i).rank())) s = i;
        return s;
    }

    static int rankOf(String name) {
        try { return com.tylermessick.shinobipath.core.Rank.valueOf(name.toUpperCase(java.util.Locale.ROOT)).unlockLevel(); }
        catch (IllegalArgumentException e) { return 0; }
    }

    /** Jutsu unlocked by transplanted eyes, eye by eye, stage by stage. */
    public static List<String> jutsu(RegistryAccess access, ShinobiData d) {
        List<String> out = new ArrayList<>();
        for (String id : d.implants) {
            Optional<RareDef> r = SpRegistries.rare(access, ShinobiPath.id(id));
            if (r.isEmpty()) continue;
            int st = stage(d, r.get());
            for (int i = 0; i <= st && i < r.get().stages().size(); i++) for (String j : r.get().stages().get(i).jutsu()) if (!out.contains(j)) out.add(j);
        }
        return out;
    }

    /** True when this rare jutsu comes from a transplanted eye that has reached its stage. */
    public static boolean grants(RegistryAccess access, ShinobiData d, JutsuDef j) {
        if (!j.isRare() || j.requires().rare().isEmpty() || !d.implants.contains(j.requires().rare().get())) return false;
        Optional<RareDef> r = SpRegistries.rare(access, ShinobiPath.id(j.requires().rare().get()));
        return r.isPresent() && stage(d, r.get()) + 1 >= j.requires().rareStage();
    }

    /** Chakra multiplier for casting this jutsu: transplanted eyes cost more, less so when they match your own clan eye. */
    public static float costMult(ShinobiData d, JutsuDef j, boolean upkeep) {
        if (d.testMode) return 1f;
        String eye = j.requires().rare().orElse(null);
        boolean mangekyo = j.tags().stream().anyMatch(t -> t.startsWith("mangekyo_")) && d.implants.contains("mangekyo");
        if (eye == null && !mangekyo) return 1f;
        boolean natural = eye != null && d.rare != null && d.rare.getPath().equals(eye);
        if (natural && !mangekyo) return 1f;
        if (!mangekyo && (eye == null || !d.implants.contains(eye))) return 1f;
        boolean kin = d.rare != null && d.rare.getPath().equals("sharingan") && (mangekyo || "sharingan".equals(eye));
        return kin ? KIN_MULT : upkeep ? DRAIN_MULT : COST_MULT;
    }

    // ------------------------------------------------------------------ transplanting

    /** Transplants {@code id} into {@code p}. Returns the lang key of why not, or null when done. */
    static String implant(ServerPlayer p, String id, ItemStack from) {
        ShinobiData d = p.getData(ModAttachments.SHINOBI);
        if (id.equals("mangekyo")) {
            boolean sharingan = (d.rare != null && d.rare.getPath().equals("sharingan")) || d.implants.contains("sharingan");
            if (!sharingan) return "need_sharingan";
            if (d.eternal()) return "already";
            String powers = powers(from);
            if (d.mangekyo.isEmpty()) {
                d.mangekyo = powers.isEmpty() ? "amaterasu,tsukuyomi" : powers;
                d.implants.add("mangekyo"); // borrowed eyes: costs more unless you're an Uchiha
            } else d.mangekyo = d.mangekyo + ",eternal";
            d.eyesight = 100;
            return null;
        }
        if (d.rare != null && d.rare.getPath().equals(id)) return "own";
        if (d.implants.contains(id)) return "already";
        Optional<RareDef> r = SpRegistries.rare(p.registryAccess(), ShinobiPath.id(id));
        if (r.isEmpty()) return "unknown";
        if (!d.testMode && "mythic".equals(r.get().tier()) && Unique.held(p.server, id, p.getUUID())) return "mythic";
        if (d.implants.size() >= MAX) {
            String out = d.implants.remove(0);
            if ("mythic".equals(tier(p, out))) Unique.release(p.server, out, p.getUUID());
            ItemStack back = stack(out);
            if (!back.isEmpty() && !p.getInventory().add(back)) p.drop(back, false);
            p.displayClientMessage(Component.translatable("eye.shinobipath.replaced", Component.translatable("item.shinobipath.preserved_" + out)).withStyle(ChatFormatting.GRAY), false);
        }
        d.implants.add(id);
        if ("mythic".equals(r.get().tier())) Unique.claimPublic(p.server, id, p.getUUID());
        return null;
    }

    static String powers(ItemStack s) {
        CustomData c = s.get(DataComponents.CUSTOM_DATA);
        return c == null ? "" : c.copyTag().getString("powers");
    }

    public static class EyeItem extends Item {
        public final String eye;

        public EyeItem(String eye, Properties p) {
            super(p);
            this.eye = eye;
        }

        @Override
        public int getUseDuration(ItemStack s, LivingEntity e) { return 40; }

        @Override
        public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BOW; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
            pl.startUsingItem(hand);
            return InteractionResultHolder.consume(pl.getItemInHand(hand));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
            if (!(e instanceof ServerPlayer p)) return s;
            String why = implant(p, eye, s);
            if (why != null) {
                p.displayClientMessage(Component.translatable("eye.shinobipath.fail." + why).withStyle(ChatFormatting.GRAY), true);
                return s;
            }
            p.displayClientMessage(Component.translatable("eye.shinobipath.implanted", Component.translatable("item.shinobipath.preserved_" + eye))
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            if (!p.getData(ModAttachments.SHINOBI).testMode) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 20, 0));
            level.playSound(null, p.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 0.5f, 1.4f);
            Chakra.sync(p, true);
            if (!p.getAbilities().instabuild) s.shrink(1);
            return s;
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
            out.add(Component.translatable("item.shinobipath.preserved_eye.desc").withStyle(ChatFormatting.GRAY));
            String pw = powers(s);
            if (!pw.isEmpty()) for (String k : pw.split(",")) if (!k.equals("eternal")) out.add(Component.translatable("jutsu.shinobipath." + k).withStyle(ChatFormatting.DARK_RED));
        }

        @Override
        public boolean isFoil(ItemStack s) { return eye.equals("mangekyo") || eye.equals("rinnegan") || eye.equals("tenseigan"); }
    }

    // ------------------------------------------------------------------ harvesting

    @SubscribeEvent
    static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer killer) || killer == e.getEntity()) return;
        List<ItemStack> drops = new ArrayList<>();
        if (e.getEntity() instanceof ServerPlayer victim) {
            if (!com.tylermessick.shinobipath.config.ShinobiConfig.eyeDrops()) return;
            ShinobiData d = victim.getData(ModAttachments.SHINOBI);
            long now = victim.level().getGameTime();
            var pd = victim.getPersistentData();
            // your own clan eye can be taken once per 20 minutes (you keep it: the clan blood regrows it)
            if (d.rare != null && DOJUTSU.contains(d.rare.getPath()) && !"mythic".equals(tier(victim, d.rare.getPath()))
                    && now - pd.getLong("sp_eye_taken") > 20 * 60 * 20) {
                drops.add(stack(d.rare.getPath()));
                pd.putLong("sp_eye_taken", now);
            }
            // transplanted eyes are taken from the body
            for (String id : List.copyOf(d.implants)) {
                if (id.equals("mangekyo")) continue;
                drops.add(stack(id));
                d.implants.remove(id);
                if ("mythic".equals(tier(victim, id))) Unique.release(victim.server, id, victim.getUUID());
            }
            if (!d.mangekyo.isEmpty() && (d.implants.contains("mangekyo") || now - pd.getLong("sp_mangekyo_taken") > 20 * 60 * 20)) {
                if (!d.implants.contains("mangekyo")) pd.putLong("sp_mangekyo_taken", now);
                ItemStack m = stack("mangekyo");
                CompoundTag t = new CompoundTag();
                t.putString("powers", d.mangekyo.replace(",eternal", ""));
                m.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                drops.add(m);
                if (d.implants.remove("mangekyo")) d.mangekyo = "";
            }
            Chakra.sync(victim, true);
        } else if (e.getEntity() instanceof com.tylermessick.shinobipath.village.NinjaFoe f && !f.waterClone && f.allyOf == null) {
            String id = foeEye(f);
            boolean boss = f.role().boss();
            if (id != null && killer.getRandom().nextFloat() < (boss ? 0.35f : 0.15f)) drops.add(stack(id));
        }
        for (ItemStack s : drops) if (!s.isEmpty()) e.getEntity().spawnAtLocation(s);
        if (!drops.isEmpty()) com.tylermessick.shinobipath.guide.Guide.hint(killer, "eyes");
        if (!drops.isEmpty()) killer.displayClientMessage(Component.translatable("eye.shinobipath.harvested").withStyle(ChatFormatting.DARK_RED), true);
    }

    static String tier(ServerPlayer p, String id) {
        return SpRegistries.rare(p.registryAccess(), ShinobiPath.id(id)).map(RareDef::tier).orElse("");
    }

    /** The eye a shinobi foe fights with, read from its jutsu. */
    static String foeEye(com.tylermessick.shinobipath.village.NinjaFoe f) {
        for (String j : f.jutsuIds()) {
            if (j.contains("amaterasu") || j.contains("tsukuyomi") || j.contains("kamui") || j.contains("susanoo")) return "mangekyo";
            if (j.contains("sharingan") || j.contains("tomoe")) return "sharingan";
            if (j.contains("byakugan") || j.contains("gentle") || j.contains("rotation") || j.contains("palms")) return "byakugan";
            if (j.contains("rinnegan") || j.contains("push") || j.contains("chibaku") || j.contains("_path")) return "rinnegan";
            if (j.contains("tenseigan")) return "tenseigan";
            if (j.contains("jogan")) return "jogan";
        }
        return null;
    }
}
