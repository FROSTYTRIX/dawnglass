package net.frostytrix.dawnglass.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.core.Cell;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Reach;
import net.frostytrix.dawnglass.core.Side;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.CopperChestBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/** What a climate does to the blocks in front of a pane. The tables are in DESIGN.md, under Pulse, New in 0.4 and New in 0.5. */
public final class ClimateEffects {
    /** Vanilla freezes water and settles snow only below this block light. */
    private static final int TOO_BRIGHT = 10;
    private static final int DRYING_PARTICLES = 2009;

    /** A loaded block the climate touches, as it was when the pulse began. */
    record Touched(BlockPos pos, BlockState state) {
    }

    private ClimateEffects() {
    }

    /**
     * Changes at most one block in front of the pane, except that salted glass also sets all concrete powder at once.
     * Returns whether a block changed: farmland is watered on top of that, for free, and doesn't count.
     */
    public static boolean pulse(ServerLevel level, BlockPos pane, Direction front, Climate climate) {
        // These change nothing, so there is no need to work out what they reach.
        if (climate == Climate.CLEAR || climate == Climate.HUSHED || climate == Climate.STILLED) {
            return false;
        }
        List<Touched> reach = touched(level, pane, front);
        // Pressing comes last. A pressed block is a full one, so the older rows find nothing else in reach anyway.
        return switch (climate) {
            case COLD -> mix(level, reach, Climate.WET) || freeze(level, reach) || snow(level, reach)
                    || packIce(level, pane, front, Climate.DRY);
            case WET -> {
                waterFarmland(level, reach);
                yield mix(level, reach, Climate.COLD) || fillCauldron(level, reach)
                        || weather(level, pane, front, Climate.DRY) || soak(level, pane.relative(front));
            }
            case DRY -> drySponge(level, reach) || dryMud(level, reach)
                    || weather(level, pane, front, Climate.WET) || packIce(level, pane, front, Climate.COLD);
            case KILNED -> KilnGlass.pulse(level, pane, front, reach);
            case SALTED -> {
                // Both, not one or the other.
                boolean changed = setConcrete(level, reach) | ageCopper(level, reach);
                TideGlass.pulse(level, pane);
                yield changed;
            }
            case CLEAR, HUSHED, STILLED -> false;
        };
    }

    /** Whether a pane of this climate, in a loaded chunk, reaches this block. Never loads a chunk. */
    public static boolean reaches(ServerLevel level, BlockPos target, Climate climate) {
        return climate != Climate.CLEAR && reachedBy(level, List.of(target), climate).contains(target);
    }

    /**
     * Puts out the fire a wet pane reaches, or that touches a block it reaches, and the players burning in its reach. Fire
     * that would burn on in the rain burns on here too.
     */
    public static void putOutFire(ServerLevel level, BlockPos pane, Direction front) {
        Set<BlockPos> reached = new HashSet<>();
        Set<BlockPos> nearby = new LinkedHashSet<>();
        for (Touched block : touched(level, pane, front)) {
            reached.add(block.pos());
            nearby.add(block.pos());
            // The far side of a wall or a roof counts, the air at the edge of the reach doesn't.
            if (!block.state().isAir() && !(block.state().getBlock() instanceof FireBlock)) {
                for (Direction side : Direction.values()) {
                    nearby.add(block.pos().relative(side));
                }
            }
        }

        for (BlockPos pos : nearby) {
            if (rainCouldPutOut(level, pos)) {
                level.removeBlock(pos, false);
                level.levelEvent(LevelEvent.SOUND_EXTINGUISH_FIRE, pos, 0);
            }
        }
        for (ServerPlayer player : level.players()) {
            BlockPos feet = player.blockPosition();
            if (player.isOnFire() && !player.isInLava() && (reached.contains(feet) || reached.contains(feet.above()))) {
                player.clearFire();
                level.playSound(null, feet, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.PLAYERS, 0.7F, 1.6F);
            }
        }
    }

    /** The same questions vanilla's fire asks before rain may put it out. Soul fire is another block. */
    private static boolean rainCouldPutOut(ServerLevel level, BlockPos pos) {
        BlockState state = stateAt(level, pos);
        BlockPos below = pos.below();
        return state != null
                && state.getBlock() instanceof FireBlock
                && level.canSpreadFireAround(pos)
                && !level.getBlockState(below).isFireSource(level, below, Direction.UP);
    }

