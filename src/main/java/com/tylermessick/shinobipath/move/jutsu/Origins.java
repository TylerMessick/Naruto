package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.SpellKit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Where jutsu leave the body. */
public final class Origins {
    private Origins() {}

    /** Just in front of the mouth, along the live look (fire and water are breathed out). */
    public static Vec3 mouth(LivingEntity e, Vec3 look) {
        return e.getEyePosition().add(0, -0.18 * e.getScale(), 0).add(look.scale(0.55 * e.getScale()));
    }

    public static Vec3 mouth(Ctx ctx) {
        return mouth(ctx.caster(), SpellKit.look(ctx));
    }

    /** In front of the chest, between the hands. */
    public static Vec3 palms(Ctx ctx) {
        LivingEntity e = ctx.caster();
        return e.position().add(0, 1.15 * e.getScale(), 0).add(SpellKit.look(ctx).scale(0.8 * e.getScale()));
    }

    /** The right hand held out (Chidori, Rasengan). */
    public static Vec3 rightHand(LivingEntity e, float fwd, float up) {
        return SpellKit.hand(e, 1f, fwd, up);
    }
}
