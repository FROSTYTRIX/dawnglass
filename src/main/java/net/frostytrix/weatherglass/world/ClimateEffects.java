package net.frostytrix.weatherglass.world;

import net.frostytrix.weatherglass.core.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

public final class ClimateEffects {
    private ClimateEffects() {
    }

    /** Changes at most one block in front of the pane. Returns whether anything changed. */
    public static boolean pulse(ServerLevel level, BlockPos pane, Direction front, Climate climate) {
        return false;
    }
}
