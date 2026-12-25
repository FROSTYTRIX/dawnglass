package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.TideGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Salted panes and the players around them. A glass tank in the middle of the room holds two blocks of water. */
final class TideTests {
    private static final BlockPos TANK = new BlockPos(5, 1, 5);
    /** Its front faces away from the tank. */
    private static final BlockPos PANE = new BlockPos(2, 2, 5);
    /** For the water to flow and the player to notice it. */
    private static final int SETTLED = 10;

    private TideTests() {
    }

    static void addTo(TestIndex index) {
        // Alone, because a salted pane reaches into the rooms next door.
        alone(index, "tide_helps_a_player_under_water", helper -> diver(helper, GameType.SURVIVAL, player -> {
            pulse(helper, helper.absolutePos(PANE));
            MobEffectInstance effect = player.getEffect(MobEffects.CONDUIT_POWER);
            helper.assertTrue(effect != null, "The player should have Conduit Power");
            helper.assertValueEqual(effect.getDuration(), 260, "length of the effect");
        }), 60);
        alone(index, "tide_leaves_spectators", helper -> diver(helper, GameType.SPECTATOR, player -> {
            pulse(helper, helper.absolutePos(PANE));
            assertHelped(helper, player, false);
        }), 60);
        alone(index, "tide_needs_eyes_under_water", TideTests::needsEyesUnderWater, 60);
        alone(index, "tide_leaves_a_player_on_land", TideTests::leavesAPlayerOnLand, 60);
        alone(index, "tide_leaves_animals", TideTests::leavesAnimals, 60);
        for (Direction.Axis axis : Direction.Axis.values()) {
            alone(index, "tide_reaches_16_blocks_along_" + axis.getName(), helper -> reachesSixteenBlocks(helper, axis), 60);
        }
        alone(index, "tide_placed_pane_renews_it", TideTests::placedPaneRenewsIt, 300);
    }

    /** The test server never clears a room, and a salted pane left next door would help the player here too. */
    private static void alone(TestIndex index, String name, Consumer<GameTestHelper> test, int maxTicks) {
        index.alone(name, helper -> {
            takeDownOthers(helper);
            test.accept(helper);
        }, maxTicks);
    }

    /** Every salted pane or casement that could reach the tank. A pane in a chunk that isn't loaded doesn't work anyway. */
    private static void takeDownOthers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos tank = helper.absolutePos(TANK);
        AABB inReach = new AABB(tank).inflate(TideGlass.RANGE);
        List<BlockPos> others = new ArrayList<>();
        ChunkPos.rangeClosed(ChunkPos.containing(tank.offset(-TideGlass.RANGE, 0, -TideGlass.RANGE)),
                ChunkPos.containing(tank.offset(TideGlass.RANGE, 0, TideGlass.RANGE))).forEach(pos -> {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
                    if (chunk != null) {
                        chunk.getBlockEntities().values().stream()
                                .filter(entity -> entity instanceof DawnglassBlockEntity
                                        && entity.getBlockState().getValue(DawnglassBlock.CLIMATE) == GlassClimate.SALTED)
                                .map(BlockEntity::getBlockPos)
                                .filter(pane -> inReach.contains(Vec3.atCenterOf(pane)))
                                .forEach(others::add);
                    }
                });
        others.forEach(pane -> level.removeBlock(pane, false));
    }

    private static void needsEyesUnderWater(GameTestHelper helper) {
        fillTank(helper, 1);
        Player player = player(helper, GameType.SURVIVAL);
        after(helper, player, () -> {
            helper.assertTrue(player.isInWater(), "The player should be wading");
            pulse(helper, helper.absolutePos(PANE));
            assertHelped(helper, player, false);
        });
    }

    private static void leavesAPlayerOnLand(GameTestHelper helper) {
        Player player = player(helper, GameType.SURVIVAL);
        after(helper, player, () -> {
            pulse(helper, helper.absolutePos(PANE));
            assertHelped(helper, player, false);
        });
    }

    private static void leavesAnimals(GameTestHelper helper) {
        fillTank(helper, 2);
        Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, TANK);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> {
                    pulse(helper, helper.absolutePos(PANE));
                    helper.assertFalse(cow.hasEffect(MobEffects.CONDUIT_POWER), "Only players get the effect");
                })
                .thenSucceed();
    }

    /** Asked from where a pane would hang, so nothing has to be built that far out. Farther first, or the effect is already there. */
    private static void reachesSixteenBlocks(GameTestHelper helper, Direction.Axis axis) {
        diver(helper, GameType.SURVIVAL, player -> {
            BlockPos stands = player.blockPosition();
            pulse(helper, stands.relative(axis, TideGlass.RANGE + 1));
            assertHelped(helper, player, false);
            pulse(helper, stands.relative(axis, -TideGlass.RANGE - 1));
            assertHelped(helper, player, false);
            pulse(helper, stands.relative(axis, TideGlass.RANGE));
            assertHelped(helper, player, true);
        });
    }

    /** Through the whole chain, twice, with the pane facing a wall. It changes no block, so it gives no signal. */
    private static void placedPaneRenewsIt(GameTestHelper helper) {
        fillTank(helper, 2);
        Player player = player(helper, GameType.CREATIVE);
        helper.setBlock(PANE.west(), Blocks.STONE);
        helper.setBlock(PANE, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, Direction.WEST)
                .setValue(DawnglassBlock.CLIMATE, GlassClimate.SALTED));
        helper.startSequence()
                .thenWaitUntil(() -> assertHelped(helper, player, true))
                .thenExecute(() -> player.removeEffect(MobEffects.CONDUIT_POWER))
                .thenExecuteAfter(Pulse.PERIOD + 5, () -> {
                    assertHelped(helper, player, true);
                    helper.assertFalse(helper.getBlockEntity(PANE, DawnglassBlockEntity.class).isWorking(),
                            "Helping a player gives no signal");
                    player.discard();
                })
                .thenSucceed();
    }

    // Helpers

    /** Checks something about a player whose eyes are under water. */
    private static void diver(GameTestHelper helper, GameType mode, Consumer<Player> check) {
        fillTank(helper, 2);
        Player player = player(helper, mode);
        after(helper, player, () -> {
            helper.assertTrue(player.isUnderWater(), "The player's eyes should be under water");
            helper.assertFalse(player.hasEffect(MobEffects.CONDUIT_POWER), "The effect came too early");
            check.accept(player);
        });
    }

    private static void after(GameTestHelper helper, Player player, Runnable check) {
        helper.startSequence()
                .thenExecuteAfter(SETTLED, check)
                .thenExecute(player::discard)
                .thenSucceed();
    }

    private static void fillTank(GameTestHelper helper, int depth) {
        for (int y = 0; y < depth; y++) {
            BlockPos water = TANK.above(y);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.setBlock(water.relative(side), Blocks.GLASS);
            }
            helper.setBlock(water, Blocks.WATER);
        }
    }

    /** A mock player that is really in the level, so it ticks and can be found. */
    private static Player player(GameTestHelper helper, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(TANK)));
        // A spectator would sink through the floor.
        player.setNoGravity(true);
        helper.getLevel().addFreshEntity(player);
        return player;
    }

    private static void pulse(GameTestHelper helper, BlockPos pane) {
        ClimateEffects.pulse(helper.getLevel(), pane, Direction.WEST, Climate.SALTED);
    }

    private static void assertHelped(GameTestHelper helper, Player player, boolean helped) {
        helper.assertValueEqual(player.hasEffect(MobEffects.CONDUIT_POWER), helped, "whether the player has Conduit Power");
    }
}
