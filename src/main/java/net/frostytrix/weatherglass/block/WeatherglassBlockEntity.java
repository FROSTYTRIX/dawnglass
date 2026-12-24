package net.frostytrix.weatherglass.block;

import net.frostytrix.weatherglass.ModContent;
import net.frostytrix.weatherglass.core.Climate;
import net.frostytrix.weatherglass.core.Dawn;
import net.frostytrix.weatherglass.core.Pulse;
import net.frostytrix.weatherglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class WeatherglassBlockEntity extends BlockEntity {
    private static final String PLACED_AT = "placed_at";
    private static final int DAWN_CHECK_PERIOD = 20;

    /** Clock time the pane last started waiting for a dawn. Null until its first tick. */
    private Long placedAt;

    public WeatherglassBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.WEATHERGLASS_ENTITY.get(), pos, state);
    }

    /** Null until the first tick after placing. */
    public Long placedAt() {
        return placedAt;
    }

    void tick(ServerLevel level, BlockPos pos, BlockState state) {
        long now = level.getDefaultClockTime();
        if (placedAt == null) {
            waitFrom(now);
        }

        long salt = pos.hashCode();
        GlassClimate climate = state.getValue(WeatherglassBlock.CLIMATE);
        if (climate != GlassClimate.CLEAR) {
            if (Pulse.due(level.getGameTime(), salt)) {
                ClimateEffects.pulse(level, pos, state.getValue(WeatherglassBlock.FACING), climate.core());
            }
        } else if (Math.floorMod(level.getGameTime() + salt, DAWN_CHECK_PERIOD) == 0) {
            checkForDawn(level, pos, state, now);
        }
    }

    private void checkForDawn(ServerLevel level, BlockPos pos, BlockState state, long now) {
        if (now < placedAt) {
            // The clock was turned back.
            waitFrom(now);
            return;
        }
        if (!Dawn.passed(placedAt, now)) {
            return;
        }

        waitFrom(now);
        if (!level.canSeeSky(pos)) {
            return;
        }
        GlassClimate climate = climateAt(level, pos);
        if (climate != GlassClimate.CLEAR) {
            level.setBlock(pos, state.setValue(WeatherglassBlock.CLIMATE, climate), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    private static GlassClimate climateAt(ServerLevel level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        Biome.ClimateSettings settings = biome.getModifiedClimateSettings();
        boolean snowsHere = biome.getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.SNOW;
        return GlassClimate.of(Climate.of(snowsHere, settings.hasPrecipitation(), settings.temperature(), settings.downfall()));
    }

    private void waitFrom(long now) {
        placedAt = now;
        setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        placedAt = input.getLong(PLACED_AT).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (placedAt != null) {
            output.putLong(PLACED_AT, placedAt);
        }
    }

    /** A pane copied with its data in creative starts a wait of its own. */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(PLACED_AT);
    }
}
