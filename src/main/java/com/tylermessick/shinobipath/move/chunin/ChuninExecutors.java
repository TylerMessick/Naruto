package com.tylermessick.shinobipath.move.chunin;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.move.CopyExec;
import com.tylermessick.shinobipath.move.Executors;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Registers the executors the 0.2 (Chunin Exams) jutsu JSON uses. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ChuninExecutors {
    private ChuninExecutors() {}

    @SubscribeEvent
    static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            Executors.register("flicker", FlickerExec::new);
            Executors.register("heal", HealExec::new);
            Executors.register("mist_servant", MistServantExec::new);
            Executors.register("gates", GatesExec::new);
            Executors.register("reverse_lotus", ReverseLotusExec::new);
            Executors.register("ice_mirrors", IceMirrorsExec::new);
            Executors.register("ice_dome", IceDomeExec::new);
            Executors.register("byakugan", Eyes.ByakuganExec::new);
            Executors.register("sharingan", Eyes.SharinganExec::new);
            Executors.register("palms", PalmsExec::new);
            Executors.register("rotation", RotationExec::new);
            Executors.register("copy", CopyExec::new);
        });
    }
}
