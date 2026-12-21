package com.tylermessick.shinobipath.client.puppet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.invasion.Puppet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Chakra threads: thin blue lines from a puppeteer's fingers to the head and arms of each puppet they move. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class PuppetThreads {
    private PuppetThreads() {}

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = null;
        PoseStack ps = e.getPoseStack();
        for (Puppet p : mc.level.getEntitiesOfClass(Puppet.class, mc.player.getBoundingBox().inflate(48), q -> q.masterId() >= 0)) {
            Entity m = mc.level.getEntity(p.masterId());
            if (m == null) continue;
            if (vc == null) vc = buf.getBuffer(RenderType.lines());
            Vec3 mp = m.getPosition(pt), pp = p.getPosition(pt);
            float yaw = (float) Math.toRadians(-m.getViewYRot(pt));
            Vec3 fwd = new Vec3(Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-fwd.z, 0, fwd.x);
            Vec3 hand = mp.add(0, m.getBbHeight() * 0.62, 0).add(fwd.scale(0.35));
            double top = p.getBbHeight();
            Vec3[] ends = {pp.add(0, top, 0), pp.add(right.scale(0.45)).add(0, top * 0.7, 0), pp.add(right.scale(-0.45)).add(0, top * 0.7, 0)};
            for (int i = 0; i < ends.length; i++) {
                Vec3 a = hand.add(right.scale((i - 1) * 0.12)).subtract(cam), b = ends[i].subtract(cam);
                Vec3 n = b.subtract(a).normalize();
                PoseStack.Pose pose = ps.last();
                vc.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(127, 208, 255, 200).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
                vc.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(127, 208, 255, 200).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
            }
        }
        if (vc != null) buf.endBatch(RenderType.lines());
    }
}
