package com.tylermessick.shinobipath.client.compat;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * Shoulder Surfing Reloaded (optional): its over-the-shoulder camera can look somewhere other than where the player
 * faces. Jutsu aim where the crosshair points instead: a ray from the camera finds the spot under the crosshair, and the
 * cast leaves the player's eyes toward it, with the player turned to face it. Without the mod, aim is unchanged.
 */
public final class ShoulderAim {
    private ShoulderAim() {}

    private static Boolean present;
    private static Object instance;
    private static Method isShoulderSurfing;

    static boolean active() {
        if (present == null) {
            present = ModList.get().isLoaded("shouldersurfing");
            if (present) {
                try {
                    Class<?> c = Class.forName("com.github.exopandora.shouldersurfing.api.client.ShoulderSurfing");
                    instance = c.getMethod("getInstance").invoke(null);
                    isShoulderSurfing = instance.getClass().getMethod("isShoulderSurfing");
                    isShoulderSurfing.setAccessible(true);
                } catch (Throwable t) {
                    present = false;
                    com.tylermessick.shinobipath.ShinobiPath.LOG.warn("Shoulder Surfing aim hook off: {}", t.toString());
                }
            }
        }
        if (!present) return false;
        try {
            return (Boolean) isShoulderSurfing.invoke(instance);
        } catch (Throwable t) {
            return false;
        }
    }

    /** The direction a jutsu should fly from the player's eyes: toward the crosshair when Shoulder Surfing's camera is on. */
    public static Vec3 look(LocalPlayer pl) {
        Vec3 own = pl.getViewVector(1f);
        if (!active()) return own;
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 from = cam.getPosition(), dir = new Vec3(cam.getLookVector());
        double range = 96;
        Vec3 to = from.add(dir.scale(range));
        HitResult block = pl.level().clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, pl));
        Vec3 point = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        EntityHitResult ent = ProjectileUtil.getEntityHitResult(pl.level(), pl, from, point, new AABB(from, point).inflate(1),
                e -> e != pl && e.isPickable() && !e.isSpectator());
        if (ent != null) point = ent.getLocation();
        Vec3 aim = point.subtract(pl.getEyePosition());
        if (aim.lengthSqr() < 1e-4) return own;
        aim = aim.normalize();
        // face where the jutsu goes, so the cast animation and the server's own look agree
        pl.setYRot((float) Math.toDegrees(Math.atan2(-aim.x, aim.z)));
        pl.setXRot((float) Math.toDegrees(-Math.asin(Math.max(-1, Math.min(1, aim.y)))));
        pl.setYHeadRot(pl.getYRot());
        return aim;
    }
}
