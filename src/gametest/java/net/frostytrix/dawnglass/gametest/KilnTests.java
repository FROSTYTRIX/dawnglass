package net.frostytrix.dawnglass.gametest;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** Kilned panes against furnaces, and in front of raw blocks. */
final class KilnTests {
    private static final BlockPos PANE = new BlockPos(2, 2, 5);
    private static final Direction FRONT = Direction.EAST;
    /** Right in front of the pane. */
    private static final BlockPos PRESSED = PANE.relative(FRONT);
    private static final BlockPos SECOND_PANE = PRESSED.relative(FRONT);

    private static final int INPUT = 0;
    private static final int FUEL = 1;
    private static final int RESULT = 2;
    /** Long enough for every pane to have pulsed once. */
    private static final int A_PULSE = Pulse.PERIOD + 5;
    /** What a pane gives at each pulse: two pulses' worth, so that one can be missed. */
    private static final int HEAT = 2 * Pulse.PERIOD + 1;

    private KilnTests() {
    }

    static void addTo(TestIndex index) {
        index.test("kiln_runs_a_furnace_without_fuel", helper -> cooks(helper, Blocks.FURNACE, Items.RAW_IRON, Items.IRON_INGOT), 500);
        index.test("kiln_runs_a_blast_furnace", helper -> cooks(helper, Blocks.BLAST_FURNACE, Items.RAW_IRON, Items.IRON_INGOT), 400);
        index.test("kiln_runs_a_smoker", helper -> cooks(helper, Blocks.SMOKER, Items.BEEF, Items.COOKED_BEEF), 400);
        // The two blocks tick in the order they were placed, and the heat must last in both orders.
        index.test("kiln_never_flickers_pane_first", helper -> neverFlickers(helper, true), 600);
        index.test("kiln_never_flickers_furnace_first", helper -> neverFlickers(helper, false), 600);
        index.test("kiln_waits_for_the_furnaces_own_fuel", KilnTests::waitsForOwnFuel, 200);
        index.test("kiln_takes_over_before_more_fuel_is_used", KilnTests::takesOverFromFuel, 700);
        index.test("kiln_goes_out_when_the_work_is_done", KilnTests::goesOutWhenDone, 700);
        index.test("kiln_leaves_an_empty_furnace_out", helper -> staysOut(helper, Blocks.FURNACE, ItemStack.EMPTY, ItemStack.EMPTY), 200);
        index.test("kiln_leaves_a_full_furnace_out", helper -> staysOut(helper, Blocks.FURNACE,
                new ItemStack(Items.RAW_IRON), new ItemStack(Items.IRON_INGOT, 64)), 200);
        index.test("kiln_leaves_a_blocked_furnace_out", helper -> staysOut(helper, Blocks.FURNACE,
                new ItemStack(Items.RAW_IRON), new ItemStack(Items.GOLD_INGOT)), 200);
        index.test("kiln_knows_what_a_smoker_cooks", helper -> staysOut(helper, Blocks.SMOKER,
                new ItemStack(Items.RAW_IRON), ItemStack.EMPTY), 200);
        index.test("kiln_knows_what_a_blast_furnace_cooks", helper -> staysOut(helper, Blocks.BLAST_FURNACE,
                new ItemStack(Items.BEEF), ItemStack.EMPTY), 200);
        index.test("kiln_two_panes_heat_one_furnace_once", KilnTests::twoPanesOneFurnace, 500);
        index.test("kiln_furnace_must_be_right_in_front", KilnTests::furnaceFurtherAway, 20);
        index.test("kiln_furnace_shields_the_room", KilnTests::furnaceShieldsTheRoom, 20);

        index.test("kiln_bakes_raw_blocks", KilnTests::bakesRawBlocks, 20);
        index.test("kiln_leaves_finished_blocks", KilnTests::leavesFinishedBlocks, 20);
        index.test("kiln_bakes_one_block_nearest_first", KilnTests::nearestFirst, 20);
        index.test("kiln_heat_stops_at_a_wall", KilnTests::stopsAtAWall, 20);
        index.test("kiln_placed_pane_bakes_and_signals", KilnTests::placedPaneBakes, 250);
    }

    // Furnaces

