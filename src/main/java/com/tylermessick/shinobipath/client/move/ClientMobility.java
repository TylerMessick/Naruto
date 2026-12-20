package com.tylermessick.shinobipath.client.move;

import com.tylermessick.shinobipath.ShinobiPath;
import com.tylermessick.shinobipath.client.ClientNet;
import com.tylermessick.shinobipath.client.input.Keys;
import com.tylermessick.shinobipath.core.ModAttachments;
import com.tylermessick.shinobipath.core.ShinobiData;
import com.tylermessick.shinobipath.move.Mobility;
import com.tylermessick.shinobipath.net.C2SAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Tree and wall walking and water walking (GDD: Chakra control movement) as client physics for the local player:
 * pressing forward into a wall climbs it, standing over water or lava keeps the feet on its surface (sneak to sink).
 * The server is told when each starts and stops, and drains the chakra for it.
 */
@EventBusSubscriber(modid = ShinobiPath.MOD_ID, value = Dist.CLIENT)
public final class ClientMobility {
    private ClientMobility() {}

    private static boolean wall, water;
    public static boolean forceWall;

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Pre e) {
        if (!(e.getEntity() instanceof LocalPlayer pl)) return;
        Minecraft mc = Minecraft.getInstance();
        ShinobiData d = pl.getData(ModAttachments.SHINOBI);
        long now = pl.level().getGameTime();
        boolean able = !d.exhausted(now) && d.chakra > 0.5f && !pl.isSpectator() && !pl.getAbilities().flying && ClientNet.maxChakra > 0;

        boolean wantWall = able && Mobility.canWallWalk(d) && pl.horizontalCollision && !pl.isShiftKeyDown()
                && (pl.input.forwardImpulse > 0.1f || forceWall);
        if (wantWall) {
            Vec3 v = pl.getDeltaMovement();
            double climb = 0.26 + Math.min(0.12, d.eff(com.tylermessick.shinobipath.core.Stat.SPEED) * 0.0012);
            pl.setDeltaMovement(v.x, Math.max(v.y, climb), v.z);
            pl.fallDistance = 0;
            if (pl.tickCount % 3 == 0) {
                com.tylermessick.shinobipath.client.fx.ClientFx.cubes(pl.getX(), pl.getY() + 0.1, pl.getZ(), 0x8ADFFF, 0.05f);
            }
        }
        if (wantWall != wall) {
            wall = wantWall;
            Keys.send(C2SAction.of("tree_walk", "", wall ? 1 : 0));
        }

        boolean wantWater = false;
        if (able && Mobility.canWaterWalk(d) && !pl.isShiftKeyDown()) {
            BlockPos at = BlockPos.containing(pl.getX(), pl.getY() + 0.05, pl.getZ());
            for (BlockPos p : new BlockPos[]{at, at.below()}) {
                FluidState fs = pl.level().getFluidState(p);
                if (fs.isEmpty() || !pl.level().getFluidState(p.above()).isEmpty()) continue;
                double surface = p.getY() + fs.getHeight(pl.level(), p);
                double dy = pl.getY() - surface;
                if (dy < 0.35 && dy > -0.9) {
                    wantWater = true;
                    Vec3 v = pl.getDeltaMovement();
                    if (pl.getY() < surface) pl.setPos(pl.getX(), surface, pl.getZ());
                    if (v.y < 0) pl.setDeltaMovement(v.x, 0, v.z);
                    pl.setOnGround(true);
                    pl.fallDistance = 0;
                    if (mc.options.keyJump.isDown()) pl.setDeltaMovement(pl.getDeltaMovement().x, 0.42, pl.getDeltaMovement().z);
                    if (pl.tickCount % 4 == 0 && pl.getDeltaMovement().horizontalDistanceSqr() > 0.002) {
                        com.tylermessick.shinobipath.client.fx.ClientFx.cubes(pl.getX(), surface + 0.02, pl.getZ(), 0x6AB8FF, 0.06f);
                    }
                    break;
                }
            }
        }
        if (wantWater != water) {
            water = wantWater;
            Keys.send(C2SAction.of("water_walk", "", water ? 1 : 0));
        }
    }

    public static boolean wallWalking() {
        return wall;
    }

    public static boolean waterWalking() {
        return water;
    }
}
