package com.tylermessick.shinobipath.client.voxel;

import com.tylermessick.shinobipath.invasion.Bijuu;
import com.tylermessick.shinobipath.invasion.InvasionReg;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renderers for every entity drawn with a {@link VoxelModel}. */
public final class VoxelRenderers {
    private VoxelRenderers() {}

    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(InvasionReg.TOAD.get(), c -> new VoxelRenderer<>(c, () -> Models.toad(false), Models.toadAnim(), 1.0f, 0.6f));
        e.registerEntityRenderer(InvasionReg.GIANT_TOAD.get(), c -> new VoxelRenderer<>(c, () -> Models.toad(true), Models.toadAnim(), 5.0f, 3f));
        e.registerEntityRenderer(InvasionReg.SNAKE.get(), c -> new VoxelRenderer<>(c, () -> Models.snake(false), Models.snakeAnim(), 0.8f, 0.5f));
        e.registerEntityRenderer(InvasionReg.GIANT_SNAKE.get(), c -> new VoxelRenderer<>(c, () -> Models.snake(true), Models.snakeAnim(), 4.5f, 2.5f));
        e.registerEntityRenderer(InvasionReg.PUPPET.get(), c -> new VoxelRenderer<>(c, Models::puppet, Models.puppetAnim(), 1.0f, 0.5f));
        e.registerEntityRenderer(InvasionReg.KURAMA.get(), c -> new VoxelRenderer<Bijuu>(c, Models::kurama, Models.kuramaAnim(), 8f, 4f) {
            @Override
            protected float scaleFor(Bijuu b) { return 8f * b.renderScale(); }
        });
        e.registerEntityRenderer(InvasionReg.GYUKI.get(), c -> new VoxelRenderer<Bijuu>(c, Models::gyuki, Models.gyukiAnim(), 8f, 4f) {
            @Override
            protected float scaleFor(Bijuu b) { return 8f * b.renderScale(); }
        });
        e.registerEntityRenderer(InvasionReg.SHUKAKU.get(), c -> new VoxelRenderer<Bijuu>(c, Models::shukaku, Models.shukakuAnim(), 8f, 4f) {
            @Override
            protected float scaleFor(Bijuu b) { return 8f * b.renderScale(); }
        });
    }
}
