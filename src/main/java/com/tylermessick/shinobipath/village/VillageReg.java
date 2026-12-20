package com.tylermessick.shinobipath.village;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Villagers, foes and the village's block. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class VillageReg {
    private VillageReg() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ShinobiPath.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<TownNpc>> TOWN_NPC = ENTITIES.register("leaf_villager",
            () -> EntityType.Builder.<TownNpc>of(TownNpc::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(10)
                    .build(ShinobiPath.id("leaf_villager").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NinjaFoe>> BANDIT = ENTITIES.register("bandit",
            () -> EntityType.Builder.<NinjaFoe>of(NinjaFoe::new, MobCategory.MONSTER).sized(0.6f, 1.8f).clientTrackingRange(10)
                    .build(ShinobiPath.id("bandit").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NinjaFoe>> ROGUE_NINJA = ENTITIES.register("rogue_ninja",
            () -> EntityType.Builder.<NinjaFoe>of(NinjaFoe::new, MobCategory.MONSTER).sized(0.6f, 1.8f).clientTrackingRange(10)
                    .build(ShinobiPath.id("rogue_ninja").toString()));
    /** Exam opponents and bosses: set up in code, never spawned naturally. */
    public static final DeferredHolder<EntityType<?>, EntityType<NinjaFoe>> SHINOBI = ENTITIES.register("shinobi",
            () -> EntityType.Builder.<NinjaFoe>of(NinjaFoe::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(10)
                    .build(ShinobiPath.id("shinobi").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ForestBeast>> CENTIPEDE = ENTITIES.register("giant_centipede",
            () -> EntityType.Builder.<ForestBeast>of(ForestBeast::new, MobCategory.MONSTER).sized(1.8f, 0.8f).clientTrackingRange(10)
                    .build(ShinobiPath.id("giant_centipede").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ForestBeast>> TIGER = ENTITIES.register("forest_tiger",
            () -> EntityType.Builder.<ForestBeast>of(ForestBeast::new, MobCategory.MONSTER).sized(1.3f, 1.4f).clientTrackingRange(10)
                    .build(ShinobiPath.id("forest_tiger").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ForestBeast>> LEECH = ENTITIES.register("giant_leech",
            () -> EntityType.Builder.<ForestBeast>of(ForestBeast::new, MobCategory.MONSTER).sized(1.4f, 0.7f).clientTrackingRange(10)
                    .build(ShinobiPath.id("giant_leech").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<NinkenEntity>> NINKEN = ENTITIES.register("ninken",
            () -> EntityType.Builder.<NinkenEntity>of(NinkenEntity::new, MobCategory.CREATURE).sized(0.6f, 0.85f).clientTrackingRange(10)
                    .build(ShinobiPath.id("ninken").toString()));

    public static void init(IEventBus bus) {
        ChuninExam.init();
        ENTITIES.register(bus);
        var prev = com.tylermessick.shinobipath.move.Clones.NPC_TIER;
        com.tylermessick.shinobipath.move.Clones.NPC_TIER = e -> e instanceof NinjaFoe f ? f.tier() : prev.applyAsInt(e);
    }

    @SubscribeEvent
    static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(TOWN_NPC.get(), TownNpc.attributes().build());
        e.put(BANDIT.get(), NinjaFoe.attributes().build());
        e.put(ROGUE_NINJA.get(), NinjaFoe.attributes().build());
        e.put(SHINOBI.get(), NinjaFoe.attributes().build());
        e.put(CENTIPEDE.get(), ForestBeast.attributes(ForestBeast.Kind.CENTIPEDE).build());
        e.put(TIGER.get(), ForestBeast.attributes(ForestBeast.Kind.TIGER).build());
        e.put(LEECH.get(), ForestBeast.attributes(ForestBeast.Kind.LEECH).build());
        e.put(NINKEN.get(), NinkenEntity.attributes().build());
    }

    @SubscribeEvent
    static void onSpawnPlacements(RegisterSpawnPlacementsEvent e) {
        // bandits and rogue ninja walk the forests by day as well as by night
        for (var t : java.util.List.of(BANDIT.get(), ROGUE_NINJA.get())) {
            e.register(t, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, rnd) -> level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                            && Monster.checkMobSpawnRules(type, level, reason, pos, rnd)
                            && level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.DIRT)
                            && !LeafSite.nearVillage(level, pos, 96)
                            && !(level instanceof net.minecraft.server.level.ServerLevel sl && VanillaVillages.get(sl.getServer()).near(pos, 64)),
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }
}
