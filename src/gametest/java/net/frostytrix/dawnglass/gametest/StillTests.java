package net.frostytrix.dawnglass.gametest;

import java.util.stream.Stream;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Still glass. The game's own chunk tick is called with a huge tick speed, so the mixin is tested and nothing waits on
 * luck. That ticks everything in the chunk, other rooms included, which is why these tests run alone.
 *
 * <p>Each test ends with the held block changing once nothing holds it: otherwise it would prove nothing.
 */
final class StillTests {
    /** About 120 random ticks for every block in the chunk. */
    private static final int MANY = 500_000;
    /** About one for every block. */
    private static final int FEW = 5_000;
    private static final int BURSTS = 2_000;
    /** Time for the pane to be loaded. */
    private static final int SETTLE = 20;
    /** Ice melts above this block light. */
    private static final int MELTING_LIGHT = 11;
    /** Light is worked out on another thread while the test server runs far faster than real time, so this has to be long. */
    private static final int LIGHT_LIMIT = 20_000;

    /** On the floor, looking north: it reaches z 3 to 7, x 3 to 7. */
    private static final BlockPos PANE = new BlockPos(5, 1, 8);
    private static final BlockPos NEAREST = PANE.north();
    private static final BlockPos LAST_REACHED = PANE.north(5);
    private static final BlockPos TOO_FAR = PANE.north(6);

    private static final BlockState ICE = Blocks.ICE.defaultBlockState();
    private static final BlockState COPPER = Blocks.COPPER_BLOCK.weathering().unaffected().defaultBlockState();

    private StillTests() {
    }

    static void addTo(TestIndex index) {
        index.alone("still_keeps_ice_by_a_lamp", helper -> keeps(helper, ICE), LIGHT_LIMIT);
        index.alone("still_keeps_sapling", helper -> keeps(helper, Blocks.OAK_SAPLING.defaultBlockState()), LIGHT_LIMIT);
        index.alone("still_keeps_copper", helper -> keeps(helper, COPPER), LIGHT_LIMIT);
        index.alone("still_works_hung_flat", StillTests::worksHungFlat, LIGHT_LIMIT);
        index.alone("still_stopped_by_full_block", StillTests::stoppedByFullBlock, LIGHT_LIMIT);
        index.alone("still_ends_with_its_reach", StillTests::endsWithItsReach, 100);
        index.alone("still_only_when_stilled", StillTests::onlyWhenStilled, 100);
        index.alone("still_leaves_lava_alone", StillTests::leavesLavaAlone, 100);
        index.alone("still_after_chunk_unload", StillTests::afterChunkUnload, 20_000);
    }

    private static void keeps(GameTestHelper helper, BlockState kept) {
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.runAfterDelay(SETTLE, () -> {
            placeByLamp(helper, LAST_REACHED, kept);
            whenLit(helper, LAST_REACHED, () -> {
                assertHeld(helper, LAST_REACHED, kept);
                helper.setBlock(PANE, Blocks.AIR);
                assertChanges(helper, LAST_REACHED, kept);
                helper.succeed();
            });
        });
    }

    private static void worksHungFlat(GameTestHelper helper) {
        BlockPos high = new BlockPos(5, 6, 5);
        BlockPos below = high.below(5);
        helper.setBlock(high, pane(GlassClimate.STILLED, Direction.DOWN));
        helper.runAfterDelay(SETTLE, () -> {
            placeByLamp(helper, below, ICE);
            whenLit(helper, below, () -> {
                assertHeld(helper, below, ICE);
                helper.setBlock(high, Blocks.AIR);
                assertChanges(helper, below, ICE);
                helper.succeed();
            });
        });
    }

    /** No update reaches the pane when the stone goes in, and the very next tick must still see it. */
    private static void stoppedByFullBlock(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.runAfterDelay(SETTLE, () -> {
            placeByLamp(helper, LAST_REACHED, ICE);
            whenLit(helper, LAST_REACHED, () -> {
                assertHeld(helper, LAST_REACHED, ICE);
                helper.setBlock(NEAREST, Blocks.STONE);
                assertChanges(helper, LAST_REACHED, ICE);
                helper.succeed();
            });
        });
    }

    /** Copper, because ice would flood the rest of the room. One block further than the reach, it ages. */
    private static void endsWithItsReach(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.runAfterDelay(SETTLE, () -> {
            helper.setBlock(TOO_FAR, COPPER);
            assertChanges(helper, TOO_FAR, COPPER);
            helper.setBlock(TOO_FAR, Blocks.AIR);
            helper.setBlock(LAST_REACHED, COPPER);
            assertHeld(helper, LAST_REACHED, COPPER);
            // Behind the pane isn't in front of it.
            helper.setBlock(PANE.south(), COPPER);
            helper.setBlock(LAST_REACHED, Blocks.AIR);
            assertChanges(helper, PANE.south(), COPPER);
            helper.succeed();
        });
    }

    /** The other climates hold nothing, and a clear pane that becomes still in place starts at once. */
    private static void onlyWhenStilled(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.runAfterDelay(SETTLE, () -> {
            for (GlassClimate climate : GlassClimate.values()) {
                helper.setBlock(PANE, pane(climate, Direction.NORTH));
                helper.setBlock(LAST_REACHED, COPPER);
                if (climate == GlassClimate.STILLED) {
                    assertHeld(helper, LAST_REACHED, COPPER);
                } else {
                    assertChanges(helper, LAST_REACHED, COPPER);
                }
            }
            helper.succeed();
        });
    }

