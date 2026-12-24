package net.frostytrix.dawnglass.block;

import net.frostytrix.dawnglass.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DawnglassBlock extends Block implements EntityBlock {
    /** Any horizontal side, or down for a pane hung flat. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING_HOPPER;
    public static final EnumProperty<GlassClimate> CLIMATE = EnumProperty.create("climate", GlassClimate.class);
    /**
     * Whether a player placed this pane in 0.4 or later. Panes saved before then load without it, and so as false: they keep
     * doing exactly what they did.
     */
    public static final BooleanProperty PLACED_SINCE_0_4 = BooleanProperty.create("placed_since_0_4");

    private static final VoxelShape FACING_NORTH_OR_SOUTH = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape FACING_EAST_OR_WEST = Block.box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape FACING_DOWN = Block.box(0, 7, 0, 16, 9, 16);
    /** Height of the upper face of a flat pane. */
    private static final double FLAT_TOP = 9 / 16.0;
    private static final int WORKING_SIGNAL = 15;
    /** A clear pane shows signs this many times less often than a filled one pours out particles. */
    private static final int SIGN_RARITY = 3;

    public DawnglassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CLIMATE, GlassClimate.CLEAR)
                .trySetValue(PLACED_SINCE_0_4, false));
    }

    /** Whether this is a pane that holds a climate and lets it out. */
    public static boolean isAtWork(BlockState state) {
        return state.getBlock() instanceof DawnglassBlock && state.getValue(CLIMATE) != GlassClimate.CLEAR && !isOpen(state);
    }

    /** Whether this pane may do what 0.4 added. Glass blocks without the mark are newer than it, so they may. */
    public static boolean isMarked(BlockState state) {
        return state.getBlock() instanceof DawnglassBlock && state.getValueOrElse(PLACED_SINCE_0_4, true);
    }

    /** An open pane rests. Only glass on hinges can open. */
    static boolean isOpen(BlockState state) {
        return state.getValueOrElse(BlockStateProperties.OPEN, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLIMATE, PLACED_SINCE_0_4);
    }

    /**
     * The front faces the player, or down if they sneak and look mostly up. The climate comes later, from the item's
     * block_state component.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, frontFor(context)).setValue(PLACED_SINCE_0_4, true);
    }

    protected static Direction frontFor(BlockPlaceContext context) {
        // Sneaking comes first: without a player there is no looking direction to ask for.
        boolean flat = context.isSecondaryUseActive() && context.getNearestLookingDirection() == Direction.UP;
        return flat ? Direction.DOWN : context.getHorizontalDirection().getOpposite();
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

    /** Glass panes and bars in line with an upright pane reach out to its frame, as they do to each other. */
    @Override
    public TriState canBeConnectedTo(BlockState state, Direction side, Block adjacentBlock) {
        Direction.Axis facing = state.getValue(FACING).getAxis();
        boolean inLine = facing.isHorizontal() && side.getAxis().isHorizontal() && side.getAxis() != facing;
        return inLine && adjacentBlock instanceof IronBarsBlock ? TriState.TRUE : TriState.DEFAULT;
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
        // A clear pane never signals, so a value saved with it would never be corrected.
        boolean working = isAtWork(state)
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
        GlassClimate climate = state.getValue(CLIMATE);
        if (climate != GlassClimate.CLEAR) {
            pourOut(climate, state.getValue(FACING), level, pos, random);
        } else if (random.nextInt(SIGN_RARITY) == 0) {
            GlassClimate coming = DawnglassBlockEntity.climateAtDawn(level, pos);
            if (coming != GlassClimate.CLEAR) {
                fallOnto(signOf(coming), state.getValue(FACING), level, pos, random);
            }
        }
    }

    /** What falls onto a clear pane that would take this climate. All of these fall and land by themselves. */
    private static ParticleOptions signOf(GlassClimate climate) {
        return switch (climate) {
            case CLEAR -> throw new IllegalArgumentException("A clear pane has no sign");
            case COLD -> ParticleTypes.SNOWFLAKE;
            case WET -> ParticleTypes.FALLING_WATER;
            case DRY -> dustOf(Blocks.SAND);
            case KILNED -> ParticleTypes.FALLING_LAVA;
            case SALTED -> dustOf(Blocks.QUARTZ_BLOCK);
            case HUSHED -> dustOf(Blocks.WARPED_WART_BLOCK);
            case STILLED -> ParticleTypes.FALLING_OBSIDIAN_TEAR;
        };
    }

    /** Falling grains in the colour of this block. */
    private static ParticleOptions dustOf(Block block) {
        return new BlockParticleOption(ParticleTypes.FALLING_DUST, block.defaultBlockState());
    }

    private static ParticleOptions pouredBy(GlassClimate climate) {
        return switch (climate) {
            case KILNED -> ParticleTypes.SMALL_FLAME;
            case STILLED -> ParticleTypes.END_ROD;
            default -> signOf(climate);
        };
    }

    /** A filled pane at work: the climate leaves through its front. */
    private static void pourOut(GlassClimate climate, Direction front, Level level, BlockPos pos, RandomSource random) {
        ParticleOptions particle = pouredBy(climate);
        // Stilled motes hang where they appear. Those that fall by themselves ignore the speed.
        double speed = climate == GlassClimate.STILLED ? 0 : 0.08;
        if (front == Direction.DOWN) {
            level.addParticle(particle,
                    pos.getX() + random.nextDouble(),
                    pos.getY() + 0.4 - random.nextDouble() * 0.3,
                    pos.getZ() + random.nextDouble(),
                    0, -speed, 0);
            return;
        }
        Direction side = front.getClockWise();
        double out = 0.15 + random.nextDouble() * 0.3;
        double across = random.nextDouble() - 0.5;
        level.addParticle(particle,
                pos.getX() + 0.5 + front.getStepX() * out + side.getStepX() * across,
                pos.getY() + 0.2 + random.nextDouble() * 0.7,
                pos.getZ() + 0.5 + front.getStepZ() * out + side.getStepZ() * across,
                front.getStepX() * speed, 0, front.getStepZ() * speed);
    }

    /**
     * A clear pane showing what dawn would bring: one particle falls from above and lands on the glass. It never starts
     * inside a block: right under one, a flat pane has just enough room left and an upright pane shows nothing.
     */
    private static void fallOnto(ParticleOptions particle, Direction front, Level level, BlockPos pos, RandomSource random) {
        Direction.Axis thin = front.getAxis();
        boolean flat = thin == Direction.Axis.Y;
        BlockPos above = pos.above();
        boolean covered = !level.getBlockState(above).getCollisionShape(level, above).isEmpty();
        if (covered && !flat) {
            return;
        }

        double drop = covered ? 0.2 : 0.7 + random.nextDouble() * 0.3;
        // Above an upright pane, aim at the middle of its thin top edge.
        double x = thin == Direction.Axis.X ? 0.5 : 0.15 + random.nextDouble() * 0.7;
        double z = thin == Direction.Axis.Z ? 0.5 : 0.15 + random.nextDouble() * 0.7;
        // Snowflakes drift sideways at random. Any slower, too many would miss a thin edge.
        level.addParticle(particle,
                pos.getX() + x,
                pos.getY() + (flat ? FLAT_TOP : 1) + drop,
                pos.getZ() + z,
                0, -0.25, 0);
    }
}
