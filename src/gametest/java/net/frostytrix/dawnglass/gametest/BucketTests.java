package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Dispensers that empty cauldrons. All but the first test fire the dispenser by hand and look in the same tick, before a
 * pane can fill the cauldron again.
 */
final class BucketTests {
    private static final BlockPos PANE = new BlockPos(5, 1, 3);
    private static final BlockPos SECOND_PANE = new BlockPos(3, 1, 5);
    private static final BlockPos TARGET = new BlockPos(5, 1, 5);
    private static final BlockPos DISPENSER = TARGET.south();
    private static final int STACK = 16;

    private static final BlockState FULL_OF_WATER = cauldron(Blocks.WATER_CAULDRON, 3);
    private static final BlockState FULL_OF_SNOW = cauldron(Blocks.POWDER_SNOW_CAULDRON, 3);

    private BucketTests() {
    }

    static void addTo(TestIndex index) {
        index.test("bucket_machine_makes_powder_snow", BucketTests::machine, 1000);
        index.test("bucket_takes_from_both_cauldrons", BucketTests::takesFromBoth, 20);
        index.test("bucket_needs_a_wet_or_cold_pane", BucketTests::needsAPane, 20);
        index.test("bucket_needs_a_closed_casement", BucketTests::needsAClosedCasement, 20);
        index.test("bucket_waits_for_a_full_cauldron", BucketTests::waitsForAFullCauldron, 20);
        index.test("bucket_survives_a_fast_clock", BucketTests::survivesAFastClock, 20);
        index.test("bucket_leaves_lava_cauldron", helper -> staysVanilla(helper, Blocks.LAVA_CAULDRON.defaultBlockState()), 20);
        index.test("bucket_still_takes_water_source", BucketTests::takesSource, 20);
        index.test("bucket_from_a_stack", BucketTests::fromAStack, 20);
        index.test("bucket_from_a_full_dispenser", BucketTests::fromAFullDispenser, 20);
    }

    /** From an empty cauldron to a bucket of powder snow, with real pulses and real redstone. The first signal comes too early. */
    private static void machine(GameTestHelper helper) {
        helper.setBlock(TARGET, Blocks.CAULDRON);
        helper.setBlock(PANE, pane(GlassClimate.COLD, Direction.SOUTH));
        helper.setBlock(SECOND_PANE, pane(GlassClimate.WET, Direction.EAST));
        DispenserBlockEntity dispenser = dispenser(helper, new ItemStack(Items.BUCKET));
        helper.setBlock(DISPENSER.south(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenWaitUntil(() -> assertTarget(helper, FULL_OF_SNOW))
                .thenExecute(() -> {
                    assertHolds(helper, dispenser, Items.BUCKET, 1);
                    helper.setBlock(DISPENSER.south(), Blocks.AIR);
                })
                .thenExecuteAfter(2, () -> helper.setBlock(DISPENSER.south(), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> assertHolds(helper, dispenser, Items.POWDER_SNOW_BUCKET, 1))
                .thenExecute(() -> assertHolds(helper, dispenser, Items.BUCKET, 0))
                .thenSucceed();
    }

    /** Either pane will do for either cauldron. */
    private static void takesFromBoth(GameTestHelper helper) {
        for (GlassClimate climate : List.of(GlassClimate.WET, GlassClimate.COLD)) {
            helper.setBlock(PANE, pane(climate, Direction.SOUTH));
            assertTakes(helper, FULL_OF_WATER, Items.WATER_BUCKET, Blocks.CAULDRON);
            assertTakes(helper, FULL_OF_SNOW, Items.POWDER_SNOW_BUCKET, Blocks.CAULDRON);
        }
        helper.succeed();
    }

    private static void needsAPane(GameTestHelper helper) {
        assertThrown(helper, FULL_OF_WATER);
        // A pane that faces the other way.
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.NORTH));
        assertThrown(helper, FULL_OF_WATER);
        for (GlassClimate climate : GlassClimate.values()) {
            if (climate != GlassClimate.WET && climate != GlassClimate.COLD) {
                helper.setBlock(PANE, pane(climate, Direction.SOUTH));
                assertThrown(helper, FULL_OF_WATER);
                assertThrown(helper, FULL_OF_SNOW);
            }
        }
        helper.succeed();
    }

    private static void needsAClosedCasement(GameTestHelper helper) {
        BlockState closed = ModContent.CASEMENT.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, Direction.SOUTH)
                .setValue(DawnglassBlock.CLIMATE, GlassClimate.WET);
        helper.setBlock(PANE, closed.setValue(BlockStateProperties.OPEN, true));
        assertThrown(helper, FULL_OF_WATER);
        helper.setBlock(PANE, closed);
        assertTakes(helper, FULL_OF_WATER, Items.WATER_BUCKET, Blocks.CAULDRON);
        helper.succeed();
    }

