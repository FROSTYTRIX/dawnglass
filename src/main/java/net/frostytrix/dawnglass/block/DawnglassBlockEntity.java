package net.frostytrix.dawnglass.block;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Dawn;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class DawnglassBlockEntity extends BlockEntity {
    private static final String PLACED_AT = "placed_at";
    private static final String WORKING = "working";
    private static final int DAWN_CHECK_PERIOD = 20;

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

    /** Whether the last pulse changed a block. This is what a comparator reads. */
    public boolean isWorking() {
        return working;
    }

    void tick(ServerLevel level, BlockPos pos, BlockState state) {
        long now = level.getDefaultClockTime();
        if (placedAt == null) {
            waitFrom(level, now);
        }

        long salt = pos.hashCode();
        GlassClimate climate = state.getValue(DawnglassBlock.CLIMATE);
        if (climate != GlassClimate.CLEAR) {
            if (Pulse.due(level.getGameTime(), salt)) {
                setWorking(ClimateEffects.pulse(level, pos, state.getValue(DawnglassBlock.FACING), climate.core()));
            }
        } else if (Math.floorMod(level.getGameTime() + salt, DAWN_CHECK_PERIOD) == 0) {
            checkForDawn(level, pos, state, now);
        }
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
        GlassClimate climate = climateAtDawn(level, pos);
        if (climate != GlassClimate.CLEAR) {
            level.setBlock(pos, state.setValue(DawnglassBlock.CLIMATE, climate), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    /**
     * What a clear pane here would take if dawn came now, or clear if it would learn nothing. Both the
     * dawn and the signs a pane shows use this one rule.
     */
    public static GlassClimate climateAtDawn(Level level, BlockPos pos) {
        // Without a clock no dawn ever comes.
        if (level.dimensionType().defaultClock().isEmpty() || !level.canSeeSky(pos)) {
            return GlassClimate.CLEAR;
        }
        Biome biome = level.getBiome(pos).value();
        Biome.ClimateSettings settings = biome.getModifiedClimateSettings();
        boolean snowsHere = biome.getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.SNOW;
        return GlassClimate.of(Climate.of(snowsHere, settings.hasPrecipitation(), settings.temperature(), settings.downfall()));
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

    /** A pane given another climate in place hasn't pulsed with it yet. */
    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        if (state.getValue(DawnglassBlock.CLIMATE) != getBlockState().getValue(DawnglassBlock.CLIMATE)) {
            working = false;
        }
        super.setBlockState(state);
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