    /** Still glass doesn't stop liquids: lava in its reach still sets fire to what is beside it. All in one tick, so it can't flow. */
    private static void leavesLavaAlone(GameTestHelper helper) {
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.runAfterDelay(SETTLE, () -> {
            BlockPos planks = LAST_REACHED.east();
            BlockPos lava = LAST_REACHED;
            ServerLevel level = helper.getLevel();
            int before = level.getGameRules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
            level.getGameRules().set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1, level.getServer());
            try {
                helper.setBlock(planks, Blocks.OAK_PLANKS);
                helper.setBlock(lava, Blocks.LAVA);
                helper.assertTrue(StillGlass.holds(level, helper.absolutePos(lava)), "the lava is out of reach, so this proves nothing");
                for (int burst = 0; burst < BURSTS && !burnsAround(helper, planks); burst++) {
                    tickChunk(helper, lava, FEW);
                }
                helper.assertTrue(burnsAround(helper, planks), "the lava never set fire to the planks");
            } finally {
                level.getGameRules().set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, before, level.getServer());
                around(lava).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            }
            helper.succeed();
        });
    }

    private static boolean burnsAround(GameTestHelper helper, BlockPos pos) {
        return around(pos).anyMatch(near -> helper.getBlockState(near).is(Blocks.FIRE));
    }

    /** From the floor up, two blocks out. */
    private static Stream<BlockPos> around(BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-2, 0, -2), pos.offset(2, 3, 2));
    }

    /** Asks about a block whose pane is in a chunk that goes away and comes back. Asking must not load it. */
    private static void afterChunkUnload(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos chunk = new ChunkPos(ChunkPos.containing(helper.absolutePos(PANE)).x() + 80,
                ChunkPos.containing(helper.absolutePos(PANE)).z());
        BlockPos pane = new BlockPos(chunk.getMiddleBlockX(), helper.absolutePos(PANE).getY(), chunk.getMiddleBlockZ());
        BlockPos held = pane.north();
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.hasChunk(chunk.x(), chunk.z()) && level.isPositionEntityTicking(pane),
                        "the far chunk isn't ticking"))
                .thenExecute(() -> level.setBlockAndUpdate(pane, pane(GlassClimate.STILLED, Direction.NORTH)))
                .thenWaitUntil(() -> helper.assertTrue(StillGlass.holds(level, held), "the pane never started"))
                .thenExecute(() -> level.setChunkForced(chunk.x(), chunk.z(), false))
                .thenWaitUntil(() -> helper.assertFalse(level.hasChunk(chunk.x(), chunk.z()), "the chunk was never unloaded"))
                .thenExecute(() -> {
                    helper.assertFalse(StillGlass.holds(level, held), "an unloaded pane still holds");
                    helper.assertFalse(level.hasChunk(chunk.x(), chunk.z()), "asking loaded the chunk");
                    level.setChunkForced(chunk.x(), chunk.z(), true);
                })
                .thenWaitUntil(() -> helper.assertTrue(StillGlass.holds(level, held), "the pane came back without its climate"))
                .thenExecute(() -> {
                    level.setBlockAndUpdate(pane, Blocks.AIR.defaultBlockState());
                    helper.assertFalse(StillGlass.holds(level, held), "a removed pane still holds");
                    level.setChunkForced(chunk.x(), chunk.z(), false);
                })
                .thenSucceed();
    }

    // Helpers

    /** On dirt, for the sapling, with a lamp beside it that melts ice and lets plants grow. */
    private static void placeByLamp(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.setBlock(pos.below(), Blocks.DIRT);
        helper.setBlock(pos.east(), Blocks.GLOWSTONE);
        helper.setBlock(pos, state);
    }

    /** Reads the light just above: inside a full block like copper there is never any. */
    private static void whenLit(GameTestHelper helper, BlockPos pos, Runnable then) {
        helper.startSequence()
                .thenWaitUntil(() -> {
                    int light = helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos.above()));
                    helper.assertTrue(light > MELTING_LIGHT, "the lamp's light never arrived, there is only " + light);
                })
                .thenExecute(then);
    }

    private static void assertHeld(GameTestHelper helper, BlockPos pos, BlockState expected) {
        tickChunk(helper, pos, MANY);
        helper.assertTrue(helper.getBlockState(pos) == expected, "should have been held still, but is now " + helper.getBlockState(pos));
    }

    /** Stops at the first change, so a sapling doesn't become a tree across the next room. */
    private static void assertChanges(GameTestHelper helper, BlockPos pos, BlockState from) {
        for (int burst = 0; burst < BURSTS && helper.getBlockState(pos) == from; burst++) {
            tickChunk(helper, pos, FEW);
        }
        helper.assertTrue(helper.getBlockState(pos) != from, from + " never changed, though nothing holds it");
    }

    private static void tickChunk(GameTestHelper helper, BlockPos pos, int tickSpeed) {
        ServerLevel level = helper.getLevel();
        level.tickChunk(level.getChunkAt(helper.absolutePos(pos)), tickSpeed);
    }

    private static BlockState pane(GlassClimate climate, Direction facing) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate);
    }
}
