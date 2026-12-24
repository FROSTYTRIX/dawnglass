package net.frostytrix.dawnglass.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge has no event for a block's random tick, and still glass has to refuse it. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    /**
     * Only the block's tick: the fluid's own, on the lines after it, goes on. Lava also ticks as a block, and that is still
     * the fluid at work.
     */
    @WrapWithCondition(
            method = "tickChunk",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;randomTick("
                    + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private boolean dawnglass$unlessHeldStill(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        return state.getBlock() instanceof LiquidBlock || !StillGlass.holds(level, pos);
    }
}
