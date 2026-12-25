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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Attempts to break glass laid in the floor, and the morning wind. */
final class BreakWindTests {
    private static final BlockPos PANE = new BlockPos(5, 1, 5);
    /** In the pane's block, just clear of the upright glass. */
    private static final Vec3 BESIDE_THE_GLASS = new Vec3(5.5, 1, 5.1);
    /** Of a flat pane, in blocks. */
    private static final double THICKNESS = 2 / 16.0;
    /** Upper face of a ceiling pane, above the bottom of its block. */
    private static final double CEILING_TOP = 9 / 16.0;

    private BreakWindTests() {
    }

    static void addTo(TestIndex index) {
        index.test("break_floor_under_a_low_ceiling", BreakWindTests::lowCeiling, 20);
        index.test("break_floor_turned_again_and_again", BreakWindTests::turnsAgainAndAgain, 20);
        index.test("break_floor_pulls_nobody_down", BreakWindTests::pullsNobodyDown, 20);
        index.test("break_flat_panes_hold_what_lands_on_them", BreakWindTests::holdsWhatLandsOnIt, 60);
        index.test("break_floor_mobs_walk_over_it", helper -> mobsWalkOverIt(helper, false), 300);
        index.test("break_floor_mobs_walk_over_a_floor_window", helper -> mobsWalkOverIt(helper, true), 300);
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

    /**
     * Two blocks high, and the glass takes 2/16 of that: enough left for a creeper (1.7), not for a husk (1.95). The husk is
     * also in the way of the ceiling position, so the pane stays upright.
     */
    private static void lowCeiling(GameTestHelper helper) {
        for (BlockPos ceiling : BlockPos.betweenClosed(PANE.offset(-1, 2, -1), PANE.offset(1, 2, 1))) {
            helper.setBlock(ceiling.immutable(), Blocks.STONE);
        }
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        double floor = helper.absolutePos(PANE).getY();

        Mob tooTall = helper.spawnWithNoFreeWill(EntityTypes.HUSK, BESIDE_THE_GLASS);
        turn(helper, PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.NORTH);
        helper.assertValueEqual(tooTall.getY(), floor, "height of a mob with no room");
        tooTall.discard();

        Mob fits = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, BESIDE_THE_GLASS);
        turn(helper, PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.UP);
        helper.assertTrue(Math.abs(fits.getY() - floor - THICKNESS) < 0.01, "The mob should stand on the glass, not at " + fits.getY());
        helper.succeed();
    }

    /** Whoever stands there blocks the ceiling position, and ends up no higher and no lower after any number of clicks. */
    private static void turnsAgainAndAgain(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, BESIDE_THE_GLASS);
        double onGlass = helper.absolutePos(PANE).getY() + THICKNESS;
        for (int i = 0; i < 10; i++) {
            turn(helper, PANE);
            helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.UP);
            helper.assertTrue(Math.abs(mob.getY() - onGlass) < 0.01, "The mob should stand on the glass, not at " + mob.getY());
            turn(helper, PANE);
            helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.NORTH);
        }
        mob.discard();
        helper.succeed();
    }

    /** Someone in the middle of a jump is already higher than the glass. */
    private static void pullsNobodyDown(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        Mob jumping = helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, BESIDE_THE_GLASS.add(0, 0.6, 0));
        double before = jumping.getY();
        turn(helper, PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.UP);
        helper.assertTrue(jumping.getY() >= before, "Laying the pane pulled the chicken down to " + jumping.getY());
        helper.succeed();
    }

    /** Items and mobs come to rest on both flat positions: just above the floor, and in the middle of a ceiling pane's block. */
    private static void holdsWhatLandsOnIt(GameTestHelper helper) {
        BlockPos ceiling = PANE.above(3);
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.UP));
        helper.setBlock(ceiling, pane(GlassClimate.CLEAR, Direction.DOWN));
        List<Entity> below = List.of(helper.spawnItem(Items.STICK, Vec3.atBottomCenterOf(PANE.above())),
                helper.spawnWithNoFreeWill(EntityTypes.CREEPER, PANE.above()));
        List<Entity> above = List.of(helper.spawnItem(Items.STICK, Vec3.atBottomCenterOf(ceiling.above())),
                helper.spawnWithNoFreeWill(EntityTypes.CREEPER, ceiling.above()));
        double floor = helper.absolutePos(PANE).getY();
        helper.runAfterDelay(30, () -> {
            below.forEach(entity -> assertRestsAt(helper, entity, floor + THICKNESS));
            above.forEach(entity -> assertRestsAt(helper, entity, floor + 3 + CEILING_TOP));
            helper.succeed();
        });
    }

    private static void assertRestsAt(GameTestHelper helper, Entity entity, double height) {
        helper.assertTrue(Math.abs(entity.getY() - height) < 0.01,
                entity.getType() + " should rest at " + height + ", not at " + entity.getY());
    }

    /** A closed passage two blocks high, with the pane in the middle of its floor. Its window looks into the room below. */
    private static void mobsWalkOverIt(GameTestHelper helper, boolean window) {
        BlockPos pane = PANE.above(3);
        for (BlockPos pos : BlockPos.betweenClosed(4, 3, 1, 6, 6, 9)) {
            boolean passage = pos.getX() == 5 && pos.getY() > 3 && pos.getY() < 6 && pos.getZ() > 1 && pos.getZ() < 9;
            if (!passage && !(window && pos.equals(pane.below()))) {
                helper.setBlock(pos.immutable(), Blocks.STONE);
            }
        }
        helper.setBlock(pane, pane(GlassClimate.CLEAR, Direction.UP));
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, pane.north(2));
        BlockPos goal = helper.absolutePos(pane.south(2));
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    Path path = mob.getNavigation().createPath(goal, 0);
                    helper.assertTrue(path != null && path.canReach(), "The mob should plan its way over the glass");
                })
                .thenWaitUntil(() -> {
                    Vec3 end = Vec3.atBottomCenterOf(goal);
                    if (mob.getNavigation().isDone()) {
                        // All the way: by default a mob stops a block short.
                        mob.getNavigation().moveTo(end.x, end.y, end.z, 0, 1.0);
                    }
                    helper.assertTrue(mob.position().distanceTo(end) < 1, "The mob is still on its way");
                })
                .thenSucceed();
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
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.DOWN);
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
                .setValue(DawnglassBlock.CLIMATE, climate);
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
