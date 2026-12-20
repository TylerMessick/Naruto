package com.tylermessick.shinobipath.gear;

import com.mojang.serialization.Codec;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.core.Rank;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/** Ninja tools, armor, consumables, chakra metal and the Ninja Workbench (GDD: Weapons, tools, gear and crafting). */
public final class GearReg {
    private GearReg() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ShinobiPath.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ShinobiPath.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ShinobiPath.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ShinobiPath.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ShinobiPath.MOD_ID);
    public static final DeferredRegister<ArmorMaterial> ARMOR = DeferredRegister.create(Registries.ARMOR_MATERIAL, ShinobiPath.MOD_ID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(ShinobiPath.MOD_ID);

    /** The jutsu a Jutsu Scroll teaches. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SCROLL_JUTSU = COMPONENTS.registerComponentType("scroll_jutsu",
            b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final TagKey<net.minecraft.world.level.block.Block> INCORRECT_FOR_CHAKRA_METAL = BlockTags.INCORRECT_FOR_IRON_TOOL;

    // ------------------------------------------------------------- materials

    public static final DeferredItem<Item> CHAKRA_METAL_INGOT = ITEMS.registerSimpleItem("chakra_metal_ingot");
    public static final DeferredItem<Item> RAW_CHAKRA_METAL = ITEMS.registerSimpleItem("raw_chakra_metal");
    public static final DeferredItem<Item> CHAKRA_METAL_NUGGET = ITEMS.registerSimpleItem("chakra_metal_nugget");
    public static final DeferredItem<Item> NINJA_INK = ITEMS.registerSimpleItem("ninja_ink");

    public static final Tier CHAKRA_METAL = new Tier() {
        @Override public int getUses() { return 900; }
        @Override public float getSpeed() { return 7f; }
        @Override public float getAttackDamageBonus() { return 2.5f; }
        @Override public TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() { return INCORRECT_FOR_CHAKRA_METAL; }
        @Override public int getEnchantmentValue() { return 14; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(CHAKRA_METAL_INGOT.get()); }
    };

    static DeferredHolder<ArmorMaterial, ArmorMaterial> armor(String name, int head, int chest, int legs, int feet, float tough) {
        return ARMOR.register(name, () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
            m.put(ArmorItem.Type.HELMET, head);
            m.put(ArmorItem.Type.CHESTPLATE, chest);
            m.put(ArmorItem.Type.LEGGINGS, legs);
            m.put(ArmorItem.Type.BOOTS, feet);
            m.put(ArmorItem.Type.BODY, chest);
        }), 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(CHAKRA_METAL_INGOT.get()),
                List.of(new ArmorMaterial.Layer(ShinobiPath.id("shinobi"))), tough, 0f));
    }

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SHINOBI = armor("shinobi", 2, 5, 4, 2, 0.5f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> JONIN = armor("jonin", 2, 7, 5, 2, 1.5f);
    /** 0.3 faction headgear, each with its own armor texture. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ANBU = armorTex("anbu", 3, 1f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ROGUE = armorTex("rogue", 2, 0.5f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> KAGE = armorTex("kage", 4, 2f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ALLIED = armorTex("allied", 3, 1f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CREST = armorTex("crest", 4, 3f);
    /** Village headbands for the other four villages, each with its own cloth color and mark. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SAND_BAND = armorTex("sand_band", 2, 0.5f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MIST_BAND = armorTex("mist_band", 2, 0.5f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CLOUD_BAND = armorTex("cloud_band", 2, 0.5f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> STONE_BAND = armorTex("stone_band", 2, 0.5f);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> AKATSUKI = ARMOR.register("akatsuki", () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
        m.put(ArmorItem.Type.HELMET, 2); m.put(ArmorItem.Type.CHESTPLATE, 7); m.put(ArmorItem.Type.LEGGINGS, 5);
        m.put(ArmorItem.Type.BOOTS, 2); m.put(ArmorItem.Type.BODY, 7);
    }), 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(CHAKRA_METAL_INGOT.get()), List.of(new ArmorMaterial.Layer(ShinobiPath.id("akatsuki"))), 2f, 0f));

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> armorTex(String name, int head, float tough) {
        return ARMOR.register(name, () -> new ArmorMaterial(Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
            m.put(ArmorItem.Type.HELMET, head); m.put(ArmorItem.Type.CHESTPLATE, 1); m.put(ArmorItem.Type.LEGGINGS, 1);
            m.put(ArmorItem.Type.BOOTS, 1); m.put(ArmorItem.Type.BODY, 1);
        }), 15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(CHAKRA_METAL_INGOT.get()),
                List.of(new ArmorMaterial.Layer(ShinobiPath.id(name))), tough, 0f));
    }

    // ------------------------------------------------------------- blocks

    public static final DeferredBlock<Block> CHAKRA_METAL_ORE = BLOCKS.register("chakra_metal_ore", () -> new DropExperienceBlock(UniformInt.of(1, 3),
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).mapColor(MapColor.STONE)));
    public static final DeferredBlock<Block> DEEPSLATE_CHAKRA_METAL_ORE = BLOCKS.register("deepslate_chakra_metal_ore", () -> new DropExperienceBlock(UniformInt.of(1, 3),
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final DeferredBlock<Block> CHAKRA_METAL_BLOCK = BLOCKS.register("chakra_metal_block", () -> new Block(
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_CYAN)));
    public static final DeferredBlock<Block> NINJA_WORKBENCH = BLOCKS.register("ninja_workbench", () -> new NinjaWorkbenchBlock(
            BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).sound(SoundType.WOOD)));

    static {
        ITEMS.registerSimpleBlockItem(CHAKRA_METAL_ORE);
        ITEMS.registerSimpleBlockItem(DEEPSLATE_CHAKRA_METAL_ORE);
        ITEMS.registerSimpleBlockItem(CHAKRA_METAL_BLOCK);
        ITEMS.registerSimpleBlockItem(NINJA_WORKBENCH);
    }

    // ------------------------------------------------------------- tools and weapons

    public static final DeferredItem<KunaiItem> KUNAI = ITEMS.register("kunai", () -> new KunaiItem(new Item.Properties().stacksTo(16).attributes(KunaiItem.attributes())));
    public static final DeferredItem<ShurikenItem> SHURIKEN = ITEMS.register("shuriken", () -> new ShurikenItem(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<ExplosiveTagItem> EXPLOSIVE_TAG = ITEMS.register("explosive_tag", () -> new ExplosiveTagItem(new Item.Properties().stacksTo(32)));
    public static final DeferredItem<SmokeBombItem> SMOKE_BOMB = ITEMS.register("smoke_bomb", () -> new SmokeBombItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<SwordItem> KATANA = ITEMS.register("katana", () -> new SwordItem(CHAKRA_METAL,
            new Item.Properties().attributes(SwordItem.createAttributes(CHAKRA_METAL, 3, -2.2f))));

    // 0.2 tools and weapons
    public static final DeferredItem<FumaShurikenItem> FUMA_SHURIKEN = ITEMS.register("fuma_shuriken", () -> new FumaShurikenItem(new Item.Properties().stacksTo(4)));
    public static final DeferredItem<SenbonItem> SENBON = ITEMS.register("senbon", () -> new SenbonItem(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<FlashBombItem> FLASH_BOMB = ITEMS.register("flash_bomb", () -> new FlashBombItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<NinjaWireItem> NINJA_WIRE = ITEMS.register("ninja_wire", () -> new NinjaWireItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<ChakraBladeItem> CHAKRA_BLADE = ITEMS.register("chakra_blade", () -> new ChakraBladeItem(
            new Item.Properties().attributes(SwordItem.createAttributes(CHAKRA_METAL, 1, -1.6f))));
    public static final DeferredItem<BoStaffItem> BO_STAFF = ITEMS.register("bo_staff", () -> new BoStaffItem(new Item.Properties().durability(600)));
    public static final DeferredItem<TrainingWeightsItem> TRAINING_WEIGHTS = ITEMS.register("training_weights", () -> new TrainingWeightsItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ExamScrollItem> HEAVEN_SCROLL = ITEMS.register("heaven_scroll", () -> new ExamScrollItem(true, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<ExamScrollItem> EARTH_SCROLL = ITEMS.register("earth_scroll", () -> new ExamScrollItem(false, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<NinkenPupItem> NINKEN_PUP = ITEMS.register("ninken_pup", () -> new NinkenPupItem(new Item.Properties().stacksTo(1)));

    // ------------------------------------------------------------- armor

    public static final DeferredItem<ArmorItem> HEADBAND = ITEMS.register("leaf_headband", () -> new RankArmorItem(SHINOBI, ArmorItem.Type.HELMET, Rank.GENIN,
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(20))));
    public static final DeferredItem<ArmorItem> SAND_HEADBAND = band("sand_headband", SAND_BAND);
    public static final DeferredItem<ArmorItem> MIST_HEADBAND = band("mist_headband", MIST_BAND);
    public static final DeferredItem<ArmorItem> CLOUD_HEADBAND = band("cloud_headband", CLOUD_BAND);
    public static final DeferredItem<ArmorItem> STONE_HEADBAND = band("stone_headband", STONE_BAND);

    static DeferredItem<ArmorItem> band(String id, DeferredHolder<ArmorMaterial, ArmorMaterial> mat) {
        return ITEMS.register(id, () -> new RankArmorItem(mat, ArmorItem.Type.HELMET, Rank.GENIN, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(20))));
    }

    public static DeferredItem<ArmorItem> headband(String village) {
        return switch (village) {
            case "sand" -> SAND_HEADBAND;
            case "mist" -> MIST_HEADBAND;
            case "cloud" -> CLOUD_HEADBAND;
            case "stone" -> STONE_HEADBAND;
            default -> HEADBAND;
        };
    }

    public static final DeferredItem<ArmorItem> CHUNIN_VEST = ITEMS.register("chunin_vest", () -> new RankArmorItem(SHINOBI, ArmorItem.Type.CHESTPLATE, Rank.CHUNIN,
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(20))));
    public static final DeferredItem<ArmorItem> JONIN_VEST = ITEMS.register("jonin_vest", () -> new RankArmorItem(JONIN, ArmorItem.Type.CHESTPLATE, Rank.JONIN,
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(28))));
    public static final DeferredItem<ArmorItem> SHINOBI_PANTS = ITEMS.register("shinobi_pants", () -> new RankArmorItem(SHINOBI, ArmorItem.Type.LEGGINGS, Rank.ACADEMY,
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(20))));
    public static final DeferredItem<ArmorItem> SHINOBI_SANDALS = ITEMS.register("shinobi_sandals", () -> new RankArmorItem(SHINOBI, ArmorItem.Type.BOOTS, Rank.ACADEMY,
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(20))));

    // ------------------------------------------------------------- consumables and scrolls

    public static final DeferredItem<ChakraPaperItem> CHAKRA_PAPER = ITEMS.register("chakra_paper", () -> new ChakraPaperItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<PillItem> SOLDIER_PILL = ITEMS.register("soldier_pill", () -> new PillItem(PillItem.Kind.SOLDIER, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<PillItem> FOOD_PILL = ITEMS.register("food_pill", () -> new PillItem(PillItem.Kind.FOOD, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<PillItem> BLOOD_PILL = ITEMS.register("blood_pill", () -> new PillItem(PillItem.Kind.BLOOD, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<RamenItem> RAMEN = ITEMS.register("ichiraku_ramen", () -> new RamenItem(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(10).saturationModifier(1.0f).usingConvertsTo(Items.BOWL).build())));
    public static final DeferredItem<com.tylermessick.shinobipath.village.LeafMapItem> LEAF_MAP = ITEMS.register("leaf_map",
            () -> new com.tylermessick.shinobipath.village.LeafMapItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<JutsuScrollItem> JUTSU_SCROLL = ITEMS.register("jutsu_scroll", () -> new JutsuScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // ------------------------------------------------------------- entities

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownTool>> THROWN_KUNAI = ENTITIES.register("thrown_kunai",
            () -> EntityType.Builder.<ThrownTool>of(ThrownTool::kunai, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(20)
                    .build(ShinobiPath.id("thrown_kunai").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownTool>> THROWN_SHURIKEN = ENTITIES.register("thrown_shuriken",
            () -> EntityType.Builder.<ThrownTool>of(ThrownTool::shuriken, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(20)
                    .build(ShinobiPath.id("thrown_shuriken").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SmokeBombEntity>> SMOKE_BOMB_ENTITY = ENTITIES.register("smoke_bomb",
            () -> EntityType.Builder.<SmokeBombEntity>of(SmokeBombEntity::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(10)
                    .build(ShinobiPath.id("smoke_bomb").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ExplosiveTagEntity>> TAG_ENTITY = ENTITIES.register("explosive_tag",
            () -> EntityType.Builder.<ExplosiveTagEntity>of(ExplosiveTagEntity::new, MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(2)
                    .build(ShinobiPath.id("explosive_tag").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownTool>> THROWN_SENBON = ENTITIES.register("thrown_senbon",
            () -> EntityType.Builder.<ThrownTool>of(ThrownTool::senbon, MobCategory.MISC).sized(0.2f, 0.2f).clientTrackingRange(6).updateInterval(20)
                    .build(ShinobiPath.id("thrown_senbon").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FumaEntity>> FUMA_ENTITY = ENTITIES.register("fuma_shuriken",
            () -> EntityType.Builder.<FumaEntity>of(FumaEntity::new, MobCategory.MISC).sized(1.2f, 0.3f).clientTrackingRange(8).updateInterval(1)
                    .build(ShinobiPath.id("fuma_shuriken").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FlashBombEntity>> FLASH_BOMB_ENTITY = ENTITIES.register("flash_bomb",
            () -> EntityType.Builder.<FlashBombEntity>of(FlashBombEntity::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(10)
                    .build(ShinobiPath.id("flash_bomb").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WireHook>> WIRE_HOOK = ENTITIES.register("wire_hook",
            () -> EntityType.Builder.<WireHook>of(WireHook::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(8).updateInterval(1)
                    .build(ShinobiPath.id("wire_hook").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WireTrap>> WIRE_TRAP = ENTITIES.register("wire_trap",
            () -> EntityType.Builder.<WireTrap>of(WireTrap::new, MobCategory.MISC).sized(0.8f, 0.4f).clientTrackingRange(6).updateInterval(40)
                    .build(ShinobiPath.id("wire_trap").toString()));

    // ------------------------------------------------------------- workbench

    public static final DeferredHolder<MenuType<?>, MenuType<NinjaMenu>> NINJA_MENU = MENUS.register("ninja_workbench",
            () -> new MenuType<>(NinjaMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<NinjaRecipe>> NINJA_RECIPE = SERIALIZERS.register("ninja_shaped", NinjaRecipe.Serializer::new);

    /** Every gear item, in creative-tab order. */
    public static List<Supplier<? extends ItemLike>> tabOrder() {
        return List.of(KUNAI, SHURIKEN, EXPLOSIVE_TAG, SMOKE_BOMB, KATANA, HEADBAND, SAND_HEADBAND, MIST_HEADBAND, CLOUD_HEADBAND, STONE_HEADBAND, CHUNIN_VEST, JONIN_VEST, SHINOBI_PANTS, SHINOBI_SANDALS,
                CHAKRA_PAPER, SOLDIER_PILL, FOOD_PILL, BLOOD_PILL, RAMEN, JUTSU_SCROLL, NINJA_WORKBENCH, CHAKRA_METAL_ORE, DEEPSLATE_CHAKRA_METAL_ORE,
                RAW_CHAKRA_METAL, CHAKRA_METAL_INGOT, CHAKRA_METAL_NUGGET, CHAKRA_METAL_BLOCK, NINJA_INK, LEAF_MAP,
                FUMA_SHURIKEN, SENBON, FLASH_BOMB, NINJA_WIRE, CHAKRA_BLADE, BO_STAFF, TRAINING_WEIGHTS, NINKEN_PUP);
    }

    public static void init(IEventBus bus) {
        COMPONENTS.register(bus);
        ARMOR.register(bus);
        BLOCKS.register(bus);
        ArsenalGen.init();
        com.tylermessick.shinobipath.rare.EyeTransplant.init();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        SERIALIZERS.register(bus);
    }
}
