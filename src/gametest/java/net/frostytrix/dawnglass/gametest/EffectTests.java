package net.frostytrix.dawnglass.gametest;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What each climate does. Most tests call the pulse directly and finish within one tick, so water has no time to flow
 * and placed panes have no time to act by themselves.
 *
 * <p>The pane under test stands on the floor at PANE and looks north: it reaches x 3 to 7, z 3 to 7, and up to y 3.
 */
final class EffectTests {
    private static final BlockPos PANE = new BlockPos(5, 1, 8);
    private static final Direction FRONT = Direction.NORTH;
    /** The first block the climate flows into. */
    private static final BlockPos NEAREST = new BlockPos(5, 1, 7);
    /** Across the room from PANE, looking back at it. */
    private static final BlockPos OTHER_PANE = new BlockPos(5, 1, 2);
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);

    private EffectTests() {
    }

    static void addTo(TestIndex index) {
        index.test("cold_snows_one_layer_per_pulse", EffectTests::coldSnowsOneLayerPerPulse, 20);
        index.test("cold_freezes_water_before_snowing", EffectTests::coldFreezesWaterBeforeSnowing, 20);
        index.test("cold_leaves_other_water_alone", EffectTests::coldLeavesOtherWaterAlone, 20);
        index.test("bright_light_stops_freezing", EffectTests::brightLightStopsFreezing, 200);
        index.test("bright_light_stops_snow", EffectTests::brightLightStopsSnow, 200);
        index.test("wall_blocks_climate", EffectTests::wallBlocksClimate, 20);
        index.test("wet_waters_all_farmland_for_free", EffectTests::wetWatersAllFarmlandForFree, 20);
        index.test("wet_fills_cauldron", EffectTests::wetFillsCauldron, 20);
        index.test("dry_dries_sponge_then_mud", EffectTests::dryDriesSpongeThenMud, 20);
        index.test("dry_skips_sponge_beside_water", EffectTests::drySkipsSpongeBesideWater, 20);
        index.test("mixed_fills_empty_cauldron_with_powder_snow", EffectTests::mixedFillsEmptyCauldron, 20);
        index.test("mixed_works_from_either_pane", EffectTests::mixedWorksFromEitherPane, 20);
        index.test("wet_first_cauldron_still_ends_as_powder_snow", EffectTests::wetFirstStillEndsAsPowderSnow, 20);
        index.test("mixed_needs_both_climates_to_reach", EffectTests::mixedNeedsBothToReach, 20);
        index.test("clear_does_nothing", EffectTests::clearDoesNothing, 20);
        index.test("pulse_never_loads_a_chunk", EffectTests::pulseNeverLoadsAChunk, 20);
        index.test("watering_alone_is_not_a_change", EffectTests::wateringAloneIsNotAChange, 20);
        index.test("pulse_works_downwards", EffectTests::pulseWorksDownwards, 20);
        index.test("reaches_needs_the_right_climate_in_reach", EffectTests::reachesNeedsTheRightClimate, 20);
        index.test("placed_pane_works_by_itself", EffectTests::placedPaneWorksByItself, 300);
    }

    private static void coldSnowsOneLayerPerPulse(GameTestHelper helper) {
        for (int pulse = 1; pulse <= 3; pulse++) {
            changes(helper, Climate.COLD);
            helper.assertValueEqual(count(helper, Blocks.SNOW), pulse, "snow layers after " + pulse + " pulses");
            helper.assertBlockPresent(Blocks.SNOW, NEAREST);
        }
        for (int pulse = 4; pulse <= 25; pulse++) {
            changes(helper, Climate.COLD);
        }
        changesNothing(helper, Climate.COLD);
        helper.assertValueEqual(count(helper, Blocks.SNOW), 25, "snow layers on a full floor");
        helper.assertBlockState(NEAREST, Blocks.SNOW.defaultBlockState());
        helper.succeed();
    }

    private static void coldFreezesWaterBeforeSnowing(GameTestHelper helper) {
        BlockPos near = new BlockPos(5, 1, 5);
        BlockPos far = new BlockPos(5, 1, 3);
        helper.setBlock(near, Blocks.WATER);
        helper.setBlock(far, Blocks.WATER);

        changes(helper, Climate.COLD);
        helper.assertBlockPresent(Blocks.ICE, near);
        helper.assertBlockPresent(Blocks.WATER, far);
        changes(helper, Climate.COLD);
        helper.assertBlockPresent(Blocks.ICE, far);
        helper.assertValueEqual(count(helper, Blocks.SNOW), 0, "snow layers while there was water to freeze");
        changes(helper, Climate.COLD);
        helper.assertBlockPresent(Blocks.SNOW, NEAREST);
        helper.succeed();
    }

    /** Waterlogged, flowing and covered water don't freeze. */
    private static void coldLeavesOtherWaterAlone(GameTestHelper helper) {
        BlockPos waterlogged = new BlockPos(4, 1, 6);
        BlockPos flowing = new BlockPos(6, 1, 6);
        BlockPos covered = new BlockPos(5, 1, 4);
        BlockState slab = Blocks.STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true);
        BlockState stream = Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 3);
        helper.setBlock(waterlogged, slab);
        helper.setBlock(flowing, stream);
        helper.setBlock(covered.above(), Blocks.STONE);
        helper.setBlock(covered, Blocks.WATER);

        pulseUntilDone(helper, Climate.COLD);
        helper.assertBlockState(waterlogged, slab);
        helper.assertBlockState(flowing, stream);
        helper.assertBlockPresent(Blocks.WATER, covered);
        helper.assertValueEqual(count(helper, Blocks.ICE), 0, "ice");
        helper.succeed();
    }

    private static void brightLightStopsFreezing(GameTestHelper helper) {
        BlockPos water = new BlockPos(5, 1, 5);
        BlockPos lamp = new BlockPos(5, 0, 5);
        // A basin, so the water stays put while the light spreads.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(water.relative(side), Blocks.STONE);
        }
        helper.setBlock(lamp, Blocks.SEA_LANTERN);
        helper.setBlock(water, Blocks.WATER);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(blockLight(helper, water) >= 10, "the lamp hasn't lit the water yet"))
                .thenExecute(() -> {
                    changesNothingAt(helper, water);
                    helper.setBlock(lamp, Blocks.STONE);
                })
                .thenWaitUntil(() -> helper.assertTrue(blockLight(helper, water) < 10, "the water is still lit"))
                .thenExecute(() -> {
                    changes(helper, Climate.COLD);
                    helper.assertBlockPresent(Blocks.ICE, water);
                })
                .thenSucceed();
    }

    private static void changesNothingAt(GameTestHelper helper, BlockPos pos) {
        BlockState before = helper.getBlockState(pos);
        pulse(helper, Climate.COLD);
        helper.assertBlockState(pos, before);
    }

    private static void brightLightStopsSnow(GameTestHelper helper) {
        BlockPos lamp = new BlockPos(5, 0, 7);
        helper.setBlock(lamp, Blocks.SEA_LANTERN);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(blockLight(helper, NEAREST) >= 10, "the lamp hasn't lit the floor yet"))
                .thenExecute(() -> {
                    pulseUntilDone(helper, Climate.COLD);
                    helper.assertBlockPresent(Blocks.AIR, NEAREST);
                })
                .thenSucceed();
    }

    private static void wallBlocksClimate(GameTestHelper helper) {
        BlockPos water = new BlockPos(5, 1, 4);
        BlockPos hole = new BlockPos(5, 1, 6);
        for (int x = 3; x <= 7; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
            }
        }
        helper.setBlock(water, Blocks.WATER);

        pulseUntilDone(helper, Climate.COLD);
        helper.assertBlockPresent(Blocks.WATER, water);
        helper.assertValueEqual(count(helper, Blocks.SNOW), 5, "snow layers on this side of the wall");

        helper.setBlock(hole, Blocks.AIR);
        changes(helper, Climate.COLD);
        helper.assertBlockPresent(Blocks.ICE, water);
        helper.succeed();
    }

    private static void wetWatersAllFarmlandForFree(GameTestHelper helper) {
        BlockPos outside = new BlockPos(5, 0, 2);
        helper.setBlock(outside, Blocks.FARMLAND);
        for (BlockPos floor : BlockPos.betweenClosed(3, 0, 3, 7, 0, 7)) {
            helper.setBlock(floor, Blocks.FARMLAND);
        }
        helper.setBlock(MIDDLE, Blocks.CAULDRON);

        changes(helper, Climate.WET);
        for (BlockPos floor : BlockPos.betweenClosed(3, 0, 3, 7, 0, 7)) {
            helper.assertBlockProperty(floor, FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
        }
        helper.assertBlockProperty(outside, FarmlandBlock.MOISTURE, 0);
        // Watering didn't use up the pulse.
        cauldronHolds(helper, Blocks.WATER_CAULDRON, 1);
        helper.succeed();
    }

    private static void wateringAloneIsNotAChange(GameTestHelper helper) {
        BlockPos farmland = NEAREST.below();
        helper.setBlock(farmland, Blocks.FARMLAND);
        changesNothing(helper, Climate.WET);
        helper.assertBlockProperty(farmland, FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
        helper.succeed();
    }

    private static void pulseWorksDownwards(GameTestHelper helper) {
        BlockPos ceiling = MIDDLE.above(3);
        for (int pulse = 1; pulse <= 25; pulse++) {
            helper.assertTrue(ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(ceiling), Direction.DOWN, Climate.COLD),
                    "pulse " + pulse + " should have snowed on the floor below");
            helper.assertBlockPresent(Blocks.SNOW, MIDDLE);
        }
        helper.assertFalse(ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(ceiling), Direction.DOWN, Climate.COLD),
                "the floor below was already covered");
        helper.assertValueEqual(count(helper, Blocks.SNOW), 25, "snow layers below the pane");
        helper.succeed();
    }

    private static void reachesNeedsTheRightClimate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos target = helper.absolutePos(MIDDLE);
        helper.assertFalse(ClimateEffects.reaches(level, target, Climate.COLD), "reached without a pane");
        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.COLD);
        helper.assertTrue(ClimateEffects.reaches(level, target, Climate.COLD), "the cold pane should reach");
        helper.assertFalse(ClimateEffects.reaches(level, target, Climate.DRY), "a cold pane counted as dry");
        placePane(helper, OTHER_PANE, Direction.NORTH, GlassClimate.COLD);
        helper.assertFalse(ClimateEffects.reaches(level, target, Climate.COLD), "reached by a pane looking away");
        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.CLEAR);
        helper.assertFalse(ClimateEffects.reaches(level, target, Climate.CLEAR), "a clear pane has no climate to reach with");
        helper.succeed();
    }

    private static void wetFillsCauldron(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.CAULDRON);
        for (int fill = 1; fill <= 3; fill++) {
            changes(helper, Climate.WET);
            cauldronHolds(helper, Blocks.WATER_CAULDRON, fill);
        }
        changesNothing(helper, Climate.WET);
        helper.succeed();
    }

    private static void dryDriesSpongeThenMud(GameTestHelper helper) {
        BlockPos mud = new BlockPos(5, 0, 7);
        BlockPos sponge = new BlockPos(5, 1, 4);
        helper.setBlock(mud, Blocks.MUD);
        helper.setBlock(sponge, Blocks.WET_SPONGE);

        changes(helper, Climate.DRY);
        helper.assertBlockPresent(Blocks.SPONGE, sponge);
        helper.assertBlockPresent(Blocks.MUD, mud);
        changes(helper, Climate.DRY);
        helper.assertBlockPresent(Blocks.CLAY, mud);
        changesNothing(helper, Climate.DRY);
        helper.succeed();
    }

    private static void drySkipsSpongeBesideWater(GameTestHelper helper) {
        BlockPos soaking = new BlockPos(6, 1, 6);
        BlockPos free = new BlockPos(4, 1, 4);
        helper.setBlock(soaking, Blocks.WET_SPONGE);
        helper.setBlock(soaking.east(), Blocks.WATER);
        helper.setBlock(free, Blocks.WET_SPONGE);

        changes(helper, Climate.DRY);
        helper.assertBlockPresent(Blocks.WET_SPONGE, soaking);
        helper.assertBlockPresent(Blocks.SPONGE, free);
        changesNothing(helper, Climate.DRY);
        helper.succeed();
    }

    private static void mixedFillsEmptyCauldron(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.CAULDRON);
        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.WET);
        for (int fill = 1; fill <= 3; fill++) {
            changes(helper, Climate.COLD);
            cauldronHolds(helper, Blocks.POWDER_SNOW_CAULDRON, fill);
        }
        helper.assertValueEqual(count(helper, Blocks.SNOW), 0, "snow layers while the cauldron was filling");
        // Full: the cold pane moves on to its next row.
        changes(helper, Climate.COLD);
        cauldronHolds(helper, Blocks.POWDER_SNOW_CAULDRON, 3);
        helper.assertValueEqual(count(helper, Blocks.SNOW), 1, "snow layers once the cauldron was full");
        helper.succeed();
    }

    private static void mixedWorksFromEitherPane(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.CAULDRON);
        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.COLD);
        for (int fill = 1; fill <= 3; fill++) {
            changes(helper, Climate.WET);
            cauldronHolds(helper, Blocks.POWDER_SNOW_CAULDRON, fill);
        }
        changesNothing(helper, Climate.WET);
        helper.succeed();
    }

    private static void wetFirstStillEndsAsPowderSnow(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.CAULDRON);
        changes(helper, Climate.WET);
        changes(helper, Climate.WET);
        cauldronHolds(helper, Blocks.WATER_CAULDRON, 2);

        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.COLD);
        changes(helper, Climate.WET);
        cauldronHolds(helper, Blocks.POWDER_SNOW_CAULDRON, 2);
        changes(helper, Climate.WET);
        cauldronHolds(helper, Blocks.POWDER_SNOW_CAULDRON, 3);
        helper.succeed();
    }

    private static void mixedNeedsBothToReach(GameTestHelper helper) {
        BlockState water = Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2);
        helper.setBlock(MIDDLE, water);

        // No other pane.
        pulse(helper, Climate.COLD);
        helper.assertBlockState(MIDDLE, water);
        // Close, but looking away.
        placePane(helper, OTHER_PANE, Direction.NORTH, GlassClimate.WET);
        pulse(helper, Climate.COLD);
        helper.assertBlockState(MIDDLE, water);
        // Looking at it, but the same climate.
        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.COLD);
        pulse(helper, Climate.COLD);
        helper.assertBlockState(MIDDLE, water);
        // Looking at it, but through a block.
        placePane(helper, OTHER_PANE, Direction.SOUTH, GlassClimate.WET);
        helper.setBlock(OTHER_PANE.south(), Blocks.STONE);
        pulse(helper, Climate.COLD);
        helper.assertBlockState(MIDDLE, water);
        // Nothing in the way.
        helper.setBlock(OTHER_PANE.south(), Blocks.AIR);
        pulse(helper, Climate.COLD);
        cauldronHolds(helper, Blocks.POWDER_SNOW_CAULDRON, 2);
        helper.succeed();
    }

    private static void clearDoesNothing(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.CAULDRON);
        changesNothing(helper, Climate.CLEAR);
        helper.assertBlockPresent(Blocks.CAULDRON, MIDDLE);
        helper.succeed();
    }

    private static void pulseNeverLoadsAChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(PANE).offset(100_000, 0, 0);
        helper.assertFalse(isLoaded(level, far), "the far chunk was loaded before the test");
        for (Climate climate : Climate.values()) {
            helper.assertFalse(ClimateEffects.pulse(level, far, FRONT, climate), climate + " changed an unloaded chunk");
        }
        helper.assertFalse(ClimateEffects.reaches(level, far, Climate.COLD), "a pane reached an unloaded chunk");
        helper.assertFalse(isLoaded(level, far), "the pulse or the search for panes loaded a chunk");
        helper.succeed();
    }

    private static boolean isLoaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ())) != null;
    }

    private static void placedPaneWorksByItself(GameTestHelper helper) {
        placePane(helper, PANE, FRONT, GlassClimate.COLD);
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.SNOW, NEAREST));
    }

    // Helpers

    private static boolean pulse(GameTestHelper helper, Climate climate) {
        return ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(PANE), FRONT, climate);
    }

    private static void changes(GameTestHelper helper, Climate climate) {
        helper.assertTrue(pulse(helper, climate), "the " + climate + " pulse should have changed something");
    }

    private static void changesNothing(GameTestHelper helper, Climate climate) {
        helper.assertFalse(pulse(helper, climate), "the " + climate + " pulse should have changed nothing");
    }

    /** A reach holds 125 blocks, so more pulses than that means it never settles. */
    private static void pulseUntilDone(GameTestHelper helper, Climate climate) {
        for (int pulse = 0; pulse <= 125; pulse++) {
            if (!pulse(helper, climate)) {
                return;
            }
        }
        helper.fail("the " + climate + " pane never ran out of things to change");
    }

    private static void placePane(GameTestHelper helper, BlockPos pos, Direction facing, GlassClimate climate) {
        helper.setBlock(pos, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate));
    }

    private static void cauldronHolds(GameTestHelper helper, Block filled, int fill) {
        helper.assertBlockState(MIDDLE, filled.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, fill));
    }

    private static int blockLight(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos));
    }

    /** How many of this block stand in the room, above the floor. */
    private static int count(GameTestHelper helper, Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 10, 7, 10)) {
            if (helper.getBlockState(pos).is(block)) {
                count++;
            }
        }
        return count;
    }
}
