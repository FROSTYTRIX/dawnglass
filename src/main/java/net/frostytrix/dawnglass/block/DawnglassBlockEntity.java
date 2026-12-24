package net.frostytrix.dawnglass.block;

import java.util.Objects;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Dawn;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.core.Rings;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.MorningWind;
import net.frostytrix.dawnglass.world.SpawnerGlass;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
import org.jspecify.annotations.Nullable;

public class DawnglassBlockEntity extends BlockEntity {
    private static final String PLACED_AT = "placed_at";
    private static final String WORKING = "working";
    private static final String SAW_DAWN = "saw_dawn";
    private static final String SEEKING_WIND = "seeking_wind";
    private static final String WIND_X = "wind_x";
    private static final String WIND_Z = "wind_z";
    private static final int DAWN_CHECK_PERIOD = 20;
    private static final int FIRE_CHECK_PERIOD = 20;

    /** Clock time the pane last started waiting for a dawn. Null until its first tick. */
    private Long placedAt;
    private boolean working;
    /** Whether a dawn has come while the pane was here and closed. Only the first one can raise the morning wind. */
    private boolean sawDawn;
    private boolean seekingWind;
    /** From the pane to the nearest place with a climate, on the morning it is shown. The client knows it too. */
    private Rings.@Nullable Offset wind;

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

    /** Whether {@link MorningWind} is still looking for a place for this pane. */
    public boolean isSeekingWind() {
        return seekingWind;
    }

    /** Where this morning's mist drifts, or null if there is none. */
    public Rings.@Nullable Offset wind() {
        return wind;
    }

    /** The end of a search: null if there is no place with a climate in range. */
    public void windFound(Rings.@Nullable Offset found) {
        seekingWind = false;
        showWind(found);
    }

    void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (placedAt == null) {
            waitFrom(level, clockFor(level, state));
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
            checkForDawn(level, pos, state, clockFor(level, state));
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

    /**
     * Marked panes go by the Overworld's mornings in the Nether, which has no clock, and in the End, whose clock no sleeper
     * moves. Older panes keep to their own dimension's clock, or stand still without one, as they always did.
     */
    private static long clockFor(ServerLevel level, BlockState state) {
        boolean borrows = DawnglassBlock.isMarked(state) && (!hasClock(level) || level.dimension() == Level.END);
        return borrows ? level.getOverworldClockTime() : level.getDefaultClockTime();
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
        stopWind(level);
        if (DawnglassBlock.isOpen(state)) {
            return;
        }
        boolean firstDawn = !sawDawn;
        sawDawn = true;
        GlassClimate climate = climateAtDawn(level, pos);
        if (climate != GlassClimate.CLEAR) {
            level.setBlock(pos, state.setValue(DawnglassBlock.CLIMATE, climate), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else if (firstDawn && DawnglassBlock.isMarked(state) && hasClock(level) && level.canSeeSky(pos)) {
            seekingWind = true;
            MorningWind.seek(level, pos);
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
            GlassClimate climate = climateOfWeather(level.getBiome(pos).value(), pos, level.getSeaLevel());
            if (climate != GlassClimate.CLEAR) {
                return climate;
            }
        }
        return DawnglassBlock.isMarked(level.getBlockState(pos)) ? climateOfPlace(level, pos, openSky) : GlassClimate.CLEAR;
    }

    /** The climate this biome's weather gives at this position, whatever the sky and the clock. */
    public static GlassClimate climateOfWeather(Biome biome, BlockPos pos, int seaLevel) {
        Biome.ClimateSettings settings = biome.getModifiedClimateSettings();
        boolean snowsHere = biome.getPrecipitationAt(pos, seaLevel) == Biome.Precipitation.SNOW;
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

    private void stopWind(ServerLevel level) {
        seekingWind = false;
        MorningWind.forget(level, worldPosition);
        showWind(null);
    }

    private void showWind(Rings.@Nullable Offset now) {
        if (!Objects.equals(wind, now) && level instanceof ServerLevel server) {
            wind = now;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    private void setWorking(boolean nowWorking) {
        if (working != nowWorking) {
            working = nowWorking;
            // This also updates comparators.
            setChanged();
        }
    }

    /** After a new climate, a turn, or opening or closing, the pane hasn't pulsed yet, so the last pulse no longer counts. */
    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        BlockState before = getBlockState();
        if (state.getValue(DawnglassBlock.CLIMATE) != before.getValue(DawnglassBlock.CLIMATE)
                || state.getValue(DawnglassBlock.FACING) != before.getValue(DawnglassBlock.FACING)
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
        if (seekingWind && level instanceof ServerLevel server) {
            // The search was cut short when the chunk unloaded.
            MorningWind.seek(server, worldPosition);
        }
    }

    /** Called when the pane goes, and when its chunk unloads. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        release();
        if (level instanceof ServerLevel server) {
            MorningWind.forget(server, worldPosition);
        }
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
        sawDawn = input.getBooleanOr(SAW_DAWN, false);
        seekingWind = input.getBooleanOr(SEEKING_WIND, false);
        int x = input.getIntOr(WIND_X, 0);
        int z = input.getIntOr(WIND_Z, 0);
        wind = x == 0 && z == 0 ? null : new Rings.Offset(x, z);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (placedAt != null) {
            output.putLong(PLACED_AT, placedAt);
        }
        output.putBoolean(WORKING, working);
        output.putBoolean(SAW_DAWN, sawDawn);
        output.putBoolean(SEEKING_WIND, seekingWind);
        if (wind != null) {
            output.putInt(WIND_X, wind.x());
            output.putInt(WIND_Z, wind.z());
        }
    }

    /** The wind is all the client needs. Zeros say that it has dropped. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt(WIND_X, wind == null ? 0 : wind.x());
        tag.putInt(WIND_Z, wind == null ? 0 : wind.z());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** A pane copied with its data in creative starts afresh. */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(PLACED_AT);
        output.discard(WORKING);
        output.discard(SAW_DAWN);
        output.discard(SEEKING_WIND);
        output.discard(WIND_X);
        output.discard(WIND_Z);
    }
}
