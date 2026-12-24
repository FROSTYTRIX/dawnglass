package net.frostytrix.dawnglass.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForgeMod;

/** The ocean's breath: a conduit's gift, for one work site. */
public final class TideGlass {
    /** On each axis, in blocks, whichever way the pane faces. */
    public static final int RANGE = 16;
    /** What a conduit gives: 13 seconds, so it outlasts several pulses. */
    private static final int DURATION = 260;

    private TideGlass() {
    }

    static void pulse(ServerLevel level, BlockPos pane) {
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pane).inflate(RANGE))) {
            if (!player.isSpectator() && isNear(pane, player.blockPosition()) && isUnderWater(player)) {
                player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, DURATION, 0, true, true));
            }
        }
    }

    /** The box above also catches players who only lean into it. */
    private static boolean isNear(BlockPos pane, BlockPos player) {
        return Math.abs(player.getX() - pane.getX()) <= RANGE
                && Math.abs(player.getY() - pane.getY()) <= RANGE
                && Math.abs(player.getZ() - pane.getZ()) <= RANGE;
    }

    private static boolean isUnderWater(Player player) {
        return player.isEyeInFluid(NeoForgeMod.WATER_TYPE.value());
    }
}
