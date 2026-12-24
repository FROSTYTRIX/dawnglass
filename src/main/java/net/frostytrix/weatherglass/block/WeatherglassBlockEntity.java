package net.frostytrix.weatherglass.block;

import net.frostytrix.weatherglass.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class WeatherglassBlockEntity extends BlockEntity {
    public WeatherglassBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.WEATHERGLASS_ENTITY.get(), pos, state);
    }
}
