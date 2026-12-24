package net.frostytrix.weatherglass.block;

import net.frostytrix.weatherglass.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WeatherglassBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<GlassClimate> CLIMATE = EnumProperty.create("climate", GlassClimate.class);

    private static final VoxelShape FACING_NORTH_OR_SOUTH = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape FACING_EAST_OR_WEST = Block.box(7, 0, 0, 9, 16, 16);

    public WeatherglassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CLIMATE, GlassClimate.CLEAR));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLIMATE);
    }

    /** The front faces the player. The climate comes later, from the item's block_state component. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? FACING_NORTH_OR_SOUTH : FACING_EAST_OR_WEST;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    /** By default anything thinner than a full block counts as open, and mobs would walk into the glass. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return WeatherglassItem.of(state.getValue(CLIMATE));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WeatherglassBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModContent.WEATHERGLASS_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, pane) ->
                ((WeatherglassBlockEntity) pane).tick((ServerLevel) tickLevel, pos, tickState);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        ParticleOptions particle = switch (state.getValue(CLIMATE)) {
            case CLEAR -> null;
            case COLD -> ParticleTypes.SNOWFLAKE;
            case WET -> ParticleTypes.FALLING_WATER;
            case DRY -> new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        };
        if (particle == null) {
            return;
        }

        Direction front = state.getValue(FACING);
        Direction side = front.getClockWise();
        double out = 0.15 + random.nextDouble() * 0.3;
        double across = random.nextDouble() - 0.5;
        // Only the snowflake uses the speed. The others fall from where they appear.
        level.addParticle(particle,
                pos.getX() + 0.5 + front.getStepX() * out + side.getStepX() * across,
                pos.getY() + 0.2 + random.nextDouble() * 0.7,
                pos.getZ() + 0.5 + front.getStepZ() * out + side.getStepZ() * across,
                front.getStepX() * 0.08, 0, front.getStepZ() * 0.08);
    }
}
