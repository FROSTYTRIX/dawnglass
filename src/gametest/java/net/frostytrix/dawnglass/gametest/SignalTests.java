package net.frostytrix.dawnglass.gametest;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Pulse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a comparator reads from a pane. The panes pulse by themselves here: the signal belongs to the placed block, not to
 * the pulse. Most tests use a cauldron one level short of full, which is work for exactly one pulse.
 */
final class SignalTests {
    private static final int ON = 15;
    private static final int TWO_PULSES = 2 * Pulse.PERIOD + 10;

    /** On the floor, looking north. */
    private static final BlockPos PANE = new BlockPos(5, 1, 8);
    private static final BlockPos NEAREST = PANE.north();
    private static final BlockPos CAULDRON = new BlockPos(5, 1, 5);

    private SignalTests() {
    }

    static void addTo(TestIndex index) {
        index.test("signal_off_before_first_pulse", SignalTests::offBeforeFirstPulse, 20);
        index.test("signal_on_for_one_pulse_then_finished", SignalTests::onForOnePulseThenFinished, 300);
        index.test("signal_stays_on_while_working", SignalTests::staysOnWhileWorking, 450);
        index.test("signal_off_when_blocked", SignalTests::offWhenBlocked, 300);
        index.test("signal_off_when_clear", SignalTests::offWhenClear, 300);
        index.test("signal_off_when_hushed", helper -> offForGood(helper, GlassClimate.HUSHED), 300);
        index.test("signal_off_when_stilled", helper -> offForGood(helper, GlassClimate.STILLED), 300);
        index.test("signal_ignores_farmland", SignalTests::ignoresFarmland, 300);
        index.test("signal_survives_reload", SignalTests::survivesReload, 300);
        index.test("signal_reaches_comparator", SignalTests::reachesComparator, 300);
        index.test("signal_drops_when_pane_is_broken", SignalTests::dropsWhenPaneIsBroken, 300);
        index.test("signal_off_after_climate_change", SignalTests::offAfterClimateChange, 400);
        index.test("signal_cycles_through_own_piston", SignalTests::cyclesThroughOwnPiston, 700);
    }

    private static void offBeforeFirstPulse(GameTestHelper helper) {
        for (GlassClimate climate : GlassClimate.values()) {
            helper.setBlock(PANE, Blocks.AIR);
            placePane(helper, climate);
            assertSignal(helper, 0);
        }
        helper.succeed();
    }

