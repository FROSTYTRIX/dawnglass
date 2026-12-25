package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.CasementBlock;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.world.HushGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck.Result;

/**
 * Where a hushed pane stops monsters. The tests ask the event vanilla fires for each spawn, because waiting for real spawns
 * would be left to chance. They run alone and take their pane down, as it reaches into the rooms around. The rooms of earlier
 * tests stay as they were left, so each test first takes down the hushed panes there.
 */
final class HushTests {
    private static final BlockPos PANE = new BlockPos(5, 3, 5);
    private static final int RANGE = HushGlass.RANGE;
    /** The tests look up to one block out of range, and a pane that far again could still reach that place. */
    private static final int CLEARED = 2 * RANGE + 1;

    private HushTests() {
    }

    static void addTo(TestIndex index) {
        index.alone("hushed_pane_stops_monsters_in_range", withoutOthers(HushTests::stopsMonstersInRange), 20);
        index.alone("hushed_pane_works_through_walls", withoutOthers(HushTests::worksThroughWalls), 20);
        index.alone("hushed_pane_leaves_other_spawns_alone", withoutOthers(HushTests::leavesOtherSpawnsAlone), 20);
        index.test("hushed_pane_quiets_what_it_reaches", HushTests::quietsWhatItReaches, 20);
        index.alone("only_a_hushed_pane_hushes", withoutOthers(HushTests::onlyAHushedPaneHushes), 20);
    }

    private static Consumer<GameTestHelper> withoutOthers(Consumer<GameTestHelper> test) {
        return helper -> {
            takeDownOthers(helper);
            test.accept(helper);
        };
    }

