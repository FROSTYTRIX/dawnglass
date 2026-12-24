package net.frostytrix.dawnglass.gametest;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.CasementBlock;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Dawn;
import net.frostytrix.dawnglass.core.Rings;
import net.frostytrix.dawnglass.world.MorningWind;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * The morning wind of a clear pane that learned nothing. The generator of the test world gives desert everywhere, so a real
 * search ends at its first point. The other searches look at weather made up here.
 */
final class WindTests {
    private static final BlockPos PANE = new BlockPos(5, 1, 5);
    private static final BlockPos OTHER_PANE = new BlockPos(8, 1, 5);
    private static final Rings.Offset FIRST_POINT = Rings.at(1);

    private WindTests() {
    }

    static void addTo(TestIndex index) {
        index.alone("wind_rises_when_dawn_gives_nothing", WindTests::risesOnlyOnFirstMorning, 300);
        index.alone("no_wind_for_a_pane_from_before", helper -> noWind(helper, Biomes.PLAINS, false, false, GlassClimate.CLEAR), 200);
        index.alone("no_wind_under_a_roof", helper -> noWind(helper, Biomes.PLAINS, true, true, GlassClimate.CLEAR), 200);
        index.alone("no_wind_for_a_pane_that_learns", helper -> noWind(helper, Biomes.SWAMP, true, false, GlassClimate.WET), 200);
        index.alone("casement_open_at_dawn_waits_for_its_wind", WindTests::openCasementWaits, 300);
        index.alone("wind_points_to_the_nearest_place", WindTests::pointsToTheNearest, 100);
        index.alone("no_wind_without_a_place_in_range", WindTests::nothingInRange, 200);
        index.alone("panes_share_the_points_of_a_tick", WindTests::panesShareTheTick, 400);
        index.alone("wind_search_ends_with_the_pane", WindTests::endsWithThePane, 100);
        index.alone("wind_is_saved_and_sent", WindTests::savedAndSent, 100);
        index.alone("wind_search_starts_again_after_loading", WindTests::startsAgainAfterLoading, 100);
    }