    private static void onForOnePulseThenFinished(GameTestHelper helper) {
        long[] turnedOn = new long[1];
        almostFullCauldron(helper);
        placePane(helper, GlassClimate.WET);
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, ON))
                .thenExecute(() -> {
                    turnedOn[0] = helper.getTick();
                    assertCauldron(helper, 3);
                })
                .thenWaitUntil(() -> assertSignal(helper, 0))
                .thenExecute(() -> helper.assertValueEqual(helper.getTick() - turnedOn[0], (long) Pulse.PERIOD, "ticks the signal lasted"))
                .thenSucceed();
    }

    /** One change after another is one long signal, not a row of short ones. */
    private static void staysOnWhileWorking(GameTestHelper helper) {
        placePane(helper, GlassClimate.COLD);
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, ON))
                .thenExecuteFor(TWO_PULSES, () -> assertSignal(helper, ON))
                .thenSucceed();
    }

    private static void offWhenBlocked(GameTestHelper helper) {
        helper.setBlock(NEAREST, Blocks.STONE);
        almostFullCauldron(helper);
        placePane(helper, GlassClimate.WET);
        helper.startSequence()
                .thenExecuteFor(TWO_PULSES, () -> assertSignal(helper, 0))
                .thenExecute(() -> assertCauldron(helper, 2))
                .thenSucceed();
    }

    private static void offWhenClear(GameTestHelper helper) {
        almostFullCauldron(helper);
        placePane(helper, GlassClimate.CLEAR);
        helper.startSequence()
                .thenExecuteFor(TWO_PULSES, () -> assertSignal(helper, 0))
                .thenExecute(() -> assertCauldron(helper, 2))
                .thenSucceed();
    }

    /** These climates only prevent things. They never change a block, so there is nothing to signal. */
    private static void offForGood(GameTestHelper helper, GlassClimate climate) {
        almostFullCauldron(helper);
        placePane(helper, climate);
        helper.startSequence()
                .thenExecuteFor(TWO_PULSES, () -> assertSignal(helper, 0))
                .thenExecute(() -> assertCauldron(helper, 2))
                .thenSucceed();
    }

    private static void ignoresFarmland(GameTestHelper helper) {
        BlockPos farmland = NEAREST.below();
        boolean[] watered = new boolean[1];
        // Not quite dry: bare dry farmland could turn to dirt before the first pulse.
        helper.setBlock(farmland, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 5));
        placePane(helper, GlassClimate.WET);
        helper.startSequence()
                .thenExecuteFor(TWO_PULSES, () -> {
                    assertSignal(helper, 0);
                    watered[0] |= helper.getBlockState(farmland).getValue(FarmlandBlock.MOISTURE) == FarmlandBlock.MAX_MOISTURE;
                })
                .thenExecute(() -> helper.assertTrue(watered[0], "the pane never watered the farmland"))
                .thenSucceed();
    }

    /** Losing the value would drop the signal on every reload, and fire whatever waits for the work to be done. */
    private static void survivesReload(GameTestHelper helper) {
        almostFullCauldron(helper);
        placePane(helper, GlassClimate.WET);
        helper.assertFalse(reload(helper).isWorking(), "an idle pane came back working");
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, ON))
                .thenExecute(() -> {
                    helper.assertTrue(reload(helper).isWorking(), "a working pane came back idle");
                    assertSignal(helper, ON);
                })
                .thenWaitUntil(() -> assertSignal(helper, 0))
                .thenSucceed();
    }

    private static void reachesComparator(GameTestHelper helper) {
        BlockPos comparator = PANE.south();
        almostFullCauldron(helper);
        placePane(helper, GlassClimate.WET);
        placeComparator(helper, comparator, Direction.NORTH);
        assertComparator(helper, comparator, 0);
        helper.startSequence()
                .thenWaitUntil(() -> assertComparator(helper, comparator, ON))
                .thenWaitUntil(() -> assertComparator(helper, comparator, 0))
                .thenSucceed();
    }

    /** Read through a solid block, the comparator isn't the pane's neighbour, so the pane has to tell it. */
    private static void dropsWhenPaneIsBroken(GameTestHelper helper) {
        BlockPos wall = PANE.south();
        BlockPos comparator = wall.south();
        helper.setBlock(wall, Blocks.STONE);
        // A whole floor to snow on: the signal can't end by itself during the test.
        placePane(helper, GlassClimate.COLD);
        placeComparator(helper, comparator, Direction.NORTH);
        helper.startSequence()
                .thenWaitUntil(() -> assertComparator(helper, comparator, ON))
                .thenExecute(() -> helper.destroyBlock(PANE))
                .thenExecuteAfter(5, () -> assertComparator(helper, comparator, 0))
                .thenSucceed();
    }

    /** The new climate hasn't done anything yet, so it can't inherit the old one's signal. */
    private static void offAfterClimateChange(GameTestHelper helper) {
        BlockPos comparator = PANE.south();
        long[] changed = new long[1];
        almostFullCauldron(helper);
        placePane(helper, GlassClimate.WET);
        placeComparator(helper, comparator, Direction.NORTH);
        helper.startSequence()
                .thenWaitUntil(() -> assertComparator(helper, comparator, ON))
                .thenExecute(() -> {
                    changed[0] = helper.getTick();
                    placePane(helper, GlassClimate.COLD);
                    assertSignal(helper, 0);
                })
                .thenExecuteAfter(5, () -> {
                    assertSignal(helper, 0);
                    assertComparator(helper, comparator, 0);
                })
                .thenWaitUntil(() -> assertSignal(helper, ON))
                .thenExecute(() -> helper.assertTrue(helper.getTick() - changed[0] > Pulse.PERIOD / 2,
                        "the signal came back before the next pulse"))
                .thenSucceed();
    }

    /**
     * The comparator beside the pane powers a block, and that block powers a sticky piston that pushes a stone in front of
     * the pane. Working closes the pane, being closed stops the work, and that opens it again.
     */
    private static void cyclesThroughOwnPiston(GameTestHelper helper) {
        BlockPos comparator = PANE.west();
        BlockPos powered = comparator.west();
        BlockPos piston = powered.north();
        BlockPos stone = piston.east();
        helper.setBlock(powered, Blocks.STONE);
        helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        helper.setBlock(stone, Blocks.STONE);
        placePane(helper, GlassClimate.COLD);
        placeComparator(helper, comparator, Direction.EAST);

        Runnable closed = () -> {
            assertSignal(helper, ON);
            helper.assertBlockPresent(Blocks.STONE, NEAREST);
        };
        Runnable open = () -> {
            assertSignal(helper, 0);
            helper.assertBlockPresent(Blocks.STONE, stone);
        };
        helper.startSequence()
                .thenWaitUntil(closed)
                .thenWaitUntil(open)
                .thenWaitUntil(closed)
                .thenWaitUntil(open)
                .thenSucceed();
    }

    // Helpers

    private static void placePane(GameTestHelper helper, GlassClimate climate) {
        helper.setBlock(PANE, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, Direction.NORTH)
                .setValue(DawnglassBlock.CLIMATE, climate));
    }

    /** A comparator faces the block it reads. */
    private static void placeComparator(GameTestHelper helper, BlockPos pos, Direction reads) {
        helper.setBlock(pos, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, reads));
    }

    private static void almostFullCauldron(GameTestHelper helper) {
        helper.setBlock(CAULDRON, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
    }

    private static void assertCauldron(GameTestHelper helper, int fill) {
        helper.assertBlockState(CAULDRON, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, fill));
    }

    /** The block's own answer, and the block entity behind it, from every side a comparator can stand on. */
    private static void assertSignal(GameTestHelper helper, int expected) {
        BlockState state = helper.getBlockState(PANE);
        helper.assertTrue(state.hasAnalogOutputSignal(), "a comparator can't read the pane");
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.assertValueEqual(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(PANE), side), expected,
                    "signal on the " + side + " side");
        }
        helper.assertValueEqual(helper.getBlockEntity(PANE, DawnglassBlockEntity.class).isWorking(), expected == ON, "working");
    }

    private static void assertComparator(GameTestHelper helper, BlockPos pos, int expected) {
        helper.assertValueEqual(helper.getBlockEntity(pos, ComparatorBlockEntity.class).getOutputSignal(), expected, "comparator output");
        helper.assertBlockProperty(pos, ComparatorBlock.POWERED, expected > 0);
    }

    /** Saves the pane, and puts a fresh one read from that save in its place. */
    private static DawnglassBlockEntity reload(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CompoundTag saved = helper.getBlockEntity(PANE, BlockEntity.class).saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(PANE), helper.getBlockState(PANE), saved, level.registryAccess());
        helper.assertTrue(loaded != null, "the saved pane could not be loaded");
        level.setBlockEntity(loaded);
        return helper.getBlockEntity(PANE, DawnglassBlockEntity.class);
    }
}
