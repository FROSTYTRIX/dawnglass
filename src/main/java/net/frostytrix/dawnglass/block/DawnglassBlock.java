package net.frostytrix.dawnglass.block;

import java.util.Iterator;
import java.util.List;

import com.google.common.collect.Streams;
import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.core.Rings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jspecify.annotations.Nullable;

public class DawnglassBlock extends Block implements EntityBlock {
    /** Any horizontal side, down for a pane hung flat, or up for one laid on the floor. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final EnumProperty<GlassClimate> CLIMATE = EnumProperty.create("climate", GlassClimate.class);
    /** Whether shears took off the frame. Only the look changes. */
    public static final BooleanProperty TRIMMED = BooleanProperty.create("trimmed");

    private static final VoxelShape FACING_NORTH_OR_SOUTH = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape FACING_EAST_OR_WEST = Block.box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape FACING_DOWN = Block.box(0, 7, 0, 16, 9, 16);
    private static final VoxelShape FACING_UP = Block.box(0, 0, 0, 16, 2, 16);
    /** Height of the upper face of a flat pane. */
    private static final double FLAT_TOP = 9 / 16.0;
    /** Height of the upper face of a floor pane. */
    private static final double FLOOR_TOP = 2 / 16.0;
    private static final int WORKING_SIGNAL = 15;
    /** A clear pane shows signs this many times less often than a filled one pours out particles. */
    private static final int SIGN_RARITY = 3;
    private static final int STILLED_RARITY = 6;
    /** Puffs of morning mist that leave together. */
    private static final int MIST_PUFFS = 6;
    /** No puff goes farther than this, in blocks. Most fade after half of it. */
    private static final double MIST_REACH = 5;
    /** With this much room, there is no need to look for a better place to start. */
    private static final double MIST_ENOUGH = 2.5;
    /** The share of its speed a cloud particle loses each tick. All it ever travels is its first speed divided by this. */
    private static final double CLOUD_SLOWDOWN = 0.04;

