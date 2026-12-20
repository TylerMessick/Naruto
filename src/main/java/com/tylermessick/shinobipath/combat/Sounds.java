package com.tylermessick.shinobipath.combat;

import com.tylermessick.shinobipath.ShinobiPath;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Original sound design: every event here is a sounds.json entry with our own .ogg files (tools/sound/gen.py). */
public final class Sounds {
    private Sounds() {}

    public static final DeferredRegister<SoundEvent> REG = DeferredRegister.create(Registries.SOUND_EVENT, ShinobiPath.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DUMMY_HIT = reg("dummy.hit");

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return REG.register(name, () -> SoundEvent.createVariableRangeEvent(ShinobiPath.id(name)));
    }

    public static void play(Entity at, DeferredHolder<SoundEvent, SoundEvent> s, SoundSource src, float vol, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), s.value(), src, vol, pitch);
    }
}