    /** Without a pane, a dispenser throws its bucket at these. With one, it keeps it. */
    private static void waitsForAFullCauldron(GameTestHelper helper) {
        List<BlockState> notFull = new ArrayList<>(List.of(Blocks.CAULDRON.defaultBlockState()));
        for (int level = 1; level < LayeredCauldronBlock.MAX_FILL_LEVEL; level++) {
            notFull.add(cauldron(Blocks.WATER_CAULDRON, level));
            notFull.add(cauldron(Blocks.POWDER_SNOW_CAULDRON, level));
        }
        notFull.forEach(target -> assertThrown(helper, target));
        for (GlassClimate climate : List.of(GlassClimate.WET, GlassClimate.COLD)) {
            helper.setBlock(PANE, pane(climate, Direction.SOUTH));
            notFull.forEach(target -> assertKept(helper, target));
        }
        helper.succeed();
    }

    /** Two signals for one cauldron: the first takes the water, the second finds none and loses nothing. */
    private static void survivesAFastClock(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.SOUTH));
        helper.setBlock(TARGET, FULL_OF_WATER);
        DispenserBlockEntity dispenser = dispenser(helper, new ItemStack(Items.BUCKET, 2));
        fire(helper);
        assertHolds(helper, dispenser, Items.WATER_BUCKET, 1);
        // Taken away as a hopper would, or the dispenser might pick that one.
        dispenser.clearContent();
        dispenser.setItem(0, new ItemStack(Items.BUCKET));
        fire(helper);
        assertHolds(helper, dispenser, Items.BUCKET, 1);
        helper.assertItemEntityNotPresent(Items.BUCKET);
        assertTarget(helper, Blocks.CAULDRON.defaultBlockState());
        helper.succeed();
    }

    private static void staysVanilla(GameTestHelper helper, BlockState target) {
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.SOUTH));
        assertThrown(helper, target);
        helper.succeed();
    }

    private static void takesSource(GameTestHelper helper) {
        assertTakes(helper, Blocks.WATER.defaultBlockState(), Items.WATER_BUCKET, Blocks.AIR);
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.SOUTH));
        assertTakes(helper, Blocks.WATER.defaultBlockState(), Items.WATER_BUCKET, Blocks.AIR);
        helper.succeed();
    }

    /** The water source shows what vanilla does. The cauldron has to do the same. */
    private static void fromAStack(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.SOUTH));
        for (BlockState target : List.of(Blocks.WATER.defaultBlockState(), FULL_OF_WATER)) {
            helper.setBlock(TARGET, target);
            DispenserBlockEntity dispenser = dispenser(helper, new ItemStack(Items.BUCKET, STACK));
            fire(helper);
            assertHolds(helper, dispenser, Items.BUCKET, STACK - 1);
            assertHolds(helper, dispenser, Items.WATER_BUCKET, 1);
            helper.assertItemEntityNotPresent(Items.WATER_BUCKET);
        }
        assertTarget(helper, Blocks.CAULDRON.defaultBlockState());
        helper.succeed();
    }

    /** With no slot free, the filled bucket is thrown out. */
    private static void fromAFullDispenser(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.SOUTH));
        for (BlockState target : List.of(Blocks.WATER.defaultBlockState(), FULL_OF_WATER)) {
            helper.killAllEntities();
            helper.setBlock(TARGET, target);
            int slots = DispenserBlockEntity.CONTAINER_SIZE;
            DispenserBlockEntity dispenser = dispenser(helper,
                    IntStream.range(0, slots).mapToObj(slot -> new ItemStack(Items.BUCKET, STACK)).toArray(ItemStack[]::new));
            fire(helper);
            assertHolds(helper, dispenser, Items.BUCKET, slots * STACK - 1);
            assertHolds(helper, dispenser, Items.WATER_BUCKET, 0);
            helper.assertItemEntityCountIs(Items.WATER_BUCKET, TARGET, 3, 1);
        }
        assertTarget(helper, Blocks.CAULDRON.defaultBlockState());
        helper.succeed();
    }

    // Helpers

    private static void assertTakes(GameTestHelper helper, BlockState target, Item filled, Block left) {
        helper.setBlock(TARGET, target);
        DispenserBlockEntity dispenser = dispenser(helper, new ItemStack(Items.BUCKET));
        fire(helper);
        assertHolds(helper, dispenser, filled, 1);
        assertHolds(helper, dispenser, Items.BUCKET, 0);
        assertTarget(helper, left.defaultBlockState());
    }

    /** As in vanilla: the empty bucket flies out, and the target keeps what it holds. */
    private static void assertThrown(GameTestHelper helper, BlockState target) {
        helper.killAllEntities();
        helper.setBlock(TARGET, target);
        DispenserBlockEntity dispenser = dispenser(helper, new ItemStack(Items.BUCKET));
        fire(helper);
        helper.assertTrue(dispenser.isEmpty(), "the bucket should have left the dispenser for " + target);
        helper.assertItemEntityCountIs(Items.BUCKET, TARGET, 3, 1);
        assertTarget(helper, target);
    }

    /** The dispenser only clicks. */
    private static void assertKept(GameTestHelper helper, BlockState target) {
        helper.killAllEntities();
        helper.setBlock(TARGET, target);
        DispenserBlockEntity dispenser = dispenser(helper, new ItemStack(Items.BUCKET));
        fire(helper);
        assertHolds(helper, dispenser, Items.BUCKET, 1);
        helper.assertItemEntityNotPresent(Items.BUCKET);
        assertTarget(helper, target);
    }

    private static DispenserBlockEntity dispenser(GameTestHelper helper, ItemStack... contents) {
        helper.setBlock(DISPENSER, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
        DispenserBlockEntity dispenser = helper.getBlockEntity(DISPENSER, DispenserBlockEntity.class);
        dispenser.clearContent();
        for (int slot = 0; slot < contents.length; slot++) {
            dispenser.setItem(slot, contents[slot]);
        }
        return dispenser;
    }

    /** What the dispenser does four ticks after a signal. */
    private static void fire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.getBlockState(DISPENSER).tick(level, helper.absolutePos(DISPENSER), level.getRandom());
    }

    private static void assertHolds(GameTestHelper helper, DispenserBlockEntity dispenser, Item item, int count) {
        helper.assertValueEqual(dispenser.countItem(item), count, "number of " + item + " in the dispenser");
    }

    private static void assertTarget(GameTestHelper helper, BlockState expected) {
        helper.assertValueEqual(helper.getBlockState(TARGET), expected, "block in front of the dispenser");
    }

    private static BlockState cauldron(Block filled, int level) {
        return filled.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, level);
    }

    private static BlockState pane(GlassClimate climate, Direction facing) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate);
    }
}
