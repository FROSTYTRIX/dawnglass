package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.CasementBlock;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Dawn;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.core.Rings;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.MorningWind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Attempts to break glass laid in the floor, and the morning wind. */
final class BreakWindTests {
    private static final BlockPos PANE = new BlockPos(5, 1, 5);

    private BreakWindTests() {
    }

    static void addTo(TestIndex index) {
        index.test("break_floor_under_a_low_ceiling", BreakWindTests::lowCeiling, 20);
        index.test("break_floor_glass_spawns_no_monsters", BreakWindTests::spawnsNoMonsters, 20);
        index.test("break_floor_mixes_with_a_ceiling_pane", BreakWindTests::mixesWithCeiling, 20);
        index.test("break_floor_pressed_with_a_ceiling_pane", BreakWindTests::pressedWithCeiling, 20);
        index.test("break_floor_changes_a_spawner_from_below", BreakWindTests::spawnerFromBelow, 300);
        index.test("break_floor_waters_farmland_from_below", BreakWindTests::watersFromBelow, 20);
        index.test("break_floor_signal_ends_after_turning", BreakWindTests::signalEndsAfterTurning, 500);
        index.test("break_floor_with_a_block_on_top", BreakWindTests::blockOnTop, 20);

        index.alone("break_wind_with_hundreds_of_panes", BreakWindTests::hundredsOfPanes, 300);
        index.alone("break_wind_is_not_inherited", BreakWindTests::notInherited, 100);
        index.alone("break_wind_when_the_clock_goes_back", BreakWindTests::clockGoesBack, 300);
        index.alone("break_wind_survives_laying_the_pane", BreakWindTests::survivesLaying, 200);
        index.alone("break_wind_waits_for_an_open_casement", BreakWindTests::waitsForOpenCasement, 400);
    }

    // Floor glass

