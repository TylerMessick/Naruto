package com.tylermessick.shinobipath.client.hud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.config.ShinobiConfig;
import com.tylermessick.shinobipath.net.S2CDamageNumber;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Element-colored damage numbers (GDD: Feedback rules, optional): each jutsu hit you land pops a number that floats up and fades. */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class DamageNumbers {
    private DamageNumbers() {}

    record Pop(Vec3 at, String text, int color, long born) {}

    static final List<Pop> POPS = new ArrayList<>();
    static final int LIFE_T = 24;

    public static void add(S2CDamageNumber p) {
        if (ShinobiConfig.CLIENT_SPEC.isLoaded() && !ShinobiConfig.DAMAGE_NUMBERS.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        String t = p.amount() >= 10 ? String.valueOf(Math.round(p.amount())) : String.format("%.1f", p.amount());
        // elemental advantage marker (GDD: advantage and disadvantage flash small icons at the clash point)
        int flag = p.color() >>> 24;
        if (flag == 1) t = t + " \u25B2";
        else if (flag == 2) t = t + " \u25BC";
        double jx = (mc.level.random.nextDouble() - 0.5) * 0.6, jz = (mc.level.random.nextDouble() - 0.5) * 0.6;
        POPS.add(new Pop(new Vec3(p.x() + jx, p.y(), p.z() + jz), t, p.color(), mc.level.getGameTime()));
        if (POPS.size() > 40) POPS.remove(0);
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || POPS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { POPS.clear(); return; }
        Camera cam = e.getCamera();
        Vec3 eye = cam.getPosition();
        PoseStack ps = e.getPoseStack();
        Font font = mc.font;
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float now = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Iterator<Pop> it = POPS.iterator(); it.hasNext(); ) {
            Pop p = it.next();
            float age = now - p.born();
            if (age > LIFE_T) { it.remove(); continue; }
            float a = 1f - Math.max(0f, age - LIFE_T * 0.5f) / (LIFE_T * 0.5f);
            Vec3 at = p.at().add(0, age * 0.04, 0).subtract(eye);
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            ps.mulPose(cam.rotation());
            float s = 0.03f;
            ps.scale(s, -s, s);
            int alpha = Math.max(8, (int) (a * 255)) << 24;
            float w = font.width(p.text()) / 2f;
            font.drawInBatch(p.text(), -w, 0, alpha | (p.color() & 0xFFFFFF), true, ps.last().pose(), buf, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
            ps.popPose();
        }
        buf.endBatch();
    }
}
