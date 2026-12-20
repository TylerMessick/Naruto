package com.tylermessick.shinobipath.invasion;

import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.move.CastPipeline;
import com.tylermessick.shinobipath.move.Ctx;
import com.tylermessick.shinobipath.move.MoveExecutor;
import com.tylermessick.shinobipath.village.NinkenEntity;
import com.tylermessick.shinobipath.village.VillageReg;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Summoning Jutsu: slam a palm down and call your contract's animal through a burst of smoke. Sneak while casting
 * (Skilled mastery or better) to call the giant one you can ride; at Skilled or better a plain cast calls the battle-sized one,
 * twice as big and much tougher than the small one. The ninken contract calls a pack of hounds for a
 * minute instead (three, five at Master). Calling again sends the earlier summons back first.
 */
public final class SummonExec implements MoveExecutor {
    @Override
    public CastPipeline.Reject precheck(ServerPlayer caster, JutsuDef jutsu) {
        return caster.getData(ModAttachments.SHINOBI).contract.isEmpty() ? CastPipeline.Reject.NEEDS : CastPipeline.Reject.NONE;
    }

    @Override
    public void start(Ctx ctx) {
        LivingEntity c = ctx.caster();
        ServerLevel sl = ctx.level();
        String contract = c instanceof Player p ? p.getData(ModAttachments.SHINOBI).contract : "toad";
        for (Summon s : sl.getEntitiesOfClass(Summon.class, c.getBoundingBox().inflate(96), s -> s.getOwner() == c)) s.poof();
        Vec3 look = c.getLookAngle().multiply(1, 0, 1).normalize();
        boolean giant = c.isShiftKeyDown() && ctx.tier() >= 2;
        boolean medium = !giant && ctx.tier() >= 2;
        Vec3 at = c.position().add(look.scale(giant ? 5 : 2.2));
        ctx.fx("summon_seal").at(c.position().add(look.scale(1.0))).size(giant ? 3.5f : 1.6f).life(24).spawn();
        ctx.fx("summon_smoke").at(at.add(0, giant ? 3 : 0.8, 0)).size(giant ? 7f : 2f).life(30).spawn();
        ctx.sound("cast", at, 1.2f, giant ? 0.5f : 1.0f);
        if (contract.equals("ninken")) {
            int n = ctx.tier() >= 4 ? 5 : 3;
            for (int i = 0; i < n; i++) {
                NinkenEntity dog = VillageReg.NINKEN.get().create(sl);
                if (dog == null) continue;
                double a = Math.PI * 2 * i / n;
                dog.moveTo(at.x + Math.cos(a) * 1.2, at.y, at.z + Math.sin(a) * 1.2, c.getYRot(), 0);
                dog.finalizeSpawn(sl, sl.getCurrentDifficultyAt(dog.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
                if (c instanceof Player p) dog.tame(p);
                dog.summonedFor(20 * 60);
                if (c.getLastHurtMob() != null) dog.setTarget(c.getLastHurtMob());
                sl.addFreshEntity(dog);
            }
            return;
        }
        EntityType<Summon> type = switch (contract) {
            case "snake" -> giant ? InvasionReg.GIANT_SNAKE.get() : InvasionReg.SNAKE.get();
            case "monkey" -> giant ? InvasionReg.MONKEY_KING.get() : InvasionReg.MONKEY.get();
            case "salamander" -> giant ? InvasionReg.GIANT_SALAMANDER.get() : InvasionReg.SALAMANDER.get();
            case "clam" -> giant ? InvasionReg.GIANT_CLAM.get() : InvasionReg.CLAM.get();
            case "slug" -> giant ? InvasionReg.GIANT_SLUG.get() : InvasionReg.SLUG.get();
            case "hawk" -> giant ? InvasionReg.GIANT_HAWK.get() : InvasionReg.HAWK.get();
            default -> giant ? InvasionReg.GIANT_TOAD.get() : InvasionReg.TOAD.get();
        };
        Summon s = type.create(sl);
        if (s == null) return;
        s.moveTo(at.x, at.y, at.z, c.getYRot(), 0);
        if (medium) {
            var sc = s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
            if (sc != null) sc.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(com.tylermessick.shinobipath.ShinobiPath.id("battle_size"), 1.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            var hp = s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (hp != null) hp.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(com.tylermessick.shinobipath.ShinobiPath.id("battle_hp"), 1.5,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            var dmg = s.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            if (dmg != null) dmg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(com.tylermessick.shinobipath.ShinobiPath.id("battle_dmg"), 1.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        if (c instanceof Player p) s.tame(p);
        s.setHealth(s.getMaxHealth());
        sl.addFreshEntity(s);
        if (giant && c instanceof Player p) p.startRiding(s);
    }

    @Override
    public boolean tick(Ctx ctx) { return false; }
}