    public DawnglassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CLIMATE, GlassClimate.CLEAR)
                .trySetValue(TRIMMED, false));
    }

    /** Whether this is a pane that holds a climate and lets it out. */
    public static boolean isAtWork(BlockState state) {
        return state.getBlock() instanceof DawnglassBlock && state.getValue(CLIMATE) != GlassClimate.CLEAR && !isOpen(state);
    }

    /** An open pane rests. Only glass on hinges can open. */
    static boolean isOpen(BlockState state) {
        return state.getValueOrElse(BlockStateProperties.OPEN, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLIMATE, TRIMMED);
    }

    /**
     * The front faces the player, or down if they sneak and look mostly up. The climate comes later, from the item's
     * block_state component.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, frontFor(context));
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
        return switch (state.getValue(FACING)) {
            case EAST, WEST -> FACING_EAST_OR_WEST;
            case NORTH, SOUTH -> FACING_NORTH_OR_SOUTH;
            case DOWN -> FACING_DOWN;
            case UP -> FACING_UP;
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

    /** Sneaking with empty hands turns a pane: upright, floor, ceiling, then upright again, facing the player. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        boolean emptyHands = player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
        if (!player.isSecondaryUseActive() || !emptyHands || !player.mayBuild()) {
            return InteractionResult.PASS;
        }

        List<Entity> standing = standingOnFloor(level, pos);
        Direction front = turn(state.getValue(FACING), player, level, pos, standing);
        if (front == state.getValue(FACING)) {
            return InteractionResult.PASS;
        }
        BlockState turned = state.setValue(FACING, front);
        if (front == Direction.UP && !level.isClientSide()) {
            for (Entity entity : standing) {
                entity.teleportRelative(0, liftOnto(entity, pos), 0);
            }
        }
        // The block entity stays, and with it the night the pane has already spent here.
        level.setBlock(pos, turned, UPDATE_ALL);
        level.playSound(player, pos, getSoundType(state, level, pos, player).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, turned));
        return InteractionResult.SUCCESS;
    }

    /** The next position that leaves everyone room. */
    private static Direction turn(Direction front, Player player, Level level, BlockPos pos, List<Entity> standing) {
        // Nobody gets their head pushed into the ceiling.
        if (front.getAxis().isHorizontal() && standing.stream().allMatch(entity -> fitsOnGlass(entity, level, pos))) {
            return Direction.UP;
        }
        // Hung flat, the glass would lie across whoever stands here.
        if (front != Direction.DOWN && level.getEntities((Entity) null, FACING_DOWN.bounds().move(pos),
                EntitySelector.NO_SPECTATORS.and(DawnglassBlock::takesRoom)).isEmpty()) {
            return Direction.DOWN;
        }
        // An upright pane moves nobody, like a door that closes on someone: they can still walk out.
        return player.getDirection().getOpposite();
    }

    /** Who stands where a floor pane would lie, and so ends up on it. A head that reaches in from below doesn't count. */
    private static List<Entity> standingOnFloor(Level level, BlockPos pos) {
        // Some floors, like a path or a slab, are lower than a full block.
        double lowestFeet = pos.getY() - 0.5;
        return level.getEntities((Entity) null, FACING_UP.bounds().move(pos), EntitySelector.NO_SPECTATORS.and(entity ->
                entity.getY() >= lowestFeet && takesRoom(entity) && !entity.isPassenger()));
    }

    /** Paintings, markers and the like don't. */
    private static boolean takesRoom(Entity entity) {
        return !(entity instanceof BlockAttachedEntity) && entity.getPistonPushReaction() != PushReaction.IGNORE_ENTITY;
    }

    private static double liftOnto(Entity entity, BlockPos pos) {
        return pos.getY() + FLOOR_TOP - entity.getY();
    }

    /** Whoever rides it goes up by as much, and needs room too. */
    private static boolean fitsOnGlass(Entity entity, Level level, BlockPos pos) {
        double lift = liftOnto(entity, pos);
        return entity.getSelfAndPassengers().allMatch(lifted -> {
            AABB box = lifted.getBoundingBox().move(0, lift, 0).deflate(1.0E-5);
            Iterator<BlockPos> inTheWay = new BlockCollisions<>(level, lifted, box, false, (block, shape) -> block.immutable());
            // The upright glass itself makes way.
            return Streams.stream(inTheWay).allMatch(pos::equals) && level.noEntityCollision(lifted, box);
        });
    }

    /** Shears take off the frame, or put it back. The shears themselves change the block and wear out. */
    @Override
    public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        if (ability != ItemAbilities.SHEARS_TRIM || !context.getItemInHand().canPerformAction(ability)) {
            return super.getToolModifiedState(state, context, ability, simulate);
        }
        if (!simulate) {
            context.getLevel().playSound(context.getPlayer(), context.getClickedPos(), SoundEvents.SHEARS_SNIP, SoundSource.BLOCKS,
                    1.0F, 1.0F);
        }
        return state.cycle(TRIMMED);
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

    /** Mobs walk over a floor pane as over a closed trapdoor, with or without a floor under it. */
    @Override
    public @Nullable PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return state.getValue(FACING) == Direction.UP ? PathType.TRAPDOOR : super.getBlockPathType(state, level, pos, mob);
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
            // Stilled motes hang around so long that they would hide the glass.
            if (climate == GlassClimate.STILLED && random.nextInt(STILLED_RARITY) != 0) {
                return;
            }
            pourOut(climate, state.getValue(FACING), level, pos, random);
            return;
        }
        GlassClimate coming = DawnglassBlockEntity.climateAtDawn(level, pos);
        if (coming != GlassClimate.CLEAR) {
            if (random.nextInt(SIGN_RARITY) == 0) {
                fallOnto(signOf(coming), state.getValue(FACING), level, pos, random);
            }
        } else if (level.getBlockEntity(pos) instanceof DawnglassBlockEntity pane && pane.wind() != null && level.canSeeSky(pos)) {
            driftOff(pane.wind(), state.getValue(FACING), level, pos, random);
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
            case SALTED -> dustOf(seaColored());
            case HUSHED -> dustOf(Blocks.WARPED_WART_BLOCK);
            case STILLED -> ParticleTypes.FALLING_OBSIDIAN_TEAR;
        };
    }

    /** The colour of salted grains: too blue for hushed ones, and never white like snow. */
    private static Block seaColored() {
        return Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE);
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

    /** What rises from a floor pane. Drops and grains can't float up, so they hop off the glass. */
    private static ParticleOptions raisedBy(GlassClimate climate) {
        return switch (climate) {
            case WET -> ParticleTypes.SPLASH;
            case DRY -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
            case SALTED -> new BlockParticleOption(ParticleTypes.BLOCK, seaColored().defaultBlockState());
            case HUSHED -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WARPED_WART_BLOCK.defaultBlockState());
            default -> pouredBy(climate);
        };
    }

    /** A filled pane at work: the climate leaves through its front. */
    private static void pourOut(GlassClimate climate, Direction front, Level level, BlockPos pos, RandomSource random) {
        ParticleOptions particle = pouredBy(climate);
        // Stilled motes hang where they appear. Those that fall by themselves ignore the speed.
        double speed = climate == GlassClimate.STILLED ? 0 : 0.08;
        if (front == Direction.UP) {
            // Motes that hang still need some height, or they would all lie on the glass.
            double height = climate == GlassClimate.STILLED ? random.nextDouble() * 0.6 : 0;
            level.addParticle(raisedBy(climate),
                    pos.getX() + random.nextDouble(),
                    pos.getY() + FLOOR_TOP + 0.05 + height,
                    pos.getZ() + random.nextDouble(),
                    0, speed, 0);
            return;
        }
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
     * inside a block: right under one, a pane hung flat or on the floor has enough room left and an upright pane shows nothing.
     */
    private static void fallOnto(ParticleOptions particle, Direction front, Level level, BlockPos pos, RandomSource random) {
        Direction.Axis thin = front.getAxis();
        BlockPos above = pos.above();
        boolean covered = !level.getBlockState(above).getCollisionShape(level, above).isEmpty();
        if (covered && thin != Direction.Axis.Y) {
            return;
        }

        double height = switch (front) {
            case UP -> FLOOR_TOP + (covered ? 0.5 : 0.7) + random.nextDouble() * 0.3;
            case DOWN -> FLAT_TOP + (covered ? 0.2 : 0.7 + random.nextDouble() * 0.3);
            default -> 1.7 + random.nextDouble() * 0.3;
        };
        // Above an upright pane, aim at the middle of its thin top edge.
        double x = thin == Direction.Axis.X ? 0.5 : 0.15 + random.nextDouble() * 0.7;
        double z = thin == Direction.Axis.Z ? 0.5 : 0.15 + random.nextDouble() * 0.7;
        // Snowflakes drift sideways at random. Any slower, too many would miss a thin edge.
        level.addParticle(particle,
                pos.getX() + x,
                pos.getY() + height,
                pos.getZ() + z,
                0, -0.25, 0);
    }

    /**
     * Morning mist leaves the glass towards the nearest place with a climate. The puffs start together and at different speeds,
     * so they stretch into a trail that points there.
     */
    private static void driftOff(Rings.Offset wind, Direction front, Level level, BlockPos pos, RandomSource random) {
        Vec3 towards = new Vec3(wind.x(), 0, wind.z()).normalize();
        Vec3 start = null;
        double room = 0;
        for (Vec3 candidate : mistStarts(front, towards)) {
            Vec3 from = Vec3.atLowerCornerOf(pos).add(candidate);
            double free = freePath(level, from, towards);
            if (free > room) {
                start = from;
                room = free;
            }
            if (room >= MIST_ENOUGH) {
                break;
            }
        }
        if (start == null) {
            return;
        }

        double fastest = room * CLOUD_SLOWDOWN;
        for (int puff = 1; puff <= MIST_PUFFS; puff++) {
            double speed = fastest * (0.5 + 0.5 * puff / MIST_PUFFS);
            level.addParticle(ParticleTypes.CLOUD,
                    start.x + (random.nextDouble() - 0.5) * 0.2,
                    start.y + (random.nextDouble() - 0.5) * 0.3,
                    start.z + (random.nextDouble() - 0.5) * 0.2,
                    towards.x * speed, 0, towards.z * speed);
        }
    }

    /**
     * Where mist may leave the pane, from the corner of its block, best first: low, then beside a wall it stands in,
     * then over the top.
     */
    private static List<Vec3> mistStarts(Direction front, Vec3 towards) {
        Vec3 over = new Vec3(0.5, 1.2, 0.5);
        return switch (front) {
            case UP -> List.of(new Vec3(0.5, FLOOR_TOP + 0.25, 0.5), over);
            case DOWN -> List.of(new Vec3(0.5, 0.75, 0.5), over, over.add(0, 1, 0));
            default -> {
                Vec3 out = front.getUnitVec3();
                // The side the wind blows to, so that the mist never crosses its own glass.
                Vec3 side = out.dot(towards) < 0 ? out.reverse() : out;
                Vec3 low = new Vec3(0.5, 0.4, 0.5);
                yield List.of(low.add(side.scale(0.25)), low.add(side.scale(0.75)), over);
            }
        };
    }

    /** How far mist can go from here before it meets a block, at most {@link #MIST_REACH}. */
    private static double freePath(Level level, Vec3 from, Vec3 towards) {
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(towards.scale(MIST_REACH)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty()));
        double free = hit.getLocation().distanceTo(from);
        // Half a puff more would show on the other side.
        return hit.getType() == HitResult.Type.MISS ? free : Math.max(0, free - 0.3);
    }
}