    /** In a passage two blocks high there is no room to be lifted. */
    private static void lowCeiling(GameTestHelper helper) {
        for (BlockPos ceiling : BlockPos.betweenClosed(PANE.offset(-1, 2, -1), PANE.offset(1, 2, 1))) {
            helper.setBlock(ceiling.immutable(), Blocks.STONE);
        }
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(5.5, 1, 5.1));
        helper.assertFalse(mob.isInWall(), "The mob should start with its head free");
        turn(helper, PANE);
        helper.assertFalse(mob.isInWall(), "Laying the pane pushed the mob's head into the ceiling");
        helper.succeed();
    }

    /** As on vanilla's glass. */
    private static void spawnsNoMonsters(GameTestHelper helper) {
        helper.setBlock(PANE, Blocks.GLASS);
        assertNoSpawn(helper);
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.UP));
        assertNoSpawn(helper);
        helper.succeed();
    }

    private static void assertNoSpawn(GameTestHelper helper) {
        BlockState state = helper.getBlockState(PANE);
        helper.assertFalse(state.isValidSpawn(helper.getLevel(), helper.absolutePos(PANE), EntityTypes.ZOMBIE),
                "Monsters could spawn on " + state);
    }

    /** Either of the two does the step. */
    private static void mixesWithCeiling(GameTestHelper helper) {
        BlockPos cauldron = PANE.above(2);
        BlockPos ceiling = PANE.above(5);
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.UP));
        helper.setBlock(ceiling, pane(GlassClimate.COLD, Direction.DOWN));
        for (BlockPos working : List.of(PANE, ceiling)) {
            helper.setBlock(cauldron, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            pulse(helper, working);
            helper.assertBlockPresent(Blocks.POWDER_SNOW_CAULDRON, cauldron);
        }
        helper.succeed();
    }

    private static void pressedWithCeiling(GameTestHelper helper) {
        BlockPos stone = PANE.above();
        BlockPos ceiling = stone.above();
        helper.setBlock(stone, Blocks.COBBLESTONE);
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.UP));
        helper.setBlock(ceiling, pane(GlassClimate.DRY, Direction.DOWN));
        pulse(helper, ceiling);
        helper.assertBlockPresent(Blocks.GRAVEL, stone);
        pulse(helper, PANE);
        helper.assertBlockPresent(Blocks.SAND, stone);
        helper.succeed();
    }

    private static void spawnerFromBelow(GameTestHelper helper) {
        BlockPos spawner = PANE.above();
        helper.setBlock(spawner, Blocks.SPAWNER);
        helper.getBlockEntity(spawner, SpawnerBlockEntity.class).setEntityId(EntityTypes.SKELETON, helper.getLevel().getRandom());
        helper.setBlock(PANE, pane(GlassClimate.COLD, Direction.NORTH));
        turn(helper, PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.UP);
        helper.succeedWhen(() -> {
            String mob = helper.getBlockEntity(spawner, SpawnerBlockEntity.class)
                    .saveCustomOnly(helper.getLevel().registryAccess()).read("SpawnData", SpawnData.CODEC)
                    .flatMap(data -> data.getEntityToSpawn().getString("id")).orElse("none");
            helper.assertValueEqual(mob, BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.STRAY).toString(), "mob in the spawner");
        });
    }

    private static void watersFromBelow(GameTestHelper helper) {
        BlockPos field = PANE.above();
        helper.setBlock(field, Blocks.FARMLAND);
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.UP));
        pulse(helper, PANE);
        helper.assertBlockProperty(field, FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
        helper.succeed();
    }

    /** Laid down, the pane no longer reaches the cauldron, so its next pulse changes nothing. */
    private static void signalEndsAfterTurning(GameTestHelper helper) {
        BlockPos cauldron = PANE.north();
        helper.setBlock(cauldron, Blocks.CAULDRON);
        helper.setBlock(PANE, pane(GlassClimate.WET, Direction.NORTH));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(entity(helper, PANE).isWorking(), "The pane hasn't worked yet"))
                .thenExecute(() -> turn(helper, PANE))
                .thenExecuteAfter(2 * Pulse.PERIOD + 5, () -> {
                    helper.assertFalse(entity(helper, PANE).isWorking(), "The pane kept its old signal");
                    helper.assertBlockProperty(cauldron, LayeredCauldronBlock.LEVEL, 1);
                })
                .thenSucceed();
    }

    /** The block stays where it is, and becomes what the pane is pressed on. */
    private static void blockOnTop(GameTestHelper helper) {
        BlockPos above = PANE.above();
        helper.setBlock(above, Blocks.COBBLESTONE);
        helper.setBlock(PANE, pane(GlassClimate.KILNED, Direction.NORTH));
        turn(helper, PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.UP);
        helper.assertBlockPresent(Blocks.COBBLESTONE, above);
        pulse(helper, PANE);
        helper.assertBlockPresent(Blocks.STONE, above);

        turn(helper, PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.NORTH);
        helper.assertBlockPresent(Blocks.STONE, above);
        helper.succeed();
    }

    // Morning wind

    /** Each pane finds its place at its 40th point. */
    private static void hundredsOfPanes(GameTestHelper helper) {
        int each = 40;
        List<BlockPos> panes = new ArrayList<>();
        Map<Long, Integer> pointsByTick = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 9, 3, 9)) {
            BlockPos pane = pos.immutable();
            panes.add(pane);
            helper.setBlock(pane, pane(GlassClimate.CLEAR, Direction.NORTH));
            int[] points = {0};
            MorningWind.seek(helper.getLevel(), helper.absolutePos(pane), (x, z) -> {
                pointsByTick.merge(helper.getLevel().getGameTime(), 1, Integer::sum);
                return ++points[0] == each;
            });
        }
        helper.runAfterDelay(panes.size() * each / MorningWind.POINTS_PER_TICK + 10, () -> {
            for (BlockPos pane : panes) {
                assertWind(helper, pane, Rings.at(each));
            }
            helper.assertTrue(pointsByTick.values().stream().allMatch(points -> points <= MorningWind.POINTS_PER_TICK),
                    "No tick should look at more than " + MorningWind.POINTS_PER_TICK + " points");
            helper.succeed();
        });
    }

    /** A pane broken in the middle of its search, and another hung in its place. */
    private static void notInherited(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        int[] points = {0};
        MorningWind.seek(helper.getLevel(), helper.absolutePos(PANE), (x, z) -> ++points[0] == 10 * MorningWind.POINTS_PER_TICK);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(points[0] > 0, "The search should be under way");
                    helper.setBlock(PANE, Blocks.AIR);
                    helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
                })
                .thenExecuteAfter(30, () -> assertWind(helper, PANE, null))
                .thenSucceed();
    }

    /** The wind blows until the next dawn, and that dawn doesn't raise another. */
    private static void clockGoesBack(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.PLAINS);
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, Rings.at(1));
                    helper.setTime(CollectingTests.TODAY);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, Rings.at(1));
                    helper.setTime(CollectingTests.TOMORROW);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, null);
                    helper.assertFalse(entity(helper, PANE).isSeekingWind(), "Only the first dawn raises a wind");
                })
                .thenSucceed();
    }

    private static void survivesLaying(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.PLAINS);
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, Rings.at(1));
                    turn(helper, PANE);
                    helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.UP);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> assertWind(helper, PANE, Rings.at(1)))
                .thenSucceed();
    }

    /** A dawn it spends open isn't its first one. Once closed, the next dawn is, and the one after that isn't. */
    private static void waitsForOpenCasement(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.PLAINS);
        helper.setBlock(PANE, ModContent.CASEMENT.get().defaultBlockState().setValue(CasementBlock.OPEN, true));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, null);
                    helper.useBlock(PANE);
                    helper.assertBlockProperty(PANE, CasementBlock.OPEN, false);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, null);
                    helper.setTime(CollectingTests.TOMORROW + Dawn.DAY);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    assertWind(helper, PANE, Rings.at(1));
                    helper.setTime(CollectingTests.TOMORROW + 2 * Dawn.DAY);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> assertWind(helper, PANE, null))
                .thenSucceed();
    }

    // Helpers

    private static BlockState pane(GlassClimate climate, Direction front) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, front)
                .setValue(DawnglassBlock.CLIMATE, climate)
                .setValue(DawnglassBlock.PLACED_SINCE_0_4, true);
    }

    /** Sneaking, with empty hands. */
    private static void turn(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(pos, player);
    }

    private static void pulse(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(pos), state.getValue(DawnglassBlock.FACING),
                state.getValue(DawnglassBlock.CLIMATE).core());
    }

    private static DawnglassBlockEntity entity(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, DawnglassBlockEntity.class);
    }

    private static void assertWind(GameTestHelper helper, BlockPos pos, Rings.Offset expected) {
        Rings.Offset wind = entity(helper, pos).wind();
        helper.assertTrue(Objects.equals(wind, expected), "The wind should be " + expected + ", not " + wind);
    }
}
