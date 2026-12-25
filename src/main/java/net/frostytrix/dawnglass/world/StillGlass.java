package net.frostytrix.dawnglass.world;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Cell;
import net.frostytrix.dawnglass.core.Reach;
import net.frostytrix.dawnglass.core.Side;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CoralBlock;
import net.minecraft.world.level.block.CoralFanBlock;
import net.minecraft.world.level.block.CoralPlantBlock;
import net.minecraft.world.level.block.CoralWallFanBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Still glass: blocks a stilled pane reaches get no random tick, sand stays up and coral stays alive. Every random tick in
 * the game asks {@link #holds}, so this remembers where the loaded still panes are, and nothing about the blocks they hold: walls move, and the climate's
 * way through a room is only true at the moment it is asked. Server thread only.
 */
@EventBusSubscriber(modid = Dawnglass.MOD_ID)
public final class StillGlass {
    /**
     * For each level, the panes to ask about in each chunk section: every section a pane's reach could touch lists it. A
     * level without still glass has no entry, so in most worlds this is empty.
     */
    private static final Map<ServerLevel, Long2ObjectMap<Set<BlockPos>>> PANES = new IdentityHashMap<>();

    private StillGlass() {
    }

    /** A still pane was loaded, or a pane became one. Saying it twice is harmless. */
    public static void hold(ServerLevel level, BlockPos pane) {
        BlockPos pos = pane.immutable();
        Long2ObjectMap<Set<BlockPos>> sections = PANES.computeIfAbsent(level, key -> new Long2ObjectOpenHashMap<>());
        sectionsAround(pos).forEach(section -> sections.computeIfAbsent(section, key -> new HashSet<>()).add(pos));
    }

    /** A pane was removed or unloaded. Harmless for a pane that was never held. */
    public static void release(ServerLevel level, BlockPos pane) {
        Long2ObjectMap<Set<BlockPos>> sections = PANES.get(level);
        if (sections == null) {
            return;
        }
        for (long section : sectionsAround(pane)) {
            Set<BlockPos> panes = sections.get(section);
            if (panes != null && panes.remove(pane) && panes.isEmpty()) {
                sections.remove(section);
            }
        }
        if (sections.isEmpty()) {
            PANES.remove(level);
        }
    }

    /** Whether a still pane reaches this block right now. The cheapest questions come first. Never loads a chunk. */
    public static boolean holds(ServerLevel level, BlockPos target) {
        if (PANES.isEmpty()) {
            return false;
        }
        Long2ObjectMap<Set<BlockPos>> sections = PANES.get(level);
        if (sections == null) {
            return false;
        }
        Set<BlockPos> panes = sections.get(SectionPos.asLong(target));
        if (panes == null) {
            return false;
        }
        for (BlockPos pane : panes) {
            if (reaches(level, pane, target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether still glass also stops the ticks this block schedules for itself: sand, gravel, concrete powder, anvils and the
     * dragon egg fall in theirs, and living coral dies in its own. Everything else, redstone above all, keeps them.
     */
    public static boolean stopsScheduledTicksOf(Block block) {
        return block instanceof FallingBlock
                || block instanceof CoralBlock
                || block instanceof CoralPlantBlock
                || block instanceof CoralFanBlock
                || block instanceof CoralWallFanBlock;
    }

    private static boolean reaches(ServerLevel level, BlockPos pane, BlockPos target) {
        BlockState state = ClimateEffects.stateAt(level, pane);
        if (state == null || !DawnglassBlock.isAtWork(state) || state.getValue(DawnglassBlock.CLIMATE) != GlassClimate.STILLED) {
            return false;
        }
        Direction front = state.getValue(DawnglassBlock.FACING);
        return Reach.inCube(cell(pane), Side.valueOf(front.name()), cell(target))
                && ClimateEffects.touched(level, pane, front).stream().anyMatch(block -> block.pos().equals(target));
    }

    private static Cell cell(BlockPos pos) {
        return new Cell(pos.getX(), pos.getY(), pos.getZ());
    }

    /** Whichever way the pane faces, so that turning it changes nothing here. */
    private static Set<Long> sectionsAround(BlockPos pane) {
        Set<Long> sections = new HashSet<>();
        for (int x = -Reach.SIZE; x <= Reach.SIZE; x += Reach.SIZE) {
            for (int y = -Reach.SIZE; y <= Reach.SIZE; y += Reach.SIZE) {
                for (int z = -Reach.SIZE; z <= Reach.SIZE; z += Reach.SIZE) {
                    sections.add(SectionPos.asLong(pane.offset(x, y, z)));
                }
            }
        }
        return sections;
    }

    /** Its panes are gone with it, and keeping the level would keep the whole world in memory. */
    @SubscribeEvent
    static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PANES.remove(level);
        }
    }
}
