package net.frostytrix.dawnglass.gametest;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.frostytrix.dawnglass.core.Dawn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/** How a pane is placed, and how it takes a climate at dawn. */
final class CollectingTests {
    private static final BlockPos PANE = new BlockPos(5, 1, 5);
    private static final BlockPos ROOF = PANE.above(4);

    /** The morning of the tenth day, so tests can also go back. */
    static final long TODAY = 10 * Dawn.DAY + 1000;
    static final long TOMORROW = TODAY + Dawn.DAY;

    /** Longer than a pane waits between two looks at the clock, with room for light to settle. */
    static final int A_WHILE = 30;

    private CollectingTests() {
    }

    static void addTo(TestIndex index) {
        index.alone("snowy_place_gives_cold", helper -> dawnGives(helper, Biomes.SNOWY_PLAINS, GlassClimate.COLD), 200);
        index.alone("swamp_gives_wet", helper -> dawnGives(helper, Biomes.SWAMP, GlassClimate.WET), 200);
        index.alone("desert_gives_dry", helper -> dawnGives(helper, Biomes.DESERT, GlassClimate.DRY), 200);
        index.alone("plains_give_nothing", helper -> dawnGives(helper, Biomes.PLAINS, GlassClimate.CLEAR), 200);
        // Hot and rainless like a desert: only the missing sky keeps a Nether biome from giving a climate.
        index.alone("nether_gives_nothing", helper -> dawnUnderRoofGives(helper, Biomes.NETHER_WASTES,
                Blocks.NETHERRACK.defaultBlockState(), GlassClimate.CLEAR), 200);
        index.alone("glass_roof_lets_it_learn",
                helper -> dawnUnderRoofGives(helper, Biomes.SWAMP, Blocks.GLASS.defaultBlockState(), GlassClimate.WET), 200);
        // Leaves only dim sky light by one level, but a pane needs all of it. Persistent ones don't decay during the test.
        index.alone("leaves_block_learning", helper -> dawnUnderRoofGives(helper, Biomes.SWAMP,
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), GlassClimate.CLEAR), 200);
        index.alone("roof_blocks_learning", CollectingTests::roofBlocksLearning, 300);
        index.alone("nothing_before_dawn", CollectingTests::nothingBeforeDawn, 200);
        index.alone("learns_only_once", CollectingTests::learnsOnlyOnce, 300);
        index.alone("dawn_passed_while_away", CollectingTests::dawnPassedWhileAway, 200);
        index.alone("clock_turned_back", CollectingTests::clockTurnedBack, 300);
        index.test("front_faces_the_player", CollectingTests::frontFacesThePlayer, 40);
        index.test("placing_time_is_saved", CollectingTests::placingTimeIsSaved, 60);
    }

    private static void dawnGives(GameTestHelper helper, ResourceKey<Biome> biome, GlassClimate expected) {
        dawnUnderRoofGives(helper, biome, Blocks.AIR.defaultBlockState(), expected);
    }

    /** Also checks that the climate announced before dawn, which the pane's signs show, is the one it then takes. */
    private static void dawnUnderRoofGives(GameTestHelper helper, ResourceKey<Biome> biome, BlockState roof,
            GlassClimate expected) {
        prepare(helper, biome);
        buildRoof(helper, roof);
        placeClear(helper);
        helper.startSequence()
                .thenExecuteAfter(A_WHILE, () -> {
                    assertClimate(helper, GlassClimate.CLEAR);
                    assertAnnounced(helper, expected);
                    helper.setTime(TOMORROW);
                })
                .thenExecuteAfter(A_WHILE, () -> {
                    assertClimate(helper, expected);
                    helper.assertTrue(pane(helper).placedAt() >= TOMORROW, "The pane should count from the new dawn");
                })
                .thenSucceed();
    }

    /** A dawn under a roof is spent: opening the roof later that day gives nothing, the next dawn does. */
    private static void roofBlocksLearning(GameTestHelper helper) {
        prepare(helper, Biomes.SWAMP);
        buildRoof(helper, Blocks.STONE.defaultBlockState());
        placeClear(helper);
        helper.startSequence()
                .thenExecuteAfter(A_WHILE, () -> {
                    assertAnnounced(helper, GlassClimate.CLEAR);
                    helper.setTime(TOMORROW);
                })
                .thenExecuteAfter(A_WHILE, () -> {
                    assertClimate(helper, GlassClimate.CLEAR);
                    helper.setBlock(ROOF, Blocks.AIR);
                })
                .thenExecuteAfter(A_WHILE, () -> {
                    assertClimate(helper, GlassClimate.CLEAR);
                    assertAnnounced(helper, GlassClimate.WET);
                    helper.setTime(TOMORROW + Dawn.DAY);
                })
                .thenExecuteAfter(A_WHILE, () -> assertClimate(helper, GlassClimate.WET))
                .thenSucceed();
    }

    private static void nothingBeforeDawn(GameTestHelper helper) {
        prepare(helper, Biomes.SWAMP);
        placeClear(helper);
        helper.startSequence()
                // Late in the same night, with enough ticks left not to reach morning during the test.
                .thenExecuteAfter(A_WHILE, () -> helper.setTime(11 * Dawn.DAY - 1000))
                .thenExecuteAfter(A_WHILE, () -> assertClimate(helper, GlassClimate.CLEAR))
                .thenSucceed();
    }

    private static void learnsOnlyOnce(GameTestHelper helper) {
        prepare(helper, Biomes.SWAMP);
        placeClear(helper);
        helper.startSequence()
                .thenExecuteAfter(A_WHILE, () -> helper.setTime(TOMORROW))
                .thenExecuteAfter(A_WHILE, () -> {
                    assertClimate(helper, GlassClimate.WET);
                    helper.setBiome(Biomes.DESERT);
                    helper.setTime(TOMORROW + Dawn.DAY);
                })
                .thenExecuteAfter(A_WHILE, () -> assertClimate(helper, GlassClimate.WET))
                .thenSucceed();
    }

    /** Saves the pane, moves the clock while the pane doesn't exist, then loads it: what an unloaded chunk goes through. */
    private static void dawnPassedWhileAway(GameTestHelper helper) {
        prepare(helper, Biomes.SWAMP);
        placeClear(helper);
        helper.startSequence()
                .thenExecuteAfter(A_WHILE, () -> {
                    CompoundTag saved = pane(helper).saveWithFullMetadata(helper.getLevel().registryAccess());
                    helper.setBlock(PANE, Blocks.AIR);
                    helper.setTime(TOMORROW);
                    placeClear(helper);
                    pane(helper).loadWithComponents(
                            TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
                })
                .thenExecuteAfter(A_WHILE, () -> assertClimate(helper, GlassClimate.WET))
                .thenSucceed();
    }

    private static void clockTurnedBack(GameTestHelper helper) {
        long earlier = TODAY - 5 * Dawn.DAY;
        prepare(helper, Biomes.SWAMP);
        placeClear(helper);
        helper.startSequence()
                .thenExecuteAfter(A_WHILE, () -> helper.setTime(earlier))
                .thenExecuteAfter(A_WHILE, () -> {
                    assertClimate(helper, GlassClimate.CLEAR);
                    helper.assertTrue(pane(helper).placedAt() < TODAY, "The pane should start again from the earlier time");
                    helper.setTime(earlier + Dawn.DAY);
                })
                .thenExecuteAfter(A_WHILE, () -> assertClimate(helper, GlassClimate.WET))
                .thenSucceed();
    }

    /** Uses a frosted pane, so this also checks that the climate on the item reaches the block. */
    private static void frontFacesThePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Direction looking : Direction.Plane.HORIZONTAL) {
            helper.setBlock(PANE, Blocks.AIR);
            player.setYRot(looking.toYRot());
            // The game reads the stack from the hand, not from the argument of placeAt.
            ItemStack stack = DawnglassItem.of(GlassClimate.COLD);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.placeAt(player, stack, PANE.below(), Direction.UP);
            helper.assertBlockProperty(PANE, DawnglassBlock.FACING, looking.getOpposite());
            assertClimate(helper, GlassClimate.COLD);
        }
        helper.succeed();
    }

    private static void placingTimeIsSaved(GameTestHelper helper) {
        placeClear(helper);
        helper.runAfterDelay(5, () -> {
            DawnglassBlockEntity pane = pane(helper);
            helper.assertTrue(pane.placedAt() != null, "The pane should have noted when it was placed");
            CompoundTag saved = pane.saveWithFullMetadata(helper.getLevel().registryAccess());
            BlockEntity loaded = BlockEntity.loadStatic(
                    pane.getBlockPos(), pane.getBlockState(), saved, helper.getLevel().registryAccess());
            helper.assertTrue(loaded instanceof DawnglassBlockEntity, "The saved pane should load");
            helper.assertValueEqual(((DawnglassBlockEntity) loaded).placedAt(), pane.placedAt(), "placing time");
            helper.succeed();
        });
    }

    /**
     * Sets the biome and the clock, and puts the clock back when the test ends, passed or failed. The biome stays: by then
     * the room's chunks may be unloaded, and the test server never uses a room twice.
     */
    static void prepare(GameTestHelper helper, ResourceKey<Biome> biome) {
        long clockBefore = helper.getLevel().getDefaultClockTime();
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                restore();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                restore();
            }

            @Override
            public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {
            }

            private void restore() {
                helper.setTime(clockBefore);
            }
        });
        helper.setTime(TODAY);
        helper.setBiome(biome);
    }

    private static void buildRoof(GameTestHelper helper, BlockState block) {
        for (BlockPos pos : BlockPos.betweenClosed(ROOF.offset(-2, 0, -2), ROOF.offset(2, 0, 2))) {
            helper.setBlock(pos.immutable(), block);
        }
    }

    private static void placeClear(GameTestHelper helper) {
        helper.setBlock(PANE, ModContent.DAWNGLASS.get());
    }

    private static DawnglassBlockEntity pane(GameTestHelper helper) {
        return helper.getBlockEntity(PANE, DawnglassBlockEntity.class);
    }

    private static void assertAnnounced(GameTestHelper helper, GlassClimate expected) {
        helper.assertValueEqual(DawnglassBlockEntity.climateAtDawn(helper.getLevel(), helper.absolutePos(PANE)), expected,
                "climate announced before dawn");
    }

    private static void assertClimate(GameTestHelper helper, GlassClimate expected) {
        helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, expected);
    }
}