    private static void risesOnlyOnFirstMorning(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.PLAINS);
        helper.setBlock(PANE, CollectingTests.clear(true));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, null);
                    helper.setTime(CollectingTests.TOMORROW);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.CLEAR);
                    assertWind(helper, FIRST_POINT);
                    helper.setTime(CollectingTests.TOMORROW + Dawn.DAY);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> assertWind(helper, null))
                .thenSucceed();
    }

    private static void openCasementWaits(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.PLAINS);
        BlockState closed = ModContent.CASEMENT.get().defaultBlockState();
        helper.setBlock(PANE, closed.setValue(CasementBlock.OPEN, true));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, null);
                    helper.setBlock(PANE, closed);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    // That dawn is over: closing the casement later in the day brings nothing.
                    assertWind(helper, null);
                    helper.setTime(CollectingTests.TOMORROW + Dawn.DAY);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> assertWind(helper, FIRST_POINT))
                .thenSucceed();
    }

    private static void noWind(GameTestHelper helper, ResourceKey<Biome> biome, boolean placedSince04, boolean roof,
            GlassClimate expected) {
        CollectingTests.prepare(helper, biome);
        if (roof) {
            for (BlockPos pos : BlockPos.betweenClosed(PANE.offset(-2, 4, -2), PANE.offset(2, 4, 2))) {
                helper.setBlock(pos.immutable(), Blocks.STONE);
            }
        }
        helper.setBlock(PANE, CollectingTests.clear(placedSince04));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, expected);
                    helper.assertFalse(pane(helper).isSeekingWind(), "The pane should look for nothing");
                    assertWind(helper, null);
                })
                .thenSucceed();
    }

    /** Two blocks of weather, the farther one in the direction the search looks at first. */
    private static void pointsToTheNearest(GameTestHelper helper) {
        helper.setBlock(PANE, CollectingTests.clear(true));
        BlockPos pos = helper.absolutePos(PANE);
        Rings.Offset near = new Rings.Offset(-2 * Rings.STEP, Rings.STEP);
        MorningWind.seek(helper.getLevel(), pos, (x, z) ->
                z == pos.getZ() - 5 * Rings.STEP || x == pos.getX() + near.x() && z == pos.getZ() + near.z());
        helper.runAfterDelay(5, () -> {
            assertWind(helper, near);
            helper.succeed();
        });
    }

    private static void nothingInRange(GameTestHelper helper) {
        helper.setBlock(PANE, CollectingTests.clear(true));
        int[] points = {0};
        MorningWind.seek(helper.getLevel(), helper.absolutePos(PANE), (x, z) -> {
            points[0]++;
            return false;
        });
        helper.runAfterDelay(Rings.COUNT / MorningWind.POINTS_PER_TICK + 10, () -> {
            helper.assertValueEqual(points[0], Rings.COUNT - 1, "points looked at");
            assertWind(helper, null);
            helper.succeed();
        });
    }

    private static void panesShareTheTick(GameTestHelper helper) {
        Map<Long, Integer> pointsByTick = new HashMap<>();
        for (BlockPos pos : new BlockPos[] {PANE, OTHER_PANE}) {
            helper.setBlock(pos, CollectingTests.clear(true));
            MorningWind.seek(helper.getLevel(), helper.absolutePos(pos), (x, z) -> {
                pointsByTick.merge(helper.getLevel().getGameTime(), 1, Integer::sum);
                return false;
            });
        }
        helper.runAfterDelay(2 * Rings.COUNT / MorningWind.POINTS_PER_TICK + 10, () -> {
            helper.assertValueEqual(pointsByTick.values().stream().mapToInt(Integer::intValue).sum(), 2 * (Rings.COUNT - 1),
                    "points looked at for both panes");
            helper.assertTrue(pointsByTick.values().stream().allMatch(points -> points <= MorningWind.POINTS_PER_TICK),
                    "No tick should look at more than " + MorningWind.POINTS_PER_TICK + " points");
            helper.succeed();
        });
    }

    private static void endsWithThePane(GameTestHelper helper) {
        helper.setBlock(PANE, CollectingTests.clear(true));
        int[] points = {0};
        int[] before = {0};
        MorningWind.seek(helper.getLevel(), helper.absolutePos(PANE), (x, z) -> {
            points[0]++;
            return false;
        });
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(points[0] > 0 && points[0] < Rings.COUNT - 1, "The search should be under way");
                    helper.setBlock(PANE, Blocks.AIR);
                    before[0] = points[0];
                })
                .thenExecuteAfter(10, () -> helper.assertValueEqual(points[0], before[0], "points looked at once the pane is gone"))
                .thenSucceed();
    }

    /** The client gets the wind and nothing else, and hears when it drops. */
    private static void savedAndSent(GameTestHelper helper) {
        helper.setBlock(PANE, CollectingTests.clear(true));
        DawnglassBlockEntity pane = pane(helper);
        Rings.Offset wind = new Rings.Offset(-Rings.STEP, 0);
        pane.windFound(wind);
        helper.assertValueEqual(copy(helper, pane, pane.saveWithFullMetadata(helper.getLevel().registryAccess())).wind(), wind,
                "wind after saving");

        CompoundTag sent = pane.getUpdateTag(helper.getLevel().registryAccess());
        DawnglassBlockEntity onClient = copy(helper, pane, sent);
        helper.assertValueEqual(onClient.wind(), wind, "wind on the client");
        helper.assertTrue(onClient.placedAt() == null, "The client shouldn't learn when the pane was placed");

        pane.windFound(null);
        load(helper, onClient, pane.getUpdateTag(helper.getLevel().registryAccess()));
        helper.assertTrue(onClient.wind() == null, "The client should hear that the wind dropped");
        helper.succeed();
    }

    /** What a pane goes through when its chunk unloads in the middle of a search and loads again. */
    private static void startsAgainAfterLoading(GameTestHelper helper) {
        helper.setBlock(PANE, CollectingTests.clear(true));
        DawnglassBlockEntity pane = pane(helper);
        CompoundTag saved = pane.saveWithFullMetadata(helper.getLevel().registryAccess());
        saved.putBoolean("seeking_wind", true);
        load(helper, pane, saved);
        helper.assertTrue(pane.isSeekingWind(), "The pane should remember that it was looking");
        pane.onLoad();
        helper.runAfterDelay(5, () -> {
            helper.assertFalse(pane.isSeekingWind(), "The search should be over");
            assertWind(helper, FIRST_POINT);
            helper.succeed();
        });
    }

    private static DawnglassBlockEntity copy(GameTestHelper helper, DawnglassBlockEntity pane, CompoundTag tag) {
        DawnglassBlockEntity copy = new DawnglassBlockEntity(pane.getBlockPos(), pane.getBlockState());
        load(helper, copy, tag);
        return copy;
    }

    private static void load(GameTestHelper helper, DawnglassBlockEntity pane, CompoundTag tag) {
        pane.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
    }

    private static DawnglassBlockEntity pane(GameTestHelper helper) {
        return helper.getBlockEntity(PANE, DawnglassBlockEntity.class);
    }

    private static void assertWind(GameTestHelper helper, Rings.Offset expected) {
        Rings.Offset wind = pane(helper).wind();
        helper.assertTrue(Objects.equals(wind, expected), "The wind should be " + expected + ", not " + wind);
    }
}
