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
        e.registerEntityRenderer(InvasionReg.MONKEY.get(), c -> new VoxelRenderer<>(c, () -> Models11.monkey(false), Models11.monkeyAnim(), 1.0f, 0.4f));
        e.registerEntityRenderer(InvasionReg.MONKEY_KING.get(), c -> new VoxelRenderer<>(c, () -> Models11.monkey(true), Models11.monkeyAnim(), 3.2f, 1.6f));
        e.registerEntityRenderer(InvasionReg.SALAMANDER.get(), c -> new VoxelRenderer<>(c, () -> Models11.salamander(false), Models11.salamanderAnim(), 1.0f, 0.5f));
        e.registerEntityRenderer(InvasionReg.GIANT_SALAMANDER.get(), c -> new VoxelRenderer<>(c, () -> Models11.salamander(true), Models11.salamanderAnim(), 4.5f, 2.6f));
        e.registerEntityRenderer(InvasionReg.CLAM.get(), c -> new VoxelRenderer<>(c, () -> Models11.clam(false), Models11.clamAnim(), 1.2f, 0.5f));
        e.registerEntityRenderer(InvasionReg.GIANT_CLAM.get(), c -> new VoxelRenderer<>(c, () -> Models11.clam(true), Models11.clamAnim(), 6.0f, 3f));
        e.registerEntityRenderer(InvasionReg.SLUG.get(), c -> new VoxelRenderer<>(c, () -> Models11.slug(false), Models11.slugAnim(), 0.9f, 0.4f));
        e.registerEntityRenderer(InvasionReg.GIANT_SLUG.get(), c -> new VoxelRenderer<>(c, () -> Models11.slug(true), Models11.slugAnim(), 4.0f, 2f));
        e.registerEntityRenderer(InvasionReg.HAWK.get(), c -> new VoxelRenderer<>(c, () -> Models11.hawk(false), Models11.hawkAnim(), 1.0f, 0.4f));
        e.registerEntityRenderer(InvasionReg.GIANT_HAWK.get(), c -> new VoxelRenderer<>(c, () -> Models11.hawk(true), Models11.hawkAnim(), 4.2f, 2f));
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
        beast(e, InvasionReg.MATATABI.get(), Models06::matatabi, Models06.matatabiAnim());
        beast(e, InvasionReg.ISOBU.get(), Models06::isobu, Models06.isobuAnim());
        beast(e, InvasionReg.SON_GOKU.get(), Models06::sonGoku, Models06.sonGokuAnim());
        beast(e, InvasionReg.KOKUO.get(), Models06::kokuo, Models06.kokuoAnim());
        beast(e, InvasionReg.SAIKEN.get(), Models06::saiken, Models06.saikenAnim());
        beast(e, InvasionReg.CHOMEI.get(), Models06::chomei, Models06.chomeiAnim());
        beast(e, InvasionReg.TEN_TAILS.get(), Models06::tenTails, Models06.tenTailsAnim());
        e.registerEntityRenderer(InvasionReg.SHUKAKU.get(), c -> new VoxelRenderer<Bijuu>(c, Models::shukaku, Models.shukakuAnim(), 8f, 4f) {
            @Override
            protected float scaleFor(Bijuu b) { return 8f * b.renderScale(); }
        });
    }

    static void beast(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e, net.minecraft.world.entity.EntityType<com.tylermessick.shinobipath.invasion.Bijuu> t,
                      java.util.function.Supplier<VoxelModel> m, VoxelModel.Anim<VoxelRenderer.State> a) {
        e.registerEntityRenderer(t, c -> new VoxelRenderer<com.tylermessick.shinobipath.invasion.Bijuu>(c, m, a, 8f, 4f) {
            @Override
            protected float scaleFor(com.tylermessick.shinobipath.invasion.Bijuu b) { return 8f * b.renderScale(); }
        });
    }
}
