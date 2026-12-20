package com.tylermessick.shinobipath.client.spell.kinds;

import com.tylermessick.shinobipath.client.spell.FxCanvas;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Body-relative points for effects that ride on a creature (offsets from its feet, scaled with it). */
final class Body {
    private Body() {}

    static float yaw(Entity e, float partial) {
        return e instanceof LivingEntity le ? Mth.rotLerp(partial, le.yBodyRotO, le.yBodyRot) : e.getYRot();
    }

    static Vec3 fwd(Entity e, float partial) {
        double y = Math.toRadians(yaw(e, partial));
        return new Vec3(-Math.sin(y), 0, Math.cos(y));
    }

    static Vec3 right(Entity e, float partial) {
        double y = Math.toRadians(yaw(e, partial));
        return new Vec3(-Math.cos(y), 0, -Math.sin(y));
    }

    /** {@code side} blocks to the right, {@code fwd} ahead and {@code up} above the feet. */
    static Vec3 at(Entity e, FxCanvas c, float side, float fwd, float up) {
        float s = e instanceof LivingEntity le ? le.getScale() : 1f;
        return fwd(e, c.partial).scale(fwd * s).add(right(e, c.partial).scale(side * s)).add(0, up * s, 0);
    }

    static Vec3 look(Entity e, float partial) {
        return e.getViewVector(partial);
    }
}
