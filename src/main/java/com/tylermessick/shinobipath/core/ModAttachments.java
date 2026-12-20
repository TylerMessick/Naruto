package com.tylermessick.shinobipath.core;

import com.tylermessick.shinobipath.ShinobiPath;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    private ModAttachments() {}

    public static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ShinobiPath.MOD_ID);

    public static final Supplier<AttachmentType<ShinobiData>> SHINOBI = TYPES.register("shinobi",
            () -> AttachmentType.serializable(() -> new ShinobiData()).copyOnDeath().build());
}
