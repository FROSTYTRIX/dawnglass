package net.frostytrix.dawnglass.gametest;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Pulse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** Attempts to break a furnace heated by a kilned pane: speed, interruptions, and what stands in its slots. */
final class BreakKilnTests {
    private static final BlockPos PANE = new BlockPos(2, 2, 5);
    private static final Direction FRONT = Direction.EAST;
    private static final BlockPos FURNACE = PANE.relative(FRONT);
    private static final BlockPos SECOND_PANE = FURNACE.relative(FRONT);

    private static final int INPUT = 0;
    private static final int FUEL = 1;
    private static final int RESULT = 2;
    private static final int COAL = 5;
    /** Long enough for every pane to have pulsed once. */
    private static final int A_PULSE = Pulse.PERIOD + 5;

    private BreakKilnTests() {
    }

    static void addTo(TestIndex index) {
        index.test("break_kiln_blast_furnace_is_fast", helper -> cooksInHalfTheTime(helper, Blocks.BLAST_FURNACE, Items.RAW_IRON, Items.IRON_INGOT), 300);
        index.test("break_kiln_smoker_is_fast", helper -> cooksInHalfTheTime(helper, Blocks.SMOKER, Items.BEEF, Items.COOKED_BEEF), 300);
        index.test("break_kiln_furnace_keeps_its_speed", BreakKilnTests::furnaceKeepsItsSpeed, 400);
        index.test("break_kiln_second_pane_takes_over", BreakKilnTests::secondPaneTakesOver, 600);
        index.test("break_kiln_reload_costs_no_fuel", BreakKilnTests::reloadCostsNoFuel, 700);
        index.test("break_kiln_pane_removed_while_lit", BreakKilnTests::paneRemoved, 600);
        index.test("break_kiln_between_two_hoppers", BreakKilnTests::betweenHoppers, 1000);
        index.test("break_kiln_result_slot_fills_up", BreakKilnTests::resultFillsUp, 700);
        index.test("break_kiln_result_slot_is_emptied", BreakKilnTests::resultIsEmptied, 300);
        index.test("break_kiln_takes_over_from_short_fuel", BreakKilnTests::takesOverFromSticks, 600);
        index.test("break_kiln_dries_a_sponge_into_a_bucket", BreakKilnTests::driesASponge, 500);
    }

    // Speed

    /** The recipes of these two take as long as a furnace's. Vanilla only halves the time when it lights a piece of fuel. */
    private static void cooksInHalfTheTime(GameTestHelper helper, Block block, Item raw, Item cooked) {
        furnace(helper, block, new ItemStack(raw));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecuteAfter(110, () -> helper.assertTrue(at(helper).getItem(RESULT).is(cooked),
                        "It should cook in 100 ticks, as it does with fuel"))
                .thenSucceed();
    }

    private static void furnaceKeepsItsSpeed(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecuteAfter(180, () -> helper.assertTrue(at(helper).getItem(RESULT).isEmpty(), "A furnace takes 200 ticks"))
                .thenExecuteAfter(30, () -> helper.assertTrue(at(helper).getItem(RESULT).is(Items.IRON_INGOT), "A furnace takes 200 ticks"))
                .thenSucceed();
    }

    // Interruptions

