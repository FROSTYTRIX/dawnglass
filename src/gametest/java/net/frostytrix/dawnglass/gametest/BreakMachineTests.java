package net.frostytrix.dawnglass.gametest;

import java.util.List;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Attempts to gain, lose or strand something with the dispensers that empty cauldrons and with the sand still glass holds. */
final class BreakMachineTests {
    /** Longer than sand takes to notice that nothing holds it. */
    private static final int SETTLE = 10;

    /** High enough to have air below what it holds. */
    private static final BlockPos STILL = new BlockPos(5, 3, 8);
    private static final BlockPos LAST_REACHED = STILL.north(5);

    private BreakMachineTests() {
    }

    static void addTo(TestIndex index) {
        index.test("break_bucket_clock_loses_nothing", BreakMachineTests::clockLosesNothing, 400);
        index.test("break_still_sand_at_the_edge", BreakMachineTests::sandAtTheEdge, 200);
        index.test("break_still_lets_falling_sand_through", BreakMachineTests::letsFallingSandThrough, 200);
        index.test("break_still_holds_sand_from_a_piston", BreakMachineTests::holdsSandFromPiston, 200);
        index.test("break_still_ends_when_something_is_in_the_way", BreakMachineTests::endsBehindAWall, 200);
    }

    /** A fast clock, three stacks, and a cauldron that is always full again. Every bucket is counted at every step. */
    private static void clockLosesNothing(GameTestHelper helper) {
        BlockPos cauldron = new BlockPos(5, 1, 5);
        BlockPos dispenser = cauldron.south();
        int stack = 16;
        int stacks = 3;
        helper.setBlock(cauldron.north(2), pane(GlassClimate.WET, Direction.SOUTH));
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
        DispenserBlockEntity held = helper.getBlockEntity(dispenser, DispenserBlockEntity.class);
        for (int slot = 0; slot < stacks; slot++) {
            held.setItem(slot, new ItemStack(Items.BUCKET, stack));
        }

        BlockState full = Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL);
        ServerLevel level = helper.getLevel();
        int[] taken = {0};
        helper.onEachTick(() -> {
            helper.setBlock(cauldron, full);
            helper.getBlockState(dispenser).tick(level, helper.absolutePos(dispenser), level.getRandom());
            if (helper.getBlockState(cauldron).is(Blocks.CAULDRON)) {
                taken[0]++;
            }
            int filled = count(helper, held, Items.WATER_BUCKET);
            helper.assertValueEqual(filled, taken[0], "filled buckets, one for each cauldron emptied");
            helper.assertValueEqual(filled + count(helper, held, Items.BUCKET), stack * stacks, "buckets in all");
        });
        helper.succeedWhen(() -> helper.assertValueEqual(taken[0], stack * stacks, "cauldrons emptied"));
    }

    /** In the dispenser and lying around. */
    private static int count(GameTestHelper helper, DispenserBlockEntity dispenser, Item item) {
        AABB room = new AABB(helper.absolutePos(new BlockPos(5, 1, 5))).inflate(5);
        return dispenser.countItem(item) + helper.getLevel().getEntitiesOfClass(ItemEntity.class, room).stream()
                .map(ItemEntity::getItem).filter(found -> found.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void sandAtTheEdge(GameTestHelper helper) {
        BlockPos tooFar = LAST_REACHED.north();
        helper.setBlock(STILL, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> List.of(LAST_REACHED, tooFar).forEach(pos -> helper.setBlock(pos, Blocks.SAND)))
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.AIR, tooFar);
                    helper.assertBlockPresent(Blocks.SAND, onFloor(tooFar));
                })
                // Its neighbour falling was an update too.
                .thenExecuteAfter(SETTLE, () -> helper.assertBlockPresent(Blocks.SAND, LAST_REACHED))
                .thenSucceed();
    }

    /** From above the reach, through it, and onto the floor below it. */
    private static void letsFallingSandThrough(GameTestHelper helper) {
        BlockPos column = STILL.north(3);
        BlockPos above = column.above(3);
        helper.setBlock(STILL, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(above, Blocks.SAND))
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.AIR, above);
                    helper.assertBlockPresent(Blocks.SAND, onFloor(column));
                })
                .thenExecute(() -> helper.assertItemEntityNotPresent(Items.SAND))
                .thenSucceed();
    }

    /** Pushed off its ledge, sand floats. Without the pane, the same push drops it. */
    private static void holdsSandFromPiston(GameTestHelper helper) {
        BlockPos sand = STILL.north(3).west();
        BlockPos piston = sand.west();
        BlockPos pushed = sand.east();
        helper.setBlock(sand.below(), Blocks.STONE);
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        helper.setBlock(STILL, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.setBlock(sand, Blocks.SAND);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(piston.west(), Blocks.REDSTONE_BLOCK))
                .thenExecuteAfter(2 * SETTLE, () -> {
                    helper.assertBlockPresent(Blocks.SAND, pushed);
                    helper.setBlock(STILL, Blocks.AIR);
                    helper.setBlock(pushed.above(), Blocks.STONE);
                })
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.AIR, pushed);
                    helper.assertBlockPresent(Blocks.SAND, onFloor(pushed));
                })
                .thenSucceed();
    }

    /** A wall right in front of the pane cuts off its reach. */
    private static void endsBehindAWall(GameTestHelper helper) {
        BlockPos sand = STILL.north(3);
        helper.setBlock(STILL, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(sand, Blocks.SAND))
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockPresent(Blocks.SAND, sand);
                    helper.setBlock(STILL.north(), Blocks.STONE);
                    helper.setBlock(sand.above(), Blocks.STONE);
                })
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.AIR, sand);
                    helper.assertBlockPresent(Blocks.SAND, onFloor(sand));
                })
                .thenSucceed();
    }

    private static BlockPos onFloor(BlockPos pos) {
        return new BlockPos(pos.getX(), 1, pos.getZ());
    }

    private static BlockState pane(GlassClimate climate, Direction front) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, front)
                .setValue(DawnglassBlock.CLIMATE, climate);
    }
}