    // Mixed: cold and wet

    private static boolean mix(ServerLevel level, List<Touched> reach, Climate other) {
        List<Touched> cauldrons = reach.stream().filter(block -> canTakeSnow(block.state())).toList();
        if (cauldrons.isEmpty()) {
            return false;
        }
        Set<BlockPos> shared = reachedBy(level, cauldrons.stream().map(Touched::pos).toList(), other);
        cauldrons = cauldrons.stream().filter(block -> shared.contains(block.pos())).toList();

        Touched water = first(cauldrons, block -> block.state().is(Blocks.WATER_CAULDRON));
        if (water != null) {
            setCauldron(level, water.pos(), Blocks.POWDER_SNOW_CAULDRON, water.state().getValue(LayeredCauldronBlock.LEVEL));
            return true;
        }
        return !cauldrons.isEmpty() && addLevel(level, cauldrons.getFirst(), Blocks.POWDER_SNOW_CAULDRON);
    }

    private static boolean canTakeSnow(BlockState state) {
        return state.is(Blocks.WATER_CAULDRON) || canTakeLevel(state, Blocks.POWDER_SNOW_CAULDRON);
    }

    // Cold

    private static boolean freeze(ServerLevel level, List<Touched> reach) {
        Touched water = first(reach, block -> block.state().getBlock() instanceof LiquidBlock
                && block.state().getFluidState().is(Fluids.WATER)
                && isAir(stateAt(level, block.pos().above()))
                && isDark(level, block.pos()));
        return water != null && level.setBlockAndUpdate(water.pos(), Blocks.ICE.defaultBlockState());
    }

    private static boolean snow(ServerLevel level, List<Touched> reach) {
        BlockState layer = Blocks.SNOW.defaultBlockState();
        Touched air = first(reach, block -> block.state().isAir()
                && !level.isOutsideBuildHeight(block.pos())
                && layer.canSurvive(level, block.pos())
                && isDark(level, block.pos()));
        return air != null && level.setBlockAndUpdate(air.pos(), layer);
    }

    private static boolean isAir(@Nullable BlockState state) {
        return state != null && state.isAir();
    }

    private static boolean isDark(ServerLevel level, BlockPos pos) {
        return level.getBrightness(LightLayer.BLOCK, pos) < TOO_BRIGHT;
    }

    // Wet