    /** Looks at the loaded chunks only, like the glass itself. */
    private static void takeDownOthers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB cleared = new AABB(helper.absolutePos(PANE)).inflate(CLEARED);
        List<BlockPos> others = new ArrayList<>();
        ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(cleared.getMinPosition())),
                ChunkPos.containing(BlockPos.containing(cleared.getMaxPosition()))).forEach(pos -> {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
                    if (chunk != null) {
                        chunk.getBlockEntities().values().stream()
                                .filter(entity -> entity instanceof DawnglassBlockEntity
                                        && entity.getBlockState().getValue(DawnglassBlock.CLIMATE) == GlassClimate.HUSHED)
                                .map(BlockEntity::getBlockPos)
                                .filter(pane -> cleared.contains(Vec3.atCenterOf(pane)))
                                .forEach(others::add);
                    }
                });
        others.forEach(pane -> level.removeBlock(pane, false));
    }

    /** At most 16 blocks away on each axis, whichever way the pane faces. */
    private static void stopsMonstersInRange(GameTestHelper helper) {
        for (Direction facing : new Direction[] {Direction.NORTH, Direction.EAST, Direction.DOWN}) {
            helper.setBlock(PANE, pane(GlassClimate.HUSHED).setValue(DawnglassBlock.FACING, facing));
            for (Direction side : Direction.values()) {
                assertZombie(helper, PANE.relative(side, RANGE), Result.FAIL);
                assertZombie(helper, PANE.relative(side, RANGE + 1), Result.DEFAULT);
            }
            assertZombie(helper, PANE.offset(RANGE, RANGE, RANGE), Result.FAIL);
            assertZombie(helper, PANE.offset(-RANGE, -RANGE, -RANGE), Result.FAIL);
        }
        finish(helper);
    }

    private static void worksThroughWalls(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(PANE.offset(-1, -1, -1), PANE.offset(1, 1, 1))) {
            helper.setBlock(pos.immutable(), Blocks.STONE);
        }
        helper.setBlock(PANE, pane(GlassClimate.HUSHED));
        for (Direction side : Direction.values()) {
            assertZombie(helper, PANE.relative(side, 3), Result.FAIL);
        }
        finish(helper);
    }

    private static void leavesOtherSpawnsAlone(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.HUSHED));
        BlockPos near = PANE.north();
        for (EntitySpawnReason reason : EntitySpawnReason.values()) {
            Result expected = reason == EntitySpawnReason.NATURAL ? Result.FAIL : Result.DEFAULT;
            assertSpawn(helper, EntityTypes.ZOMBIE, reason, near, expected);
        }
        assertSpawn(helper, EntityTypes.COW, EntitySpawnReason.NATURAL, near, Result.DEFAULT);
        assertSpawn(helper, EntityTypes.BAT, EntitySpawnReason.NATURAL, near, Result.DEFAULT);
        finish(helper);
    }

    private static void onlyAHushedPaneHushes(GameTestHelper helper) {
        for (GlassClimate climate : GlassClimate.values()) {
            helper.setBlock(PANE, pane(climate));
            assertZombie(helper, PANE.north(), climate == GlassClimate.HUSHED ? Result.FAIL : Result.DEFAULT);
        }
        helper.setBlock(PANE, pane(GlassClimate.HUSHED));
        helper.setBlock(PANE, Blocks.AIR);
        assertZombie(helper, PANE.north(), Result.DEFAULT);
        finish(helper);
    }

    /** The client asks for these blocks before it plays a sound. The sounds themselves can't be checked on a server. */
    private static void quietsWhatItReaches(GameTestHelper helper) {
        BlockPos wall = PANE.north(3);
        for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-2, -2, 0), wall.offset(2, 2, 0))) {
            helper.setBlock(pos.immutable(), Blocks.STONE);
        }
        helper.setBlock(PANE, pane(GlassClimate.HUSHED));
        assertQuiet(helper, PANE.north(), true);
        assertQuiet(helper, PANE.north().east(2), true);
        assertQuiet(helper, wall, true);
        assertQuiet(helper, wall.north(), false);
        assertQuiet(helper, PANE.south(), false);

        helper.setBlock(PANE, pane(GlassClimate.STILLED));
        assertQuiet(helper, PANE.north(), false);
        BlockState casement = ModContent.CASEMENT.get().defaultBlockState().setValue(DawnglassBlock.CLIMATE, GlassClimate.HUSHED);
        helper.setBlock(PANE, casement);
        assertQuiet(helper, PANE.north(), true);
        helper.setBlock(PANE, casement.setValue(CasementBlock.OPEN, true));
        assertQuiet(helper, PANE.north(), false);
        finish(helper);
    }

    private static void assertQuiet(GameTestHelper helper, BlockPos pos, boolean expected) {
        boolean quiet = HushGlass.quietBlocks(helper.getLevel().getChunkAt(helper.absolutePos(PANE))).contains(helper.absolutePos(pos));
        helper.assertValueEqual(quiet, expected, "quiet at " + pos.toShortString());
    }

    private static void finish(GameTestHelper helper) {
        helper.setBlock(PANE, Blocks.AIR);
        helper.succeed();
    }

    private static void assertZombie(GameTestHelper helper, BlockPos pos, Result expected) {
        assertSpawn(helper, EntityTypes.ZOMBIE, EntitySpawnReason.NATURAL, pos, expected);
    }

    private static void assertSpawn(GameTestHelper helper, EntityType<? extends Mob> type, EntitySpawnReason reason, BlockPos pos,
            Result expected) {
        ServerLevel level = helper.getLevel();
        Mob mob = type.create(level, reason);
        BlockPos spot = helper.absolutePos(pos);
        mob.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0);
        Result result = NeoForge.EVENT_BUS.post(new MobSpawnEvent.PositionCheck(mob, level, reason, null)).getResult();
        helper.assertValueEqual(result, expected, reason + " spawn of " + type + " at " + pos.toShortString());
    }

    private static BlockState pane(GlassClimate climate) {
        return ModContent.DAWNGLASS.get().defaultBlockState().setValue(DawnglassBlock.CLIMATE, climate);
    }
}
