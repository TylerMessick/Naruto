package com.tylermessick.shinobipath.client.cast;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.cinematic.CinematicDirector;
import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.move.Jutsus;
import com.tylermessick.shinobipath.net.C2SCastRequest;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Jutsu keys (GDD: Casting). In Ninja Mode the hotbar keys 1 to 0 cast the jutsu in each slot instead of picking an
 * item, and Z X C cast the Rare bar. Every press is sent at once (charges then grow until release); every release is
 * sent so charges fire, channels stop and placed jutsu confirm.
 */
public final class CastKeys {
    private CastKeys() {}

    private static final Map<String, Boolean> DOWN = new HashMap<>();
    private static final Set<String> FORCED = new HashSet<>();

    public static void force(String slot, boolean down) {
        if (down) FORCED.add(slot);
        else FORCED.remove(slot);
    }

    static KeyMapping keyFor(Minecraft mc, String slot) {
        int i = Jutsus.SLOTS.indexOf(slot);
        if (i >= 0) return i < mc.options.keyHotbarSlots.length ? mc.options.keyHotbarSlots[i] : Keys.SLOT_10;
        return Keys.RARE.get(Jutsus.RARE_SLOTS.indexOf(slot));
    }

    @EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
    static final class GameBus {
        /** Before vanilla reads the hotbar keys: in Ninja Mode their clicks are ours, so the selected item never moves. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        static void onPre(ClientTickEvent.Pre e) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer pl = mc.player;
            if (pl == null || !pl.getData(ModAttachments.SHINOBI).ninjaMode) return;
            for (KeyMapping k : mc.options.keyHotbarSlots) while (k.consumeClick()) { /* swallowed */ }
        }

        @SubscribeEvent
        static void onTick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer pl = mc.player;
            if (pl == null || mc.getConnection() == null) {
                DOWN.clear();
                return;
            }
            ShinobiData d = pl.getData(ModAttachments.SHINOBI);
            boolean usable = mc.screen == null && !CinematicDirector.locked() && d.ninjaMode;
            for (String slot : Jutsus.SLOTS) poll(mc, pl, slot, usable);
            for (String slot : Jutsus.RARE_SLOTS) poll(mc, pl, slot, usable);
        }
    }

    static void poll(Minecraft mc, LocalPlayer pl, String slot, boolean usable) {
        boolean down = usable && (keyFor(mc, slot).isDown() || FORCED.contains(slot));
        boolean was = DOWN.getOrDefault(slot, false);
        if (down && !was) send(pl, slot, C2SCastRequest.PRESS);
        else if (!down && was) send(pl, slot, C2SCastRequest.RELEASE);
        DOWN.put(slot, down);
    }

    public static void send(LocalPlayer pl, String slot, int phase) {
        Vec3 look = com.tylermessick.shinobipath.client.compat.ShoulderAim.look(pl);
        int target = phase == C2SCastRequest.PRESS ? pickTarget(pl, look, 48) : -1;
        PacketDistributor.sendToServer(new C2SCastRequest(slot, phase, (float) look.x, (float) look.y, (float) look.z, target));
    }

    public static int pickTarget(LocalPlayer pl, Vec3 look, double range) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.crosshairPickEntity instanceof LivingEntity le && le.isAlive()) return le.getId();
        Vec3 from = pl.getEyePosition();
        Vec3 to = from.add(look.scale(range));
        HitResult block = pl.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pl));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        AABB box = pl.getBoundingBox().expandTowards(look.scale(range)).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(pl, from, to, box,
                (Entity x) -> x instanceof LivingEntity && x.isAlive() && !x.isSpectator() && x != pl, range * range);
        return hit != null ? hit.getEntity().getId() : -1;
    }
}
