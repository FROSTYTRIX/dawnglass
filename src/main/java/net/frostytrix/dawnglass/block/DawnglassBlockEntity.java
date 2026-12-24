package net.frostytrix.dawnglass.block;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Dawn;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.SpawnerGlass;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class DawnglassBlockEntity extends BlockEntity {
    private static final String PLACED_AT = "placed_at";
    private static final String WORKING = "working";
    private static final int DAWN_CHECK_PERIOD = 20;
    private static final int FIRE_CHECK_PERIOD = 20;

    /** Clock time the pane last started waiting for a dawn. Null until its first tick. */
    private Long placedAt;
    private boolean working;

    public DawnglassBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.DAWNGLASS_ENTITY.get(), pos, state);
    }

    /** Null until the first tick after placing. */
    public Long placedAt() {
        return placedAt;
    }

    /** Whether the last pulse did something. This is what a comparator reads. */
    public boolean isWorking() {
        return working;
    }

    void tick(ServerLevel level, BlockPos pos, BlockState state) {
        long now = clockFor(level, state);
        if (placedAt == null) {
            waitFrom(level, now);
        }

        long salt = pos.hashCode();
        GlassClimate climate = state.getValue(DawnglassBlock.CLIMATE);
        if (Pulse.due(level.getGameTime(), salt)) {
            pulse(level, pos, state);
        }
        if (climate == GlassClimate.WET && DawnglassBlock.isAtWork(state)
                && Math.floorMod(level.getGameTime() + salt, FIRE_CHECK_PERIOD) == 0) {
            ClimateEffects.putOutFire(level, pos, state.getValue(DawnglassBlock.FACING));
        }
        if (climate == GlassClimate.CLEAR && Math.floorMod(level.getGameTime() + salt, DAWN_CHECK_PERIOD) == 0) {
            checkForDawn(level, pos, state, now);
        }
    }

    private void pulse(ServerLevel level, BlockPos pos, BlockState state) {
        if (DawnglassBlock.isOpen(state)) {
            return;
        }
        Direction front = state.getValue(DawnglassBlock.FACING);
        GlassClimate climate = state.getValue(DawnglassBlock.CLIMATE);
        boolean changed = DawnglassBlock.isMarked(state) && SpawnerGlass.press(level, pos, front, climate.core());
        // A clear pane can change a spawner back, but it never gives a signal.
        if (climate != GlassClimate.CLEAR) {
            setWorking(changed || ClimateEffects.pulse(level, pos, front, climate.core()));
        }
    }

    /** Where there is no clock, marked panes go by the Overworld's. For older ones time stands still, as it always did. */
    private static long clockFor(ServerLevel level, BlockState state) {
        return hasClock(level) || !DawnglassBlock.isMarked(state) ? level.getDefaultClockTime() : level.getOverworldClockTime();
    }

    private static boolean hasClock(Level level) {
        return level.dimensionType().defaultClock().isPresent();
    }

    private void checkForDawn(ServerLevel level, BlockPos pos, BlockState state, long now) {
        if (now < placedAt) {
            // The clock was turned back.
            waitFrom(level, now);
            return;
        }
        if (!Dawn.passed(placedAt, now)) {
            return;
        }

        waitFrom(level, now);
        if (DawnglassBlock.isOpen(state)) {
            return;
        }
        GlassClimate climate = climateAtDawn(level, pos);
        if (climate != GlassClimate.CLEAR) {
            level.setBlock(pos, state.setValue(DawnglassBlock.CLIMATE, climate), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    /**
     * What a clear pane here would take if dawn came now, or clear if it would learn nothing. Both the dawn
     * and the signs a pane shows use this one rule.
     */
    public static GlassClimate climateAtDawn(Level level, BlockPos pos) {
        boolean openSky = level.canSeeSky(pos);
        // Without a clock of its own a dimension has no dawn for these.
        if (openSky && hasClock(level)) {
            GlassClimate climate = climateOfWeather(level, pos);
            if (climate != GlassClimate.CLEAR) {
                return climate;
            }
        }
        return DawnglassBlock.isMarked(level.getBlockState(pos)) ? climateOfPlace(level, pos, openSky) : GlassClimate.CLEAR;
    }

    private static GlassClimate climateOfWeather(Level level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        Biome.ClimateSettings settings = biome.getModifiedClimateSettings();
        boolean snowsHere = biome.getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.SNOW;
        return GlassClimate.of(Climate.of(snowsHere, settings.hasPrecipitation(), settings.temperature(), settings.downfall()));
    }

    private static GlassClimate climateOfPlace(Level level, BlockPos pos, boolean openSky) {
        Holder<Biome> biome = level.getBiome(pos);
        return GlassClimate.of(Climate.ofPlace(
                level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos),
                biome.is(Biomes.DEEP_DARK), biome.is(BiomeTags.IS_END), biome.is(BiomeTags.IS_OCEAN), openSky));
    }

    /** Saves the chunk without {@link #setChanged}, which would update comparators for nothing. */
    private void waitFrom(ServerLevel level, long now) {
        placedAt = now;
        level.blockEntityChanged(worldPosition);
    }

    private void setWorking(boolean nowWorking) {
        if (working != nowWorking) {
            working = nowWorking;
            // This also updates comparators.
            setChanged();
        }
    }

    /** A pane given another climate in place hasn't pulsed with it yet, and one that opens or closes starts afresh. */
    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        BlockState before = getBlockState();
        if (state.getValue(DawnglassBlock.CLIMATE) != before.getValue(DawnglassBlock.CLIMATE)
                || DawnglassBlock.isAtWork(state) != DawnglassBlock.isAtWork(before)) {
            working = false;
            release();
        }
        super.setBlockState(state);
        hold();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        hold();
    }

    /** Called when the pane goes, and when its chunk unloads. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        release();
    }

    private void hold() {
        if (isStilled() && level instanceof ServerLevel server) {
            StillGlass.hold(server, worldPosition);
        }
    }

    private void release() {
        if (isStilled() && level instanceof ServerLevel server) {
            StillGlass.release(server, worldPosition);
        }
    }

    private boolean isStilled() {
        BlockState state = getBlockState();
        return DawnglassBlock.isAtWork(state) && state.getValue(DawnglassBlock.CLIMATE) == GlassClimate.STILLED;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        placedAt = input.getLong(PLACED_AT).orElse(null);
        working = input.getBooleanOr(WORKING, false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (placedAt != null) {
            output.putLong(PLACED_AT, placedAt);
        }
        output.putBoolean(WORKING, working);
    }

    /** A pane copied with its data in creative starts afresh. */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(PLACED_AT);
        output.discard(WORKING);
    }
}
