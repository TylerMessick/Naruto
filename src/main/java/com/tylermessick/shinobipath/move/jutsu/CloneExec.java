package com.tylermessick.shinobipath.move.jutsu;

import com.tylermessick.shinobipath.entity.clone.CloneEntity;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.move.Owned;
import com.tylermessick.shinobipath.move.SpellKit;
import com.tylermessick.shinobipath.registry.SpEntities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Clone Jutsu and Shadow Clone. Clones pop out of a puff of smoke in a fan beside the caster. Clone Jutsu makes
 * illusions that draw enemies; Shadow Clone makes solid clones with one hit point that fight beside the caster.
 * Casting again replaces the caster's earlier clones of the same kind. Params: count, life_t, damage.
 */
public final class CloneExec implements MoveExecutor {
    private final boolean illusory;

    public CloneExec(boolean illusory) {
        this.illusory = illusory;
    }

    @Override
    public void start(Ctx ctx) {}

    @Override
    public boolean tick(Ctx ctx) {
        if (ctx.activeTicks() < ctx.contactTick()) return true;
        if (!(ctx.caster() instanceof Player p)) return false;
        for (CloneEntity old : Owned.entities(p.getUUID(), CloneEntity.class)) if (old.illusory() == illusory) old.poof();
        int n = Math.round(ctx.tiered("count"));
        int life = Math.round(ctx.tiered("life_t"));
        Vec3 f = SpellKit.bodyFwd(p), r = SpellKit.bodyRight(p);
        for (int i = 0; i < n; i++) {
            double side = (i % 2 == 0 ? 1 : -1) * (1.4 + (i / 2) * 1.2);
            Vec3 at = SpellKit.ground(ctx.level(), p.position().add(r.scale(side)).add(f.scale(-0.3 * (i / 2))));
            CloneEntity c = SpEntities.CLONE.get().create(ctx.level());
            if (c == null) continue;
            c.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
            c.setYHeadRot(p.getYHeadRot());
            c.setup(p, illusory, life, ctx.tiered("damage") * ctx.power(), ctx.jutsu().id());
            ctx.level().addFreshEntity(c);
            ctx.own(c);
            ctx.fx("smoke_puff").at(at.add(0, 0.9, 0)).size(1.3f).life(16).spawn();
        }
        ctx.sound("cast", p.position(), 0.9f, 1.3f);
        return false;
    }
}