    /** Two panes on one furnace, and the one that heats it is taken away. */
    private static void secondPaneTakesOver(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64));
        hang(helper, PANE, FRONT);
        hang(helper, SECOND_PANE, FRONT.getOpposite());
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecute(() -> addCoal(helper))
                .thenExecuteAfter(50, () -> helper.setBlock(isWorking(helper, PANE) ? PANE : SECOND_PANE, Blocks.AIR))
                .thenExecuteFor(3 * Pulse.PERIOD, () -> assertHeatedWithoutFuel(helper))
                .thenSucceed();
    }

    /**
     * While a chunk is unloaded the game time goes on and the furnace doesn't, so the pane's next pulse comes at another
     * point of the heat. Here the chunk goes 9 ticks before a pulse and comes back 90 ticks before one.
     */
    private static void reloadCostsNoFuel(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64));
        hang(helper, PANE, FRONT);
        int[] left = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecute(() -> addCoal(helper))
                .thenExecuteAfter(Pulse.PERIOD - 9, () -> left[0] = at(helper).litTimeRemaining)
                .thenExecuteAfter(19, () -> at(helper).litTimeRemaining = left[0])
                .thenExecuteFor(3 * Pulse.PERIOD, () -> assertHeatedWithoutFuel(helper))
                .thenSucceed();
    }

    private static void paneRemoved(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecuteAfter(20, () -> helper.setBlock(PANE, Blocks.AIR))
                .thenWaitUntil(() -> assertLit(helper, false))
                .thenExecuteFor(A_PULSE, () -> {
                    assertLit(helper, false);
                    helper.assertValueEqual(at(helper).litTimeRemaining, 0, "heat left");
                })
                .thenSucceed();
    }

    // Slots

    /** Raw iron comes in from above, ingots leave below, and the coal waits. */
    private static void betweenHoppers(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, ItemStack.EMPTY);
        helper.setBlock(FURNACE.below(), Blocks.HOPPER);
        helper.setBlock(FURNACE.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        hopper(helper, FURNACE.above()).setItem(0, new ItemStack(Items.RAW_IRON, 3));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecute(() -> addCoal(helper))
                .thenWaitUntil(() -> {
                    ItemStack out = hopper(helper, FURNACE.below()).getItem(0);
                    helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 3, "Three ingots should come out below");
                })
                .thenExecute(() -> assertCoalUntouched(helper))
                .thenSucceed();
    }

    /** The last free place in the result slot is taken in the middle of a pulse. */
    private static void resultFillsUp(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 2));
        at(helper).setItem(RESULT, new ItemStack(Items.IRON_INGOT, 63));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, true))
                .thenExecute(() -> addCoal(helper))
                .thenWaitUntil(() -> helper.assertValueEqual(at(helper).getItem(RESULT).getCount(), 64, "ingots"))
                .thenWaitUntil(() -> assertLit(helper, false))
                .thenExecuteAfter(A_PULSE, () -> {
                    assertLit(helper, false);
                    assertCoalUntouched(helper);
                    helper.assertValueEqual(at(helper).getItem(INPUT).getCount(), 1, "raw iron left");
                    helper.assertFalse(isWorking(helper, PANE), "A pane on a full furnace gives no signal");
                })
                .thenSucceed();
    }

    private static void resultIsEmptied(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 2));
        at(helper).setItem(RESULT, new ItemStack(Items.IRON_INGOT, 64));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenExecuteAfter(A_PULSE, () -> {
                    assertLit(helper, false);
                    at(helper).setItem(RESULT, ItemStack.EMPTY);
                })
                .thenExecuteAfter(A_PULSE, () -> {
                    assertLit(helper, true);
                    helper.assertTrue(isWorking(helper, PANE), "The pane should have started again");
                })
                .thenSucceed();
    }

    /** A stick burns exactly as long as a pulse, so the furnace never has more left than that. */
    private static void takesOverFromSticks(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.RAW_IRON, 64));
        at(helper).setItem(FUEL, new ItemStack(Items.STICK, 16));
        hang(helper, PANE, FRONT);
        int[] sticks = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isWorking(helper, PANE), "The pane should take over"))
                .thenExecute(() -> sticks[0] = at(helper).getItem(FUEL).getCount())
                .thenExecuteFor(3 * Pulse.PERIOD, () -> {
                    assertLit(helper, true);
                    helper.assertValueEqual(at(helper).getItem(FUEL).getCount(), sticks[0], "sticks left");
                })
                .thenSucceed();
    }

    /** The bucket stands in the fuel slot without being fuel. */
    private static void driesASponge(GameTestHelper helper) {
        furnace(helper, Blocks.FURNACE, new ItemStack(Items.WET_SPONGE));
        at(helper).setItem(FUEL, new ItemStack(Items.BUCKET));
        hang(helper, PANE, FRONT);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(at(helper).getItem(RESULT).is(Items.SPONGE), "The sponge isn't dry yet"))
                .thenExecute(() -> helper.assertTrue(at(helper).getItem(FUEL).is(Items.WATER_BUCKET), "The bucket should hold the water"))
                .thenSucceed();
    }

    // Helpers

    private static void furnace(GameTestHelper helper, Block block, ItemStack input) {
        helper.setBlock(FURNACE, block);
        at(helper).setItem(INPUT, input);
    }

    /** Only once the pane heats the furnace. Before that, the furnace would light the coal by itself. */
    private static void addCoal(GameTestHelper helper) {
        at(helper).setItem(FUEL, new ItemStack(Items.COAL, COAL));
    }

    private static void assertHeatedWithoutFuel(GameTestHelper helper) {
        assertCoalUntouched(helper);
        assertLit(helper, true);
    }

    private static void assertCoalUntouched(GameTestHelper helper) {
        helper.assertValueEqual(at(helper).getItem(FUEL).getCount(), COAL, "coal left");
    }

    private static void assertLit(GameTestHelper helper, boolean lit) {
        helper.assertBlockProperty(FURNACE, AbstractFurnaceBlock.LIT, lit);
    }

    private static AbstractFurnaceBlockEntity at(GameTestHelper helper) {
        return helper.getBlockEntity(FURNACE, AbstractFurnaceBlockEntity.class);
    }

    private static HopperBlockEntity hopper(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, HopperBlockEntity.class);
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
}
