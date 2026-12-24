package net.frostytrix.dawnglass.gametest;

import java.util.List;
import java.util.function.Consumer;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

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
        index.test("salted_sets_all_concrete_at_once", EffectTests::saltedSetsAllConcrete, 20);
        index.test("salted_sets_every_colour", EffectTests::saltedSetsEveryColour, 20);
        index.test("salted_ages_the_least_aged_copper_first", EffectTests::saltedAgesLeastAgedFirst, 20);
        index.test("salted_does_both_jobs_in_one_pulse", EffectTests::saltedDoesBothJobs, 20);
        index.test("salted_keeps_a_stairs_shape", EffectTests::saltedKeepsShape, 20);
        index.test("salted_ages_both_halves_of_a_door", EffectTests::saltedAgesDoor, 20);
        index.test("salted_ages_a_double_chest_and_keeps_its_items", EffectTests::saltedAgesDoubleChest, 20);
        index.test("salted_waits_for_an_open_chest", EffectTests::saltedWaitsForOpenChest, 20);
        index.test("salted_leaves_other_copper_alone", EffectTests::saltedLeavesOtherCopperAlone, 20);
        index.test("other_climates_leave_powder_and_copper_alone", EffectTests::othersLeavePowderAndCopperAlone, 20);
        index.test("wet_puts_out_fire_in_reach", EffectTests::wetPutsOutFire, 20);
        index.test("wet_puts_out_fire_behind_a_wall", EffectTests::wetPutsOutFireBehindWall, 20);
        index.test("wet_leaves_lasting_fire_alone", EffectTests::wetLeavesLastingFireAlone, 20);
        index.test("wet_leaves_fire_that_cannot_spread", EffectTests::wetLeavesFireThatCannotSpread, 20);
        index.test("wet_puts_out_a_burning_player", EffectTests::wetPutsOutPlayer, 20);
        index.test("wet_leaves_burning_mobs_alone", EffectTests::wetLeavesBurningMobs, 20);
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

    // Salted

    private static void saltedSetsAllConcrete(GameTestHelper helper) {
        BlockPos outside = new BlockPos(5, 1, 2);
        List<BlockPos> wall = List.of(new BlockPos(3, 1, 3), new BlockPos(3, 2, 3), new BlockPos(7, 1, 6));
        Block powder = Blocks.CONCRETE_POWDER.pick(DyeColor.RED);
        helper.setBlock(outside, powder);
        wall.forEach(pos -> helper.setBlock(pos, powder));

        changes(helper, Climate.SALTED);
        for (BlockPos pos : wall) {
            helper.assertBlockPresent(Blocks.CONCRETE.pick(DyeColor.RED), pos);
        }
        helper.assertBlockPresent(powder, outside);
        changesNothing(helper, Climate.SALTED);
        helper.succeed();
    }

    private static void saltedSetsEveryColour(GameTestHelper helper) {
        for (DyeColor colour : DyeColor.values()) {
            helper.setBlock(NEAREST, Blocks.CONCRETE_POWDER.pick(colour));
            changes(helper, Climate.SALTED);
            helper.assertBlockPresent(Blocks.CONCRETE.pick(colour), NEAREST);
        }
        helper.succeed();
    }

    private static void saltedAgesLeastAgedFirst(GameTestHelper helper) {
        var copper = Blocks.COPPER_BLOCK.weathering();
        BlockPos near = new BlockPos(4, 1, 6);
        BlockPos far = new BlockPos(5, 1, 3);
        helper.setBlock(near, copper.exposed());
        helper.setBlock(far, copper.unaffected());

        changes(helper, Climate.SALTED);
        helper.assertBlockPresent(copper.exposed(), near);
        helper.assertBlockPresent(copper.exposed(), far);
        // Equals: the nearest first.
        changes(helper, Climate.SALTED);
        helper.assertBlockPresent(copper.weathered(), near);
        helper.assertBlockPresent(copper.exposed(), far);
        for (int pulse = 1; pulse <= 3; pulse++) {
            changes(helper, Climate.SALTED);
        }
        helper.assertBlockPresent(copper.oxidized(), near);
        helper.assertBlockPresent(copper.oxidized(), far);
        changesNothing(helper, Climate.SALTED);
        helper.succeed();
    }

    private static void saltedDoesBothJobs(GameTestHelper helper) {
        BlockPos copper = new BlockPos(4, 1, 5);
        BlockPos powder = new BlockPos(6, 1, 5);
        helper.setBlock(copper, Blocks.COPPER_BLOCK.weathering().unaffected());
        helper.setBlock(powder, Blocks.CONCRETE_POWDER.pick(DyeColor.WHITE));
        changes(helper, Climate.SALTED);
        helper.assertBlockPresent(Blocks.COPPER_BLOCK.weathering().exposed(), copper);
        helper.assertBlockPresent(Blocks.CONCRETE.pick(DyeColor.WHITE), powder);
        helper.succeed();
    }

    private static void saltedKeepsShape(GameTestHelper helper) {
        BlockState stairs = Blocks.CUT_COPPER_STAIRS.weathering().unaffected().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                .setValue(BlockStateProperties.HALF, Half.TOP);
        helper.setBlock(MIDDLE, stairs);
        changes(helper, Climate.SALTED);
        helper.assertBlockState(MIDDLE, Blocks.CUT_COPPER_STAIRS.weathering().exposed().withPropertiesOf(stairs));
        helper.succeed();
    }

    private static void saltedAgesDoor(GameTestHelper helper) {
        var doors = Blocks.COPPER_DOOR.weathering();
        BlockState lower = doors.unaffected().defaultBlockState().setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        ServerLevel level = helper.getLevel();
        // As a player's placing does: no neighbour looks before both halves stand.
        level.setBlock(helper.absolutePos(MIDDLE), lower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(helper.absolutePos(MIDDLE.above()), upper, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (Block stage : List.of(doors.exposed(), doors.weathered(), doors.oxidized())) {
            changes(helper, Climate.SALTED);
            helper.assertBlockState(MIDDLE, stage.withPropertiesOf(lower));
            helper.assertBlockState(MIDDLE.above(), stage.withPropertiesOf(upper));
        }
        changesNothing(helper, Climate.SALTED);
        helper.succeed();
    }

    private static void saltedAgesDoubleChest(GameTestHelper helper) {
        BlockPos other = placeDoubleChest(helper);
        chest(helper, MIDDLE).setItem(0, new ItemStack(Items.DIAMOND, 3));
        chest(helper, other).setItem(5, new ItemStack(Items.EMERALD, 7));

        changes(helper, Climate.SALTED);
        for (BlockPos pos : List.of(MIDDLE, other)) {
            helper.assertBlockPresent(Blocks.COPPER_CHEST.weathering().exposed(), pos);
        }
        helper.assertBlockProperty(MIDDLE, ChestBlock.TYPE, ChestType.LEFT);
        helper.assertBlockProperty(other, ChestBlock.TYPE, ChestType.RIGHT);
        helper.assertValueEqual(chest(helper, MIDDLE).getItem(0).getCount(), 3, "diamonds in one half");
        helper.assertValueEqual(chest(helper, other).getItem(5).getCount(), 7, "emeralds in the other half");
        helper.succeed();
    }

    private static void saltedWaitsForOpenChest(GameTestHelper helper) {
        BlockPos other = placeDoubleChest(helper);
        withPlayer(helper, MIDDLE.south(), player -> {
            // Only the other half is looked into: the pair has to wait all the same.
            player.openMenu(chest(helper, other));
            helper.assertFalse(chest(helper, other).getEntitiesWithContainerOpen().isEmpty(), "the chest should be open");
            changesNothing(helper, Climate.SALTED);
            player.closeContainer();
            changes(helper, Climate.SALTED);
            helper.assertBlockPresent(Blocks.COPPER_CHEST.weathering().exposed(), MIDDLE);
        });
        helper.succeed();
    }

    private static void saltedLeavesOtherCopperAlone(GameTestHelper helper) {
        List<Block> untouched = List.of(
                Blocks.COPPER_BULB.weathering().unaffected(),
                Blocks.COPPER_GOLEM_STATUE.weathering().unaffected(),
                Blocks.COPPER_BLOCK.waxed().unaffected(),
                Blocks.COPPER_CHEST.waxed().exposed(),
                Blocks.COPPER_BLOCK.weathering().oxidized());
        for (Block block : untouched) {
            helper.setBlock(MIDDLE, block);
            BlockState before = helper.getBlockState(MIDDLE);
            changesNothing(helper, Climate.SALTED);
            helper.assertBlockState(MIDDLE, before);
        }
        helper.succeed();
    }

    private static void othersLeavePowderAndCopperAlone(GameTestHelper helper) {
        BlockPos copper = new BlockPos(4, 1, 5);
        BlockPos powder = new BlockPos(6, 1, 5);
        Block white = Blocks.CONCRETE_POWDER.pick(DyeColor.WHITE);
        helper.setBlock(copper, Blocks.COPPER_BLOCK.weathering().unaffected());
        helper.setBlock(powder, white);
        for (Climate climate : Climate.values()) {
            if (climate != Climate.SALTED) {
                pulse(helper, climate);
                helper.assertBlockPresent(Blocks.COPPER_BLOCK.weathering().unaffected(), copper);
                helper.assertBlockPresent(white, powder);
            }
        }
        changesNothing(helper, Climate.HUSHED);
        changesNothing(helper, Climate.STILLED);
        helper.succeed();
    }

    /** Two halves facing north, the left one at MIDDLE. Returns where the right one stands. */
    private static BlockPos placeDoubleChest(GameTestHelper helper) {
        BlockState left = Blocks.COPPER_CHEST.weathering().unaffected().defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, ChestType.LEFT);
        BlockPos other = ChestBlock.getConnectedBlockPos(MIDDLE, left);
        ServerLevel level = helper.getLevel();
        level.setBlock(helper.absolutePos(MIDDLE), left, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(helper.absolutePos(other), left.setValue(ChestBlock.TYPE, ChestType.RIGHT),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return other;
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, ChestBlockEntity.class);
    }

    // Fire

    private static void wetPutsOutFire(GameTestHelper helper) {
        BlockPos onWood = new BlockPos(4, 1, 5);
        BlockPos onStone = new BlockPos(7, 1, 3);
        BlockPos outside = new BlockPos(9, 1, 5);
        helper.setBlock(onWood.below(), Blocks.OAK_PLANKS);
        List.of(onWood, onStone, outside).forEach(pos -> helper.setBlock(pos, Blocks.FIRE));
        withFireSpread(helper, -1, () -> putOutFire(helper));
        helper.assertBlockPresent(Blocks.AIR, onWood);
        helper.assertBlockPresent(Blocks.AIR, onStone);
        helper.assertBlockPresent(Blocks.FIRE, outside);
        helper.assertBlockPresent(Blocks.OAK_PLANKS, onWood.below());
        helper.succeed();
    }

    private static void wetPutsOutFireBehindWall(GameTestHelper helper) {
        BlockPos onTheWall = new BlockPos(5, 1, 5);
        BlockPos furtherOut = new BlockPos(5, 1, 4);
        for (BlockPos wall : BlockPos.betweenClosed(3, 1, 6, 7, 3, 6)) {
            helper.setBlock(wall, Blocks.OAK_PLANKS);
        }
        helper.setBlock(onTheWall, Blocks.FIRE);
        helper.setBlock(furtherOut, Blocks.FIRE);
        withFireSpread(helper, -1, () -> putOutFire(helper));
        helper.assertBlockPresent(Blocks.AIR, onTheWall);
        helper.assertBlockPresent(Blocks.FIRE, furtherOut);
        helper.succeed();
    }

    private static void wetLeavesLastingFireAlone(GameTestHelper helper) {
        BlockPos netherrack = new BlockPos(4, 1, 5);
        BlockPos soul = new BlockPos(6, 1, 5);
        BlockPos campfire = new BlockPos(5, 1, 4);
        helper.setBlock(netherrack.below(), Blocks.NETHERRACK);
        helper.setBlock(netherrack, Blocks.FIRE);
        helper.setBlock(soul.below(), Blocks.SOUL_SAND);
        helper.setBlock(soul, Blocks.SOUL_FIRE);
        helper.setBlock(campfire, Blocks.CAMPFIRE);
        withFireSpread(helper, -1, () -> putOutFire(helper));
        helper.assertBlockPresent(Blocks.FIRE, netherrack);
        helper.assertBlockPresent(Blocks.SOUL_FIRE, soul);
        helper.assertBlockProperty(campfire, CampfireBlock.LIT, true);
        helper.succeed();
    }

    private static void wetLeavesFireThatCannotSpread(GameTestHelper helper) {
        helper.setBlock(MIDDLE, Blocks.FIRE);
        withFireSpread(helper, 0, () -> putOutFire(helper));
        helper.assertBlockPresent(Blocks.FIRE, MIDDLE);
        helper.succeed();
    }

    private static void wetPutsOutPlayer(GameTestHelper helper) {
        withPlayer(helper, new BlockPos(9, 1, 5), player -> {
            player.setRemainingFireTicks(100);
            putOutFire(helper);
            helper.assertTrue(player.isOnFire(), "a player outside the reach should burn on");
            player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
            putOutFire(helper);
            helper.assertFalse(player.isOnFire(), "a player in reach should be put out");
        });
        helper.succeed();
    }

    private static void wetLeavesBurningMobs(GameTestHelper helper) {
        for (EntityType<? extends Mob> type : List.of(EntityTypes.ZOMBIE, EntityTypes.COW)) {
            Mob mob = helper.spawn(type, MIDDLE);
            mob.setRemainingFireTicks(100);
            putOutFire(helper);
            helper.assertTrue(mob.isOnFire(), mob.getType() + " should burn on");
        }
        helper.succeed();
    }

    private static void putOutFire(GameTestHelper helper) {
        ClimateEffects.putOutFire(helper.getLevel(), helper.absolutePos(PANE), FRONT);
    }

    /** Fire only spreads near players, and there are none here. -1 lets it spread everywhere, 0 nowhere. */
    private static void withFireSpread(GameTestHelper helper, int radius, Runnable action) {
        ServerLevel level = helper.getLevel();
        int before = level.getGameRules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
        level.getGameRules().set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, radius, level.getServer());
        try {
            action.run();
        } finally {
            level.getGameRules().set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, before, level.getServer());
        }
    }

    // Helpers

    /** A player who really is in the level, and leaves it before the tick ends. */
    @SuppressWarnings("removal")
    static void withPlayer(GameTestHelper helper, BlockPos pos, Consumer<ServerPlayer> action) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(pos)));
            action.accept(player);
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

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
