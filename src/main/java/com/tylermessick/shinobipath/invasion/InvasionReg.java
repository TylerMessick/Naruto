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
    public static final DeferredHolder<EntityType<?>, EntityType<Bijuu>> SHUKAKU = ENTITIES.register("shukaku",
            () -> EntityType.Builder.<Bijuu>of(Bijuu::new, MobCategory.MONSTER).sized(6.0f, 11.0f).clientTrackingRange(16).fireImmune()
                    .build(ShinobiPath.id("shukaku").toString()));

    static <T extends Item> DeferredItem<T> item(String id, Supplier<T> s) {
        DeferredItem<T> d = ITEMS.register(id, s);
        TAB.add(d);
        return d;
    }

    public static final DeferredItem<ContractScrollItem> TOAD_CONTRACT = item("toad_contract", () -> new ContractScrollItem("toad", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> SNAKE_CONTRACT = item("snake_contract", () -> new ContractScrollItem("snake", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ContractScrollItem> NINKEN_CONTRACT = item("ninken_contract", () -> new ContractScrollItem("ninken", new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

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
        e.put(SHUKAKU.get(), Bijuu.attributes().build());
    }

    @SubscribeEvent
    static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            Executors.register("summon", SummonExec::new);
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
