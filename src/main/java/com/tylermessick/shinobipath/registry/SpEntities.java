package com.tylermessick.shinobipath.registry;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.entity.clone.CloneEntity;
import com.tylermessick.shinobipath.move.Clones;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Creatures added by the jutsu and the world: clones (and, as they come, villagers, enemies and bosses). */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class SpEntities {
    private SpEntities() {}

    public static final DeferredHolder<EntityType<?>, EntityType<CloneEntity>> CLONE = ModRegistries.ENTITIES.register("clone",
            () -> EntityType.Builder.<CloneEntity>of(CloneEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(10)
                    .noSave().build(ShinobiPath.id("clone").toString()));

    public static void init() {}

    @SubscribeEvent
    static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(CLONE.get(), CloneEntity.attributes().build());
    }

    @SubscribeEvent
    static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            var prev = Clones.OWNER;
            Clones.OWNER = en -> en instanceof CloneEntity c ? c.owner() : prev.apply(en);
        });
    }
}
