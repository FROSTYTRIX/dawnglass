package net.frostytrix.dawnglass.world;

import java.util.HashSet;
import java.util.Set;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * No monster spawns naturally near a hushed pane, whatever the walls and the way it faces. It also quiets what it reaches, which
 * only the client hears: see {@code HushedSound}.
 */
@EventBusSubscriber(modid = Dawnglass.MOD_ID)
public final class HushGlass {
    /** How far a hushed pane works, on each axis. */
    public static final int RANGE = 16;

    private HushGlass() {
    }

    @SubscribeEvent
    static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == EntitySpawnReason.NATURAL
                && event.getEntity().getType().getCategory() == MobCategory.MONSTER
                && isHushed(event.getLevel().getLevel(), event.getEntity().blockPosition())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    /** Whether a hushed pane, in a loaded chunk, is near enough to this place. Never loads a chunk. */
    private static boolean isHushed(ServerLevel level, BlockPos pos) {
        int lastX = SectionPos.blockToSectionCoord(pos.getX() + RANGE);
        int lastZ = SectionPos.blockToSectionCoord(pos.getZ() + RANGE);
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - RANGE); x <= lastX; x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - RANGE); z <= lastZ; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null && holdsHushedPaneNear(chunk, pos)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean holdsHushedPaneNear(LevelChunk chunk, BlockPos pos) {
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity instanceof DawnglassBlockEntity && isInRange(entity.getBlockPos(), pos)
                    && isHushing(chunk.getBlockState(entity.getBlockPos()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isHushing(BlockState state) {
        return DawnglassBlock.isAtWork(state) && state.getValue(DawnglassBlock.CLIMATE) == GlassClimate.HUSHED;
    }

    /** Every block reached by the hushed panes that stand in this chunk. Some of the blocks may be in the chunks beside it. */
    public static Set<BlockPos> quietBlocks(LevelChunk chunk) {
        Set<BlockPos> quiet = new HashSet<>();
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity instanceof DawnglassBlockEntity) {
                BlockState state = chunk.getBlockState(entity.getBlockPos());
                if (isHushing(state)) {
                    quiet.addAll(ClimateEffects.reachOf(chunk.getLevel(), entity.getBlockPos(), state.getValue(DawnglassBlock.FACING)));
                }
            }
        }
        return quiet;
    }

    private static boolean isInRange(BlockPos pane, BlockPos pos) {
        return Math.abs(pane.getX() - pos.getX()) <= RANGE
                && Math.abs(pane.getY() - pos.getY()) <= RANGE
                && Math.abs(pane.getZ() - pos.getZ()) <= RANGE;
    }
}