    private static void cooks(GameTestHelper helper, Block block, Item raw, Item cooked) {
        furnace(helper, block, new ItemStack(raw), ItemStack.EMPTY);
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(at(helper).getItem(RESULT).is(cooked), "Nothing has been cooked yet");
                    helper.assertTrue(at(helper).getItem(INPUT).isEmpty(), "The raw item should be used up");
                })
                .thenSucceed();
    }

    /** Coal goes in once the pane heats the furnace. One tick without heat, and vanilla would light it with that coal. */
    private static void neverFlickers(GameTestHelper helper, boolean paneFirst) {
        if (paneFirst) {
            hang(helper, PANE, FRONT);
            furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64), ItemStack.EMPTY);
        } else {
            furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64), ItemStack.EMPTY);
            hang(helper, PANE, FRONT);
        }
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecute(() -> at(helper).setItem(FUEL, new ItemStack(Items.COAL, 5)))
                .thenExecuteFor(4 * Pulse.PERIOD, () -> {
                    assertLit(helper, true);
                    helper.assertTrue(at(helper).litTimeRemaining > 0, "The furnace ran out of heat between two pulses");
                    helper.assertValueEqual(at(helper).getItem(FUEL).getCount(), 5, "coal left");
                })
                .thenSucceed();
    }

    private static void waitsForOwnFuel(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64), ItemStack.EMPTY);
        burning(helper, 1000, 1600);
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenExecuteAfter(A_PULSE, () -> {
                    helper.assertValueEqual(at(helper).litTotalTime, 1600, "length of the fire, set by the fuel");
                    helper.assertTrue(at(helper).litTimeRemaining > 800, "The fuel's own fire should go on");
                    helper.assertFalse(isWorking(helper, PANE), "A waiting pane gives no signal");
                })
                .thenSucceed();
    }

    /** The burning piece runs out between two pulses. The pieces behind it stay in the slot. */
    private static void takesOverFromFuel(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64), ItemStack.EMPTY);
        at(helper).setItem(FUEL, new ItemStack(Items.COAL, 5));
        burning(helper, 250, 1600);
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenExecuteFor(6 * Pulse.PERIOD, () -> {
                    assertLit(helper, true);
                    helper.assertValueEqual(at(helper).getItem(FUEL).getCount(), 5, "coal left");
                })
                .thenExecute(() -> helper.assertTrue(isWorking(helper, PANE), "The pane should have taken over"))
                .thenSucceed();
    }

    /** The work ends with heat left over. It burns out and lights no coal. */
    private static void goesOutWhenDone(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON), ItemStack.EMPTY);
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecute(() -> at(helper).setItem(FUEL, new ItemStack(Items.COAL, 5)))
                .thenWaitUntil(() -> helper.assertTrue(at(helper).getItem(RESULT).is(Items.IRON_INGOT), "The iron isn't done yet"))
                .thenExecuteAfter(HEAT + 5, () -> {
                    assertLit(helper, false);
                    helper.assertValueEqual(at(helper).litTimeRemaining, 0, "heat left");
                    helper.assertValueEqual(at(helper).getItem(FUEL).getCount(), 5, "coal left");
                })
                .thenExecuteAfter(A_PULSE, () -> {
                    assertLit(helper, false);
                    helper.assertFalse(isWorking(helper, PANE), "A pane with nothing to heat gives no signal");
                })
                .thenSucceed();
    }

    private static void staysOut(GameTestHelper helper, Block block, ItemStack input, ItemStack result) {
        furnace(helper, block, input, result);
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenExecuteFor(A_PULSE, () -> {
                    assertLit(helper, false);
                    helper.assertValueEqual(at(helper).litTimeRemaining, 0, "heat");
                    helper.assertFalse(isWorking(helper, PANE), "The pane should do nothing");
                })
                .thenSucceed();
    }

    /** Pressed from both sides. The heat must not add up, and only one pane may say that it works. */
    private static void twoPanesOneFurnace(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64), ItemStack.EMPTY);
        hang(helper, PANE, FRONT);
        hang(helper, SECOND_PANE, FRONT.getOpposite());
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecuteAfter(2 * Pulse.PERIOD, () -> { })
                .thenExecuteFor(Pulse.PERIOD, () -> {
                    assertLit(helper, true);
                    helper.assertTrue(at(helper).litTimeRemaining <= HEAT, "Two panes should not add up their heat");
                    helper.assertTrue(isWorking(helper, PANE) != isWorking(helper, SECOND_PANE), "Exactly one pane should work");
                })
                .thenSucceed();
    }

    private static void furnaceFurtherAway(GameTestHelper helper) {
        BlockPos away = PRESSED.relative(FRONT);
        helper.setBlock(away, Blocks.FURNACE);
        AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(away, AbstractFurnaceBlockEntity.class);
        furnace.setItem(INPUT, new ItemStack(Items.RAW_IRON));
        helper.assertFalse(pulse(helper), "A furnace two blocks away isn't the pane's to heat");
        helper.assertValueEqual(furnace.litTimeRemaining, 0, "heat");
        helper.succeed();
    }

    /** Even an idle furnace stops the heat, so a kitchen of cobblestone stays one. */
    private static void furnaceShieldsTheRoom(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, ItemStack.EMPTY, ItemStack.EMPTY);
        BlockPos below = PRESSED.below();
        BlockPos behind = PRESSED.relative(FRONT);
        helper.setBlock(below, Blocks.COBBLESTONE);
        helper.setBlock(behind, Blocks.COBBLESTONE);
        helper.assertFalse(pulse(helper), "Nothing here is the pane's to change");
        helper.assertBlockPresent(Blocks.COBBLESTONE, below);
        helper.assertBlockPresent(Blocks.COBBLESTONE, behind);
        helper.succeed();
    }

    // Blocks

    private static void bakesRawBlocks(GameTestHelper helper) {
        bakes(helper, Blocks.COBBLESTONE, Blocks.STONE);
        bakes(helper, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE);
        bakes(helper, Blocks.SAND, Blocks.GLASS);
        bakes(helper, Blocks.RED_SAND, Blocks.GLASS);
        bakes(helper, Blocks.CLAY, Blocks.TERRACOTTA);
        helper.succeed();
    }

    private static void bakes(GameTestHelper helper, Block raw, Block baked) {
        helper.setBlock(PRESSED, raw);
        helper.assertTrue(pulse(helper), "The pane should report a change");
        helper.assertBlockPresent(baked, PRESSED);
        // Stone would bake on into smooth stone if everything a furnace takes counted.
        helper.assertFalse(pulse(helper), "A baked block is finished");
        helper.assertBlockPresent(baked, PRESSED);
    }

    /** All of these go into a furnace in vanilla. */
    private static void leavesFinishedBlocks(GameTestHelper helper) {
        Block[] finished = {Blocks.STONE, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.SANDSTONE, Blocks.QUARTZ_BLOCK,
                Blocks.BASALT, Blocks.TERRACOTTA, Blocks.IRON_ORE, Blocks.OAK_LOG, Blocks.NETHERRACK, Blocks.WET_SPONGE};
        for (Block block : finished) {
            helper.setBlock(PRESSED, block);
            helper.assertFalse(pulse(helper), "The pane should do nothing");
            helper.assertBlockPresent(block, PRESSED);
        }
        helper.succeed();
    }

    private static void nearestFirst(GameTestHelper helper) {
        BlockPos near = PRESSED.relative(FRONT).below();
        BlockPos far = PRESSED.relative(FRONT, 3).below();
        helper.setBlock(near, Blocks.COBBLESTONE);
        helper.setBlock(far, Blocks.COBBLESTONE);
        helper.assertTrue(pulse(helper), "The pane should report a change");
        helper.assertBlockPresent(Blocks.STONE, near);
        helper.assertBlockPresent(Blocks.COBBLESTONE, far);
        helper.assertTrue(pulse(helper), "The second pulse should change the second block");
        helper.assertBlockPresent(Blocks.STONE, far);
        helper.succeed();
    }

    private static void stopsAtAWall(GameTestHelper helper) {
        BlockPos behind = PRESSED.relative(FRONT);
        helper.setBlock(PRESSED, Blocks.STONE);
        helper.setBlock(behind, Blocks.COBBLESTONE);
        helper.assertFalse(pulse(helper), "The heat should stop at the wall");
        helper.assertBlockPresent(Blocks.COBBLESTONE, behind);
        helper.succeed();
    }

    private static void placedPaneBakes(GameTestHelper helper) {
        helper.setBlock(PRESSED, Blocks.COBBLESTONE);
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.STONE, PRESSED);
                    helper.assertTrue(isWorking(helper, PANE), "A pane that baked a block gives a signal");
                })
                .thenExecuteAfter(A_PULSE, () -> helper.assertFalse(isWorking(helper, PANE), "The work is done"))
                .thenSucceed();
    }

    // Helpers

    private static void furnace(GameTestHelper helper, Block block, ItemStack input, ItemStack result) {
        helper.setBlock(PRESSED, block);
        at(helper).setItem(INPUT, input);
        at(helper).setItem(RESULT, result);
    }

    /** As if a piece of fuel had been lit earlier. */
    private static void burning(GameTestHelper helper, int left, int total) {
        at(helper).litTimeRemaining = left;
        at(helper).litTotalTime = total;
        helper.setBlock(PRESSED, helper.getBlockState(PRESSED).setValue(AbstractFurnaceBlock.LIT, true));
    }

    private static AbstractFurnaceBlockEntity at(GameTestHelper helper) {
        return helper.getBlockEntity(PRESSED, AbstractFurnaceBlockEntity.class);
    }

    private static void assertLit(GameTestHelper helper, boolean lit) {
        helper.assertBlockProperty(PRESSED, AbstractFurnaceBlock.LIT, lit);
    }

    private static void hang(GameTestHelper helper, BlockPos pos, Direction front) {
        helper.setBlock(pos, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, front)
                .setValue(DawnglassBlock.CLIMATE, GlassClimate.KILNED)
                .setValue(DawnglassBlock.PLACED_SINCE_0_4, true));
    }

    private static boolean isWorking(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, DawnglassBlockEntity.class).isWorking();
    }

    /** One pulse, without a pane to wait for. */
    private static boolean pulse(GameTestHelper helper) {
        return ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(PANE), FRONT, Climate.KILNED);
    }
}
