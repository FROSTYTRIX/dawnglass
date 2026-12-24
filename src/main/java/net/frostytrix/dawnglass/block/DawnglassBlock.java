package net.frostytrix.dawnglass.block;

import net.frostytrix.dawnglass.ModContent;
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

public class DawnglassBlock extends Block implements EntityBlock {
    /** Any horizontal side, or down for a pane hung flat. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING_HOPPER;
    public static final EnumProperty<GlassClimate> CLIMATE = EnumProperty.create("climate", GlassClimate.class);

    private static final VoxelShape FACING_NORTH_OR_SOUTH = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape FACING_EAST_OR_WEST = Block.box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape FACING_DOWN = Block.box(0, 7, 0, 16, 9, 16);
    private static final int WORKING_SIGNAL = 15;

    public DawnglassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CLIMATE, GlassClimate.CLEAR));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLIMATE);
    }

    /**
     * The front faces the player, or down if they sneak and look mostly up. The climate comes later, from the item's
     * block_state component.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Sneaking comes first: without a player there is no looking direction to ask for.
        boolean flat = context.isSecondaryUseActive() && context.getNearestLookingDirection() == Direction.UP;
        return defaultBlockState().setValue(FACING, flat ? Direction.DOWN : context.getHorizontalDirection().getOpposite());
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
        return switch (state.getValue(FACING).getAxis()) {
            case X -> FACING_EAST_OR_WEST;
            case Y -> FACING_DOWN;
            case Z -> FACING_NORTH_OR_SOUTH;
        };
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
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        // A clear pane never pulses, so a value saved with it would never be corrected.
        boolean working = state.getValue(CLIMATE) != GlassClimate.CLEAR
                && level.getBlockEntity(pos) instanceof DawnglassBlockEntity pane && pane.isWorking();
        return working ? WORKING_SIGNAL : 0;
    }

    /** Otherwise a comparator reading a broken pane through a block would keep its signal. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        level.updateNeighbourForOutputSignal(pos, this);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return DawnglassItem.of(state.getValue(CLIMATE));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DawnglassBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModContent.DAWNGLASS_ENTITY.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, pane) ->
                ((DawnglassBlockEntity) pane).tick((ServerLevel) tickLevel, pos, tickState);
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
        if (front == Direction.DOWN) {
            level.addParticle(particle,
                    pos.getX() + random.nextDouble(),
                    pos.getY() + 0.4 - random.nextDouble() * 0.3,
                    pos.getZ() + random.nextDouble(),
                    0, -0.08, 0);
            return;
        }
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
