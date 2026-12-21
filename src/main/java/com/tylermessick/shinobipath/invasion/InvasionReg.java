package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.Executors;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 0.3, Invasion of the Leaf and Sasuke Retrieval: summons, tailed beasts, the Sand and the new arc's content. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class InvasionReg {
    private InvasionReg() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ShinobiPath.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ShinobiPath.MOD_ID);
    static final List<Supplier<? extends ItemLike>> TAB = new ArrayList<>();

    static DeferredHolder<EntityType<?>, EntityType<Summon>> summon(String id, float w, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<Summon>of(Summon::new, MobCategory.CREATURE).sized(w, h).clientTrackingRange(12)
                .build(ShinobiPath.id(id).toString()));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> TOAD = summon("toad_summon", 1.0f, 1.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> GIANT_TOAD = summon("giant_toad", 5.0f, 5.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> SNAKE = summon("snake_summon", 0.9f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> GIANT_SNAKE = summon("giant_snake", 3.6f, 2.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> MONKEY = summon("monkey_summon", 0.7f, 1.3f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> MONKEY_KING = summon("monkey_king", 2.2f, 4.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> SALAMANDER = summon("salamander_summon", 1.0f, 0.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> GIANT_SALAMANDER = summon("giant_salamander", 4.5f, 2.4f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> CLAM = summon("clam_summon", 0.9f, 0.6f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> GIANT_CLAM = summon("giant_clam", 4.5f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> SLUG = summon("slug_summon", 0.6f, 0.5f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> GIANT_SLUG = summon("giant_slug", 3.0f, 3.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> HAWK = summon("hawk_summon", 0.7f, 0.7f);
    public static final DeferredHolder<EntityType<?>, EntityType<Summon>> GIANT_HAWK = summon("giant_hawk", 3.6f, 2.2f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> SHUKAKU = ENTITIES.register("shukaku",
            () -> EntityType.Builder.<Bijuu>of(Bijuu::new, MobCategory.MONSTER).sized(6.0f, 11.0f).clientTrackingRange(16).fireImmune()
                    .build(ShinobiPath.id("shukaku").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> GYUKI = ENTITIES.register("gyuki",
            () -> EntityType.Builder.<Bijuu>of(Bijuu::new, MobCategory.MONSTER).sized(7.0f, 12.0f).clientTrackingRange(16).fireImmune()
                    .build(ShinobiPath.id("gyuki").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> KURAMA = ENTITIES.register("kurama",
            () -> EntityType.Builder.<Bijuu>of(Bijuu::new, MobCategory.MONSTER).sized(7.0f, 13.0f).clientTrackingRange(16).fireImmune()
                    .build(ShinobiPath.id("kurama").toString()));

    static DeferredHolder<EntityType<?>, EntityType<Bijuu>> beast(String id, float w, float h) {
        return ENTITIES.register(id, () -> EntityType.Builder.<Bijuu>of(Bijuu::new, MobCategory.MONSTER).sized(w, h).clientTrackingRange(16).fireImmune()
                .build(ShinobiPath.id(id).toString()));
    }
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> MATATABI = beast("matatabi", 5.5f, 10.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> ISOBU = beast("isobu", 8.0f, 8.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> SON_GOKU = beast("son_goku", 6.5f, 13.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> KOKUO = beast("kokuo", 5.5f, 12.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> SAIKEN = beast("saiken", 6.5f, 7.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> CHOMEI = beast("chomei", 7.0f, 7.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> TEN_TAILS = beast("ten_tails", 12.0f, 20.0f);

    public static final DeferredHolder<EntityType<?>, EntityType<Puppet>> PUPPET = ENTITIES.register("battle_puppet",
            () -> EntityType.Builder.<Puppet>of(Puppet::new, MobCategory.MONSTER).sized(0.7f, 1.9f).clientTrackingRange(10)
                    .build(ShinobiPath.id("battle_puppet").toString()));

    static <T extends Item> DeferredItem<T> item(String id, Supplier<T> s) {
        DeferredItem<T> d = ITEMS.register(id, s);
        TAB.add(d);
        return d;
    }

    public static final DeferredItem<ContractScrollItem> TOAD_CONTRACT = item("toad_contract", () -> new ContractScrollItem("toad", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> SNAKE_CONTRACT = item("snake_contract", () -> new ContractScrollItem("snake", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> MONKEY_CONTRACT = item("monkey_contract", () -> new ContractScrollItem("monkey", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> SALAMANDER_CONTRACT = item("salamander_contract", () -> new ContractScrollItem("salamander", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> CLAM_CONTRACT = item("clam_contract", () -> new ContractScrollItem("clam", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> SLUG_CONTRACT = item("slug_contract", () -> new ContractScrollItem("slug", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> HAWK_CONTRACT = item("hawk_contract", () -> new ContractScrollItem("hawk", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** Puppet Master path: the sealed puppet your puppet jutsu raise (keep it in your pack). */
    public static final DeferredItem<Item> BATTLE_PUPPET_SCROLL = item("battle_puppet_scroll", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack s, TooltipContext c, java.util.List<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag f) {
            out.add(net.minecraft.network.chat.Component.translatable("item.shinobipath.battle_puppet_scroll.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });
    public static final DeferredItem<ContractScrollItem> NINKEN_CONTRACT = item("ninken_contract", () -> new ContractScrollItem("ninken", new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<CleaverItem> KUBIKIRIBOCHO = item("kubikiribocho", () -> new CleaverItem(new Item.Properties().rarity(Rarity.EPIC)
            .attributes(net.minecraft.world.item.SwordItem.createAttributes(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL, 8, -3.0f))));
    public static final DeferredItem<GiantFanItem> GIANT_FAN = item("giant_fan", () -> new GiantFanItem(new Item.Properties().durability(500).rarity(Rarity.RARE)));
    public static final DeferredItem<FactionArmorItem> ANBU_MASK = item("anbu_mask", () -> new FactionArmorItem(com.tylermessick.shinobipath.gear.GearReg.ANBU, Factions.ANBU,
            new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(25)).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<FactionArmorItem> SLASHED_HEADBAND = item("slashed_headband", () -> new FactionArmorItem(com.tylermessick.shinobipath.gear.GearReg.ROGUE, Factions.ROGUE,
            new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(20))));

    public static final DeferredItem<KusanagiItem> KUSANAGI = item("kusanagi", () -> new KusanagiItem(new Item.Properties().rarity(Rarity.EPIC)
            .attributes(net.minecraft.world.item.SwordItem.createAttributes(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL, 5, -1.8f))));

    public static final DeferredItem<MangekyoItem> MANGEKYO_FEATHER = item("mangekyo_feather", () -> new MangekyoItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<Rings.RingItem> AKATSUKI_RING = item("akatsuki_ring", () -> new Rings.RingItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<FactionArmorItem> AKATSUKI_CLOAK = item("akatsuki_cloak", () -> new FactionArmorItem(com.tylermessick.shinobipath.gear.GearReg.AKATSUKI,
            net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, Factions.AKATSUKI, new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(30)).rarity(Rarity.RARE)));
    public static final DeferredItem<AkatsukiGear.ClayPouch> CLAY_POUCH = item("clay_pouch", () -> new AkatsukiGear.ClayPouch(new Item.Properties().durability(64).rarity(Rarity.RARE)));
    public static final DeferredItem<AkatsukiGear.Scythe> ZEALOT_SCYTHE = item("zealot_scythe", () -> new AkatsukiGear.Scythe(new Item.Properties().rarity(Rarity.EPIC)
            .attributes(net.minecraft.world.item.SwordItem.createAttributes(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL, 7, -2.8f))));
    public static final DeferredItem<AkatsukiGear.Samehada> SAMEHADA = item("samehada", () -> new AkatsukiGear.Samehada(new Item.Properties().rarity(Rarity.EPIC)
            .attributes(net.minecraft.world.item.SwordItem.createAttributes(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL, 9, -3.1f))));

    static net.minecraft.world.item.Item.Properties sword(int dmg, float spd) {
        return new Item.Properties().rarity(Rarity.EPIC).attributes(net.minecraft.world.item.SwordItem.createAttributes(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL, dmg, spd));
    }
    public static final DeferredItem<MistSwords.Hiramekarei> HIRAMEKAREI = item("hiramekarei", () -> new MistSwords.Hiramekarei(sword(7, -2.6f)));
    public static final DeferredItem<MistSwords.Kiba> KIBA = item("kiba", () -> new MistSwords.Kiba(sword(5, -2.0f)));
    public static final DeferredItem<MistSwords.Shibuki> SHIBUKI = item("shibuki", () -> new MistSwords.Shibuki(sword(8, -3.0f)));
    public static final DeferredItem<MistSwords.Nuibari> NUIBARI = item("nuibari", () -> new MistSwords.Nuibari(sword(5, -2.2f)));
    public static final DeferredItem<MistSwords.Kabutowari> KABUTOWARI = item("kabutowari", () -> new MistSwords.Kabutowari(sword(8, -3.1f)));
    public static final DeferredItem<com.tylermessick.shinobipath.village.RainVillage.Fragment> RINNEGAN_FRAGMENT = item("rinnegan_fragment", () -> new com.tylermessick.shinobipath.village.RainVillage.Fragment(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<com.tylermessick.shinobipath.village.KageSeats.RobeItem> KAGE_ROBE = item("kage_robe", () -> new com.tylermessick.shinobipath.village.KageSeats.RobeItem(
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<FactionArmorItem> ANBU_VEST = item("anbu_vest", () -> new FactionArmorItem(com.tylermessick.shinobipath.gear.GearReg.ANBU, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, Factions.ANBU,
            new Item.Properties().stacksTo(1).durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(30))));
    public static final DeferredItem<com.tylermessick.shinobipath.village.KageSeats.HatItem> KAGE_HAT = item("kage_hat", () -> new com.tylermessick.shinobipath.village.KageSeats.HatItem(
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<WarItems.EyesItem> MANGEKYO_EYES = item("mangekyo_eyes", () -> new WarItems.EyesItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<WarItems.KamuiScroll> KAMUI_SCROLL = item("kamui_scroll", () -> new WarItems.KamuiScroll(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<WarItems.Gunbai> GUNBAI = item("gunbai", () -> new WarItems.Gunbai(sword(7, -2.6f)));
    public static final DeferredItem<WarItems.Coffin> SOUL_COFFIN = item("soul_coffin", () -> new WarItems.Coffin(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<War08.GodTreeSeed> GOD_TREE_SEED = item("god_tree_seed", () -> new War08.GodTreeSeed(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<War08.ChakraReceiver> CHAKRA_RECEIVER = item("chakra_receiver", () -> new War08.ChakraReceiver(new Item.Properties().durability(48).rarity(Rarity.RARE)));
    public static final DeferredItem<War08.SealingTag> SEALING_TAG = item("sealing_tag", () -> new War08.SealingTag(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<War08.AncientFan> ANCIENT_FAN = item("ancient_fan", () -> new War08.AncientFan(sword(9, -2.6f)));
    public static final DeferredItem<com.tylermessick.shinobipath.item.SandGourdItem> SAND_GOURD = item("sand_gourd", () -> new com.tylermessick.shinobipath.item.SandGourdItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<net.minecraft.world.item.SwordItem> BONE_BLADE = item("bone_blade", () -> new net.minecraft.world.item.SwordItem(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL,
            new Item.Properties().rarity(Rarity.RARE).attributes(net.minecraft.world.item.SwordItem.createAttributes(com.tylermessick.shinobipath.gear.GearReg.CHAKRA_METAL, 4, -2.0f))));
    public static final DeferredItem<Item> CHAKRA_WOOD = item("chakra_wood", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BLOOD_TAG = item("blood_tag", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> BIJUU_FRAGMENT = item("bijuu_fragment", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> MESSENGER_HAWK = item("messenger_hawk", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<com.tylermessick.shinobipath.item.BingoBookItem> BINGO_BOOK = item("bingo_book", () -> new com.tylermessick.shinobipath.item.BingoBookItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<War08.AlliedHeadband> ALLIED_HEADBAND = item("allied_headband", () -> new War08.AlliedHeadband(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Ruins09.Tablet> OTSUTSUKI_TABLET = item("otsutsuki_tablet", () -> new Ruins09.Tablet(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<net.minecraft.world.item.ArmorItem> HORN_CREST = item("horn_crest", () -> new net.minecraft.world.item.ArmorItem(com.tylermessick.shinobipath.gear.GearReg.CREST,
            net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(60))));

    public static final DeferredItem<Wanderers11.Gauntlet> CHAKRA_GAUNTLET = item("chakra_gauntlet", () -> new Wanderers11.Gauntlet(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CHAKRA_CARTRIDGE = item("chakra_cartridge", () -> new Item(new Item.Properties().stacksTo(32)));

    public static final DeferredItem<Item> WAR_SCROLL = ITEMS.register("war_scroll", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static List<Supplier<? extends ItemLike>> tabOrder() { return TAB; }

    public static void init(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
    }

    @SubscribeEvent
    static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(TOAD.get(), Summon.attributes(Summon.Kind.TOAD).build());
        e.put(GIANT_TOAD.get(), Summon.attributes(Summon.Kind.GIANT_TOAD).build());
        e.put(SNAKE.get(), Summon.attributes(Summon.Kind.SNAKE).build());
        e.put(GIANT_SNAKE.get(), Summon.attributes(Summon.Kind.GIANT_SNAKE).build());
        e.put(MONKEY.get(), Summon.attributes(Summon.Kind.MONKEY).build());
        e.put(MONKEY_KING.get(), Summon.attributes(Summon.Kind.MONKEY_KING).build());
        e.put(SALAMANDER.get(), Summon.attributes(Summon.Kind.SALAMANDER).build());
        e.put(GIANT_SALAMANDER.get(), Summon.attributes(Summon.Kind.GIANT_SALAMANDER).build());
        e.put(CLAM.get(), Summon.attributes(Summon.Kind.CLAM).build());
        e.put(GIANT_CLAM.get(), Summon.attributes(Summon.Kind.GIANT_CLAM).build());
        e.put(SLUG.get(), Summon.attributes(Summon.Kind.SLUG).build());
        e.put(GIANT_SLUG.get(), Summon.attributes(Summon.Kind.GIANT_SLUG).build());
        e.put(HAWK.get(), Summon.attributes(Summon.Kind.HAWK).build());
        e.put(GIANT_HAWK.get(), Summon.attributes(Summon.Kind.GIANT_HAWK).build());
        e.put(SHUKAKU.get(), Bijuu.attributes().build());
        e.put(GYUKI.get(), Bijuu.attributes().build());
        e.put(KURAMA.get(), Bijuu.attributes().build());
        for (var h : java.util.List.of(MATATABI, ISOBU, SON_GOKU, KOKUO, SAIKEN, CHOMEI, TEN_TAILS)) e.put(h.get(), Bijuu.attributes().build());
        e.put(PUPPET.get(), Puppet.attributes().build());
    }

    @SubscribeEvent
    static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            Executors.register("summon", SummonExec::new);
            Executors.register("puppet_summon", () -> new PuppetExec(PuppetExec.Mode.SUMMON));
            Executors.register("puppet_army", () -> new PuppetExec(PuppetExec.Mode.ARMY));
            Executors.register("chakra_threads", () -> new PuppetExec(PuppetExec.Mode.THREADS));
            Executors.register("puppet_poison", () -> new PuppetExec(PuppetExec.Mode.POISON));
            Executors.register("puppet_maiden", () -> new PuppetExec(PuppetExec.Mode.MAIDEN));
            com.tylermessick.shinobipath.move.shippuden.ShippudenExecs.register();
            BeastJutsu.register();
            BeastJutsu06.register();
            com.tylermessick.shinobipath.move.kage.KageExecs.register();
            com.tylermessick.shinobipath.move.war.WarExecs.register();
            com.tylermessick.shinobipath.move.war.WarExecs08.register();
            com.tylermessick.shinobipath.move.war.WarExecs09.register();
            com.tylermessick.shinobipath.move.war.WarExecs10.register();
            com.tylermessick.shinobipath.move.war.WarExecs11.register();
            com.tylermessick.shinobipath.move.war.WarExecs12.register();
            com.tylermessick.shinobipath.move.akatsuki.MangekyoExecs.register();
            com.tylermessick.shinobipath.move.akatsuki.SageExecs.register();
            com.tylermessick.shinobipath.move.akatsuki.ScorchExecs.register();
            Executors.register("sand_coffin", BijuuJutsu.Coffin::new);
            Executors.register("sand_burial", BijuuJutsu.Burial::new);
            Executors.register("sand_shield", BijuuJutsu.Shield::new);
            Executors.register("bijuu_cloak", BijuuJutsu.Cloak::new);
            Executors.register("tailed_beast", BijuuJutsu.Transform::new);
            Executors.register("meditate", BijuuJutsu.Meditate::new);
            Executors.register("c3", RareExecs.C3::new);
            Executors.register("iron_spikes", RareExecs.Spikes::new);
            Executors.register("world_order", RareExecs.WorldOrder::new);
            Executors.register("larch_dance", RareExecs.Larch::new);
            Executors.register("bracken_dance", RareExecs.Bracken::new);
            Executors.register("curse_mark", RareExecs.Curse::new);
        });
    }
}
