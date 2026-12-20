package com.tylermessick.shinobipath.client.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Mind Transfer on the client: while the view is inside a host mob, the movement keys and attack steer the host. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class ClientMind {
    private ClientMind() {}

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.getCameraEntity() instanceof Mob)) return;
        var in = mc.player.input;
        int attack = 0;
        while (mc.options.keyAttack.consumeClick()) attack = 1;
        PacketDistributor.sendToServer(new C2SAction("mind_move", "", attack, in.leftImpulse, in.jumping ? 1 : 0, in.forwardImpulse));
    }
}
