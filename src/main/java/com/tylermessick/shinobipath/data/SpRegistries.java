package com.tylermessick.shinobipath.data;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Content registries: datapack-loaded on world load and synced to clients. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class SpRegistries {
    private SpRegistries() {}

    public static final ResourceKey<Registry<JutsuDef>> JUTSU = key("jutsu");
    public static final ResourceKey<Registry<RareDef>> RARE = key("rare_ability");

    private static <T> ResourceKey<Registry<T>> key(String path) {
        return ResourceKey.createRegistryKey(ShinobiPath.id(path));
    }

    @SubscribeEvent
    static void onNewRegistries(DataPackRegistryEvent.NewRegistry e) {
        e.dataPackRegistry(JUTSU, JutsuDef.CODEC, JutsuDef.CODEC);
        e.dataPackRegistry(RARE, RareDef.CODEC, RareDef.CODEC);
    }

    public static List<JutsuDef> jutsu(RegistryAccess access) {
        return access.registry(JUTSU).map(r -> r.stream().sorted(Comparator.comparing(JutsuDef::id)).toList()).orElse(List.of());
    }

    public static Optional<JutsuDef> jutsu(RegistryAccess access, String id) {
        if (id == null || id.isEmpty()) return Optional.empty();
        ResourceLocation rl = id.contains(":") ? ResourceLocation.tryParse(id) : ShinobiPath.id(id);
        if (rl == null) return Optional.empty();
        return access.registry(JUTSU).flatMap(r -> r.getOptional(rl));
    }

    public static List<RareDef> rares(RegistryAccess access) {
        return access.registry(RARE).map(r -> r.stream().sorted(Comparator.comparing(RareDef::id)).toList()).orElse(List.of());
    }

    public static Optional<RareDef> rare(RegistryAccess access, ResourceLocation id) {
        if (id == null) return Optional.empty();
        return access.registry(RARE).flatMap(r -> r.getOptional(id));
    }
}