    private static void waterFarmland(ServerLevel level, List<Touched> reach) {
        for (Touched block : reach) {
            BlockState state = block.state();
            if (state.getBlock() instanceof FarmlandBlock && state.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                level.setBlock(block.pos(), state.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    private static boolean fillCauldron(ServerLevel level, List<Touched> reach) {
        Touched cauldron = first(reach, block -> canTakeLevel(block.state(), Blocks.WATER_CAULDRON));
        return cauldron != null && addLevel(level, cauldron, Blocks.WATER_CAULDRON);
    }

    /** Dirt right in front of the pane, as with a water bottle. */
    private static boolean soak(ServerLevel level, BlockPos pos) {
        BlockState state = stateAt(level, pos);
        if (state == null || !state.is(BlockTags.CONVERTIBLE_TO_MUD)) {
            return false;
        }
        level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 5, 0.25, 0, 0.25, 1);
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.0F, 1.0F);
        change(level, pos, Blocks.MUD.defaultBlockState());
        return true;
    }

    // Dry

    private static boolean drySponge(ServerLevel level, List<Touched> reach) {
        Touched sponge = first(reach, block -> block.state().is(Blocks.WET_SPONGE) && !touchesWater(level, block.pos()));
        if (sponge == null) {
            return false;
        }
        level.setBlockAndUpdate(sponge.pos(), Blocks.SPONGE.defaultBlockState());
        level.levelEvent(DRYING_PARTICLES, sponge.pos(), 0);
        level.playSound(null, sponge.pos(), SoundEvents.WET_SPONGE_DRIES, SoundSource.BLOCKS, 1.0F, 0.75F);
        return true;
    }

    /** A side in an unloaded chunk counts as water, so the sponge waits until it can be checked. */
    private static boolean touchesWater(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState state = stateAt(level, pos.relative(side));
            if (state == null || state.getFluidState().is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    private static boolean dryMud(ServerLevel level, List<Touched> reach) {
        Touched mud = first(reach, block -> block.state().is(Blocks.MUD));
        if (mud == null) {
            return false;
        }
        // Clay is taller than mud: lift whoever stands on it, or they sink in.
        BlockState clay = Block.pushEntitiesUp(mud.state(), Blocks.CLAY.defaultBlockState(), level, mud.pos());
        change(level, mud.pos(), clay);
        return true;
    }

    // Salted

    private static boolean setConcrete(ServerLevel level, List<Touched> reach) {
        boolean changed = false;
        for (Touched block : reach) {
            if (block.state().getBlock() instanceof ConcretePowderBlock powder) {
                change(level, block.pos(), powder.concrete.defaultBlockState());
                changed = true;
            }
        }
        return changed;
    }

    private static boolean ageCopper(ServerLevel level, List<Touched> reach) {
        // The least aged first, so a roof turns evenly. Among equals, min keeps the nearest.
        Touched copper = reach.stream()
                .filter(block -> canAge(level, block))
                .min(Comparator.comparingInt(block -> stagesPassed(block.state().getBlock())))
                .orElse(null);
        if (copper == null) {
            return false;
        }
        // The other half of a door or a double chest follows by itself: vanilla copies the block across.
        WeatheringCopper.getNext(copper.state().getBlock())
                .ifPresent(next -> change(level, copper.pos(), next.withPropertiesOf(copper.state())));
        return true;
    }

    /** Waxed and fully aged copper have no next stage. A bulb would give less light at each one. */
    private static boolean canAge(ServerLevel level, Touched block) {
        BlockState state = block.state();
        if (WeatheringCopper.getNext(state.getBlock()).isEmpty() || state.getBlock() instanceof CopperBulbBlock) {
            return false;
        }
        if (state.getBlock() instanceof CopperChestBlock) {
            return isClosedChest(level, block.pos()) && (state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                    || isClosedChest(level, ChestBlock.getConnectedBlockPos(block.pos(), state)));
        }
        // Statues, and whatever other mods keep data in.
        return !state.hasBlockEntity();
    }

    /** False for a half in an unloaded chunk, so the chest waits for it. */
    private static boolean isClosedChest(ServerLevel level, BlockPos pos) {
        return stateAt(level, pos) != null
                && level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                && chest.getEntitiesWithContainerOpen().isEmpty();
    }

    private static int stagesPassed(Block copper) {
        int stages = 0;
        Optional<Block> before = WeatheringCopper.getPrevious(copper);
        while (before.isPresent()) {
            stages++;
            before = WeatheringCopper.getPrevious(before.get());
        }
        return stages;
    }

    // Pressed: two panes on the same block

    private static boolean weather(ServerLevel level, BlockPos pane, Direction front, Climate other) {
        BlockPos pos = pane.relative(front);
        BlockState state = stateAt(level, pos);
        if (state == null) {
            return false;
        }
        Block result = state.is(Blocks.COBBLESTONE) ? Blocks.GRAVEL : state.is(Blocks.GRAVEL) ? Blocks.SAND : null;
        return result != null && press(level, pane, front, other, result);
    }

    private static boolean packIce(ServerLevel level, BlockPos pane, Direction front, Climate other) {
        BlockState state = stateAt(level, pane.relative(front));
        return state != null && state.is(Blocks.ICE) && press(level, pane, front, other, Blocks.PACKED_ICE);
    }

    /** Changes the block right in front of this pane if a pane of the other climate is pressed on it too. */
    private static boolean press(ServerLevel level, BlockPos pane, Direction front, Climate other, Block result) {
        BlockPos pos = pane.relative(front);
        if (!isPressedBy(level, pos, other)) {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
        change(level, pos, result.defaultBlockState());
        return true;
    }

    private static boolean isPressedBy(ServerLevel level, BlockPos pos, Climate climate) {
        for (Direction side : Direction.values()) {
            BlockState pane = stateAt(level, pos.relative(side));
            if (pane != null
                    && DawnglassBlock.isAtWork(pane)
                    && pane.getValue(DawnglassBlock.CLIMATE).core() == climate
                    && pane.getValue(DawnglassBlock.FACING) == side.getOpposite()) {
                return true;
            }
        }
        return false;
    }

    // Cauldrons

    private static boolean canTakeLevel(BlockState state, Block filled) {
        return state.is(Blocks.CAULDRON)
                || state.is(filled) && state.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL;
    }

    private static boolean addLevel(ServerLevel level, Touched cauldron, Block filled) {
        int before = cauldron.state().is(filled) ? cauldron.state().getValue(LayeredCauldronBlock.LEVEL) : 0;
        setCauldron(level, cauldron.pos(), filled, before + 1);
        return true;
    }

    private static void setCauldron(ServerLevel level, BlockPos pos, Block filled, int fill) {
        change(level, pos, filled.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, fill));
    }

    static void change(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
    }

    // Reach

    /** The places a pane reaches in loaded chunks, nearest first. The client may ask too. */
    public static List<BlockPos> reachOf(Level level, BlockPos pane, Direction front) {
        return touched(level, pane, front).stream().map(Touched::pos).toList();
    }

    /** The loaded blocks a pane touches, nearest first. */
    static List<Touched> touched(Level level, BlockPos pane, Direction front) {
        List<Cell> cells = Reach.of(new Cell(pane.getX(), pane.getY(), pane.getZ()), Side.valueOf(front.name()),
                cell -> isFull(level, toPos(cell)));
        List<Touched> blocks = new ArrayList<>(cells.size());
        for (Cell cell : cells) {
            BlockPos pos = toPos(cell);
            BlockState state = stateAt(level, pos);
            if (state != null) {
                blocks.add(new Touched(pos, state));
            }
        }
        return blocks;
    }

    /** Everything touched by the panes of this climate that are close enough to touch one of the targets. */
    private static Set<BlockPos> reachedBy(ServerLevel level, List<BlockPos> targets, Climate climate) {
        Set<LevelChunk> chunks = new HashSet<>();
        for (BlockPos pos : targets) {
            for (int x = chunkOf(pos.getX() - Reach.SIZE); x <= chunkOf(pos.getX() + Reach.SIZE); x++) {
                for (int z = chunkOf(pos.getZ() - Reach.SIZE); z <= chunkOf(pos.getZ() + Reach.SIZE); z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk != null) {
                        chunks.add(chunk);
                    }
                }
            }
        }

        Set<BlockPos> reached = new HashSet<>();
        for (LevelChunk chunk : chunks) {
            for (BlockEntity entity : chunk.getBlockEntities().values()) {
                if (!(entity instanceof DawnglassBlockEntity)) {
                    continue;
                }
                BlockPos pane = entity.getBlockPos();
                BlockState state = chunk.getBlockState(pane);
                if (DawnglassBlock.isAtWork(state)
                        && state.getValue(DawnglassBlock.CLIMATE).core() == climate
                        && targets.stream().anyMatch(target -> near(pane, target))) {
                    touched(level, pane, state.getValue(DawnglassBlock.FACING)).forEach(block -> reached.add(block.pos()));
                }
            }
        }
        return reached;
    }

    private static boolean near(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= Reach.SIZE
                && Math.abs(a.getY() - b.getY()) <= Reach.SIZE
                && Math.abs(a.getZ() - b.getZ()) <= Reach.SIZE;
    }

    private static boolean isFull(Level level, BlockPos pos) {
        BlockState state = stateAt(level, pos);
        return state == null
                || state.getBlock() instanceof FarmlandBlock
                || state.is(Blocks.MUD)
                || state.isCollisionShapeFullBlock(level, pos);
    }

    /** The block here, or null if its chunk isn't loaded. Never loads one. */
    static @Nullable BlockState stateAt(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkOf(pos.getX()), chunkOf(pos.getZ()));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    private static @Nullable Touched first(List<Touched> reach, Predicate<Touched> applies) {
        for (Touched block : reach) {
            if (applies.test(block)) {
                return block;
            }
        }
        return null;
    }

    private static BlockPos toPos(Cell cell) {
        return new BlockPos(cell.x(), cell.y(), cell.z());
    }

    private static int chunkOf(int blockCoordinate) {
        return SectionPos.blockToSectionCoord(blockCoordinate);
    }
}
