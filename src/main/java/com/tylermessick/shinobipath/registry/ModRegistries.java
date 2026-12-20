package com.tylermessick.shinobipath.registry;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.TrainingDummy;
import com.tylermessick.shinobipath.item.TrainingDummyItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entities, items and the creative tab. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModRegistries {
    private ModRegistries() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ShinobiPath.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ShinobiPath.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ShinobiPath.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<TrainingDummy>> TRAINING_DUMMY = ENTITIES.register("training_dummy",
            () -> EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC).sized(0.7f, 1.95f).clientTrackingRange(10)
                    .build(ShinobiPath.id("training_dummy").toString()));

    /** The synced technique shape (Build spec section 8). Never saved; tracked every tick so projectiles stay smooth. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.tylermessick.shinobipath.entity.SpellFx>> SPELL_FX = ENTITIES.register("spell_fx",
            () -> EntityType.Builder.<com.tylermessick.shinobipath.entity.SpellFx>of(com.tylermessick.shinobipath.entity.SpellFx::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(6).updateInterval(2).noSave().noSummon().fireImmune()
                    .build(ShinobiPath.id("spell_fx").toString()));

    public static final DeferredHolder<Item, TrainingDummyItem> TRAINING_DUMMY_ITEM = ITEMS.register("training_dummy",
            () -> new TrainingDummyItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.shinobipath"))
            .icon(() -> new ItemStack(com.tylermessick.shinobipath.gear.GearReg.KUNAI.get()))
            .displayItems((params, out) -> {
                out.accept(TRAINING_DUMMY_ITEM.get());
                for (var it : com.tylermessick.shinobipath.gear.GearReg.tabOrder()) out.accept(it.get());
                for (var it : com.tylermessick.shinobipath.gear.ArsenalGen.all()) out.accept(it.get());
                for (var it : com.tylermessick.shinobipath.rare.EyeTransplant.all()) out.accept(it.get());
                for (var it : com.tylermessick.shinobipath.invasion.InvasionReg.tabOrder()) out.accept(it.get());
                params.holders().lookup(com.tylermessick.shinobipath.data.SpRegistries.JUTSU).ifPresent(reg -> reg.listElements().forEach(h -> {
                    if (!h.value().isRare()) out.accept(com.tylermessick.shinobipath.gear.JutsuScrollItem.of(h.value().id()));
                }));
            })
            .build());

    @SubscribeEvent
    static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(TRAINING_DUMMY.get(), TrainingDummy.attributes().build());
    }
}
