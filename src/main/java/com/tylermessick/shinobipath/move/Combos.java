package com.tylermessick.shinobipath.move;

import com.tylermessick.shinobipath.core.Element;
import com.tylermessick.shinobipath.data.JutsuDef;
import com.tylermessick.shinobipath.entity.SpellFx;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;

/**
 * Jutsu combos (GDD: Casting and the loadout): two elemental jutsu released within a second of each other, aimed at the
 * same spot, fuse into a bigger effect there. Works between teammates too.
 * <ul>
 *   <li>Wind + Fire: Fire Tornado (burning blast)</li>
 *   <li>Water + Lightning: Storm Surge (shock that slows)</li>
 *   <li>Earth + Water: Mud Flood (sinks and slows everything)</li>
 *   <li>Fire + Earth: Lava Burst (molten blast)</li>
 *   <li>Wind + Lightning: Thunder Gale (knocks back hard)</li>
 * </ul>
 */
public final class Combos {
    private Combos() {}

    static final int WINDOW_T = 20;
    static final double REACH = 7.0;

    record Release(ServerPlayer caster, Element element, Vec3 at, long tick, ServerLevel level) {}

    private static final Deque<Release> RECENT = new ArrayDeque<>();

    enum Combo {
        FIRE_TORNADO(Element.WIND, Element.FIRE, "fire_tornado", 14f, 4.5f),
        STORM_SURGE(Element.WATER, Element.LIGHTNING, "storm_surge", 12f, 5f),
        MUD_FLOOD(Element.EARTH, Element.WATER, "mud_flood", 7f, 5.5f),
        LAVA_BURST(Element.FIRE, Element.EARTH, "lava_burst", 14f, 4f),
        THUNDER_GALE(Element.WIND, Element.LIGHTNING, "thunder_gale", 10f, 5f);

        final Set<Element> pair;
        final String id;
        final float damage, radius;

        Combo(Element a, Element b, String id, float damage, float radius) {
            this.pair = Set.of(a, b);
            this.id = id;
            this.damage = damage;
            this.radius = radius;
        }

        static Combo of(Element a, Element b) {
            if (a == b) return null;
            for (Combo c : values()) if (c.pair.contains(a) && c.pair.contains(b)) return c;
            return null;
        }
    }

    /** Called when a jutsu's effect goes off. */
    static void released(ServerPlayer p, JutsuDef j, Ctx ctx) {
        if (!j.elemental() || j.isToggle()) return;
        Element el = j.element();
        if (el == null || el == Element.NONE) return;
        ServerLevel sl = p.serverLevel();
        long now = sl.getGameTime();
        Vec3 at = Fx.lookPoint(p, ctx.look(), 28);
        while (!RECENT.isEmpty() && now - RECENT.peekFirst().tick() > WINDOW_T) RECENT.pollFirst();
        Release hit = null;
        Combo combo = null;
        for (Release r : RECENT) {
            if (r.level() != sl || r.at().distanceTo(at) > REACH) continue;
            if (r.caster() == p && r.element() == el) continue;
            Combo c = Combo.of(r.element(), el);
            if (c != null) { hit = r; combo = c; break; }
        }
        if (combo == null) {
            RECENT.addLast(new Release(p, el, at, now, sl));
            if (RECENT.size() > 64) RECENT.pollFirst();
            return;
        }
        RECENT.remove(hit);
        fire(sl, combo, hit.at().add(at).scale(0.5), List.of(hit.caster(), p));
    }

    static void fire(ServerLevel sl, Combo c, Vec3 at, List<ServerPlayer> casters) {
        ServerPlayer by = casters.get(casters.size() - 1);
        for (LivingEntity e : Fx.around(sl, at, c.radius, null)) {
            if (casters.contains(e)) continue;
            if (e instanceof Player pl && casters.stream().anyMatch(cp -> cp.isAlliedTo(pl))) continue;
            Hit.strike(by, null, e, c.damage, List.of(Hit.RAW));
            switch (c) {
                case FIRE_TORNADO -> { e.igniteForSeconds(6); Fx.knock(e, new Vec3(0, 1, 0), 0.9); }
                case STORM_SURGE -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                case MUD_FLOOD -> { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3)); Fx.root(e, 30); }
                case LAVA_BURST -> { e.igniteForSeconds(8); Fx.knock(e, e.position().subtract(at).normalize().add(0, 0.5, 0), 1.0); }
                case THUNDER_GALE -> Fx.knock(e, e.position().subtract(at).multiply(1, 0, 1).normalize().add(0, 0.4, 0), 2.2);
            }
        }
        SpellFx fx = SpellFx.create(sl, "combo_" + c.id, "combo", at);
        fx.setSize(c.radius).setLife(30);
        sl.addFreshEntity(fx);
        sl.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4f, 0.8f);
        Component name = Component.translatable("combo.shinobipath." + c.id).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer p : casters) p.displayClientMessage(Component.translatable("combo.shinobipath.hit", name), true);
    }
}
