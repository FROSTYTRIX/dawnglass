package net.frostytrix.dawnglass.gametest;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Still glass. The game's own chunk tick is called with a huge tick speed, so the mixin is tested and nothing waits on
 * luck. That ticks everything in the chunk, other rooms included, which is why these tests run alone. Those about sand and
 * coral wait for scheduled ticks instead, and run beside others.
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

    /** Where a row of five fits in the reach, just under its ceiling with nothing below. */
    private static final BlockPos HIGH_ROW = new BlockPos(3, 3, 5);
    /** The same, on the floor. */
    private static final BlockPos LOW_ROW = new BlockPos(3, 1, 5);
    private static final int CORAL_DIES_WITHIN = 120;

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
        index.test("still_holds_up_what_falls", StillTests::holdsUpWhatFalls, 200);
        index.test("still_ceiling_comes_down_whole", StillTests::ceilingComesDownWhole, 400);
        index.test("still_block_touching_the_pane_falls_with_it", StillTests::touchingBlockFalls, 200);
        index.test("still_keeps_dry_coral_alive", StillTests::keepsDryCoralAlive, 600);
        index.test("still_open_casement_drops_sand", StillTests::openCasementDropsSand, 200);
        index.test("still_leaves_other_scheduled_ticks", StillTests::leavesOtherScheduledTicks, 100);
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

    /** They stay up through updates, and hang on when the pane goes. The next update brings them down. */
    private static void holdsUpWhatFalls(GameTestHelper helper) {
        List<Block> falling = List.of(Blocks.SAND, Blocks.GRAVEL, Blocks.CONCRETE_POWDER.pick(DyeColor.WHITE), Blocks.ANVIL,
                Blocks.DRAGON_EGG);
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> forEachInARow(falling, HIGH_ROW, helper::setBlock))
                .thenExecuteAfter(SETTLE, () -> forEachInARow(falling, HIGH_ROW, (pos, block) -> {
                    helper.assertBlockPresent(block, pos);
                    update(helper, pos);
                }))
                .thenExecuteAfter(SETTLE, () -> {
                    forEachInARow(falling, HIGH_ROW, (pos, block) -> helper.assertBlockPresent(block, pos));
                    helper.setBlock(PANE, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> forEachInARow(falling, HIGH_ROW, (pos, block) -> {
                    helper.assertBlockPresent(block, pos);
                    update(helper, pos);
                }))
                .thenWaitUntil(() -> forEachInARow(falling, HIGH_ROW, (pos, block) -> helper.assertBlockPresent(Blocks.AIR, pos)))
                .thenSucceed();
    }

    /** The ceiling doesn't touch the pane, so it waits for one update. That one brings all of it down, and no sand is lost. */
    private static void ceilingComesDownWhole(GameTestHelper helper) {
        List<BlockPos> ceiling = BlockPos.betweenClosedStream(3, 3, 3, 7, 3, 7).map(BlockPos::immutable).toList();
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> ceiling.forEach(pos -> helper.setBlock(pos, Blocks.SAND)))
                .thenExecuteAfter(SETTLE, () -> {
                    ceiling.forEach(pos -> helper.assertBlockPresent(Blocks.SAND, pos));
                    helper.setBlock(PANE, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    ceiling.forEach(pos -> helper.assertBlockPresent(Blocks.SAND, pos));
                    update(helper, ceiling.getFirst());
                })
                .thenWaitUntil(() -> ceiling.forEach(pos -> {
                    helper.assertBlockPresent(Blocks.AIR, pos);
                    helper.assertBlockPresent(Blocks.SAND, pos.below(2));
                }))
                .thenExecute(() -> helper.assertItemEntityNotPresent(Items.SAND))
                .thenSucceed();
    }

    /** Taking the pane away is the update for the block right in front of it. */
    private static void touchingBlockFalls(GameTestHelper helper) {
        BlockPos high = PANE.above(3);
        helper.setBlock(high, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(high.north(), Blocks.SAND))
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockPresent(Blocks.SAND, high.north());
                    helper.setBlock(high, Blocks.AIR);
                })
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.AIR, high.north());
                    helper.assertBlockPresent(Blocks.SAND, NEAREST);
                })
                .thenSucceed();
    }

    /** Dry coral dies within 100 ticks of an update. Placed by a test it doesn't start, so each is updated first. */
    private static void keepsDryCoralAlive(GameTestHelper helper) {
        BlockState plant = Blocks.TUBE_CORAL.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false);
        BlockState fan = Blocks.TUBE_CORAL_FAN.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false);
        BlockState wallFan = Blocks.TUBE_CORAL_WALL_FAN.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, false)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        List<BlockState> alive = List.of(Blocks.TUBE_CORAL_BLOCK.defaultBlockState(), plant, fan, wallFan);
        List<Block> dead = List.of(Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.DEAD_TUBE_CORAL, Blocks.DEAD_TUBE_CORAL_FAN,
                Blocks.DEAD_TUBE_CORAL_WALL_FAN);
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    // What the wall fan hangs on.
                    helper.setBlock(LOW_ROW.east(3).south(), Blocks.STONE);
                    forEachInARow(alive, LOW_ROW, (pos, state) -> {
                        helper.setBlock(pos, state);
                        update(helper, pos);
                    });
                })
                .thenExecuteAfter(CORAL_DIES_WITHIN, () -> {
                    forEachInARow(alive, LOW_ROW, (pos, state) -> helper.assertValueEqual(helper.getBlockState(pos), state, "held coral"));
                    helper.setBlock(PANE, Blocks.AIR);
                })
                .thenExecuteAfter(CORAL_DIES_WITHIN, () -> forEachInARow(alive, LOW_ROW, (pos, state) -> {
                    helper.assertValueEqual(helper.getBlockState(pos), state, "coral nothing has updated");
                    update(helper, pos);
                }))
                .thenWaitUntil(() -> forEachInARow(dead, LOW_ROW, (pos, block) -> helper.assertBlockPresent(block, pos)))
                .thenSucceed();
    }

    private static void openCasementDropsSand(GameTestHelper helper) {
        BlockState closed = ModContent.CASEMENT.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, Direction.NORTH)
                .setValue(DawnglassBlock.CLIMATE, GlassClimate.STILLED);
        helper.setBlock(PANE, closed);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(HIGH_ROW, Blocks.SAND))
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockPresent(Blocks.SAND, HIGH_ROW);
                    helper.setBlock(PANE, closed.setValue(BlockStateProperties.OPEN, true));
                    update(helper, HIGH_ROW);
                })
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.AIR, HIGH_ROW))
                .thenSucceed();
    }

    /** Scaffolding still collapses in mid-air, and a lamp without power still goes out. */
    private static void leavesOtherScheduledTicks(GameTestHelper helper) {
        BlockPos lamp = LOW_ROW.east(4);
        helper.setBlock(PANE, pane(GlassClimate.STILLED, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.setBlock(HIGH_ROW, Blocks.SCAFFOLDING);
                    helper.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
                    update(helper, lamp);
                    for (BlockPos pos : List.of(HIGH_ROW, lamp)) {
                        helper.assertTrue(StillGlass.holds(helper.getLevel(), helper.absolutePos(pos)),
                                pos + " is out of reach, so this proves nothing");
                    }
                })
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.AIR, HIGH_ROW);
                    helper.assertBlockProperty(lamp, BlockStateProperties.LIT, false);
                })
                .thenSucceed();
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

    /** One after the other towards the east. */
    private static <T> void forEachInARow(List<T> things, BlockPos first, BiConsumer<BlockPos, T> action) {
        for (int i = 0; i < things.size(); i++) {
            action.accept(first.east(i), things.get(i));
        }
    }

    /** Changes the block above, which tells this one to look around. */
    private static void update(GameTestHelper helper, BlockPos pos) {
        boolean covered = helper.getBlockState(pos.above()).is(Blocks.STONE);
        helper.setBlock(pos.above(), covered ? Blocks.AIR : Blocks.STONE);
    }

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
