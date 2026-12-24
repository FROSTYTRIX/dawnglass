package net.frostytrix.dawnglass.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbility;
import org.jspecify.annotations.Nullable;

/** A pane on hinges. Closed, it is a pane in every way. Open, its climate rests and the way through is free. */
public class CasementBlock extends DawnglassBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** The side a casement hung flat rests against when open. An upright one has no use for it and always says north. */
    public static final EnumProperty<Direction> HINGE = EnumProperty.create("hinge", Direction.class, Direction.Plane.HORIZONTAL);

    private static final VoxelShape AT_NORTH = Block.box(0, 0, 0, 16, 16, 2);
    private static final VoxelShape AT_SOUTH = Block.box(0, 0, 14, 16, 16, 16);
    private static final VoxelShape AT_WEST = Block.box(0, 0, 0, 2, 16, 16);
    private static final VoxelShape AT_EAST = Block.box(14, 0, 0, 16, 16, 16);

    public CasementBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HINGE, Direction.NORTH).setValue(OPEN, false).setValue(POWERED, false));
    }

    /** Neither trimmed nor marked: whoever finds no mark takes the pane for a new one, which every casement is. */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLIMATE, HINGE, OPEN, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        Direction front = frontFor(context);
        return defaultBlockState()
                .setValue(FACING, front)
                .setValue(HINGE, isUpright(front) ? Direction.NORTH : hingeFor(context))
                .setValue(OPEN, powered)
                .setValue(POWERED, powered);
    }

    /** As for a trapdoor: the wall it was placed against, or else the side the player looks towards. */
    private static Direction hingeFor(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        boolean onWall = !context.replacingClickedOnBlock() && isUpright(clicked);
        return onWall ? clicked.getOpposite() : context.getHorizontalDirection();
    }

    private static boolean isUpright(Direction front) {
        return front.getAxis().isHorizontal();
    }

    /** The side of its block this casement rests against when open. */
    public static Direction restingSide(BlockState state) {
        Direction front = state.getValue(FACING);
        return isUpright(front) ? front.getClockWise() : state.getValue(HINGE);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = super.rotate(state, rotation);
        return isUpright(state.getValue(FACING)) ? turned : turned.setValue(HINGE, rotation.rotate(state.getValue(HINGE)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return isUpright(state.getValue(FACING))
                ? super.mirror(state, mirror)
                : state.setValue(HINGE, mirror.mirror(state.getValue(HINGE)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(OPEN)) {
            return super.getShape(state, level, pos, context);
        }
        return switch (restingSide(state)) {
            case NORTH -> AT_NORTH;
            case SOUTH -> AT_SOUTH;
            case WEST -> AT_WEST;
            case EAST -> AT_EAST;
            case UP, DOWN -> Shapes.block();
        };
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(OPEN) && type != PathComputationType.WATER;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        swing(state.cycle(OPEN), level, pos, player);
        return InteractionResult.SUCCESS;
    }

    /** Like a trapdoor: it follows the signal when the signal changes, and can be used by hand in between. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
            boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        BlockState now = state.setValue(POWERED, powered);
        if (state.getValue(OPEN) == powered) {
            level.setBlock(pos, now, UPDATE_CLIENTS);
        } else {
            swing(now.setValue(OPEN, powered), level, pos, null);
        }
    }

    private void swing(BlockState swung, Level level, BlockPos pos, @Nullable Player player) {
        boolean open = swung.getValue(OPEN);
        // Updating the neighbours also updates a comparator, which reads nothing from an open casement.
        level.setBlock(pos, swung, UPDATE_ALL);
        level.playSound(player, pos, open ? SoundEvents.COPPER_TRAPDOOR_OPEN : SoundEvents.COPPER_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN)) {
            super.animateTick(state, level, pos, random);
        }
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return DawnglassItem.of(this, state.getValue(CLIMATE));
    }

    /** Shears trim panes, not casements. */
    @Override
    public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        return null;
    }
}
