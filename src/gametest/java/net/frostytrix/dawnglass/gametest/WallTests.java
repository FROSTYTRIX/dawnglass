package net.frostytrix.dawnglass.gametest;

import java.util.List;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Fits the wall: vanilla panes and bars reach out to a pane standing in line with them. */
final class WallTests {
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);
    private static final List<Block> THIN = List.of(Blocks.GLASS_PANE, Blocks.IRON_BARS);

    private WallTests() {
    }

    static void addTo(TestIndex index) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            index.test("wall_joins_in_line_facing_" + facing.getSerializedName(), helper -> joinsInLine(helper, facing), 20);
        }
        index.test("wall_ignores_flat_pane", WallTests::ignoresFlatPane, 20);
        index.test("wall_joins_when_placed_second", WallTests::joinsWhenPlacedSecond, 20);
        index.test("wall_lets_go_when_pane_is_broken", WallTests::letsGoWhenPaneIsBroken, 20);
    }

    /** Whatever the climate, both ends join, and what stands in front or behind doesn't. */
    private static void joinsInLine(GameTestHelper helper, Direction facing) {
        for (Block thin : THIN) {
            surround(helper, thin);
            for (GlassClimate climate : GlassClimate.values()) {
                helper.setBlock(MIDDLE, Blocks.AIR);
                helper.setBlock(MIDDLE, pane(climate, facing));
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    assertJoined(helper, side, side.getAxis() != facing.getAxis());
                }
            }
        }
        helper.succeed();
    }

    private static void ignoresFlatPane(GameTestHelper helper) {
        for (Block thin : THIN) {
            surround(helper, thin);
            helper.setBlock(MIDDLE, Blocks.AIR);
            helper.setBlock(MIDDLE, pane(GlassClimate.CLEAR, Direction.DOWN));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                assertJoined(helper, side, false);
            }
        }
        helper.succeed();
    }

    /** By hand, beside a pane that is already there: that is a different question to the same block. */
    private static void joinsWhenPlacedSecond(GameTestHelper helper) {
        for (Block thin : THIN) {
            helper.setBlock(MIDDLE, pane(GlassClimate.CLEAR, Direction.NORTH));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos pos = MIDDLE.relative(side);
                helper.setBlock(pos, Blocks.AIR);
                Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                ItemStack stack = new ItemStack(thin);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                helper.placeAt(player, stack, pos.below(), Direction.UP);
                helper.assertBlockPresent(thin, pos);
                assertJoined(helper, side, side.getAxis() == Direction.Axis.X);
            }
        }
        helper.succeed();
    }

    private static void letsGoWhenPaneIsBroken(GameTestHelper helper) {
        surround(helper, Blocks.GLASS_PANE);
        helper.setBlock(MIDDLE, pane(GlassClimate.CLEAR, Direction.NORTH));
        assertJoined(helper, Direction.EAST, true);
        helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE), false);
        assertJoined(helper, Direction.EAST, false);
        helper.succeed();
    }

    private static void surround(GameTestHelper helper, Block thin) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(MIDDLE.relative(side), thin);
        }
    }

    /** Whether the block on that side of the pane reaches back towards it. */
    private static void assertJoined(GameTestHelper helper, Direction side, boolean expected) {
        helper.assertBlockProperty(MIDDLE.relative(side), CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(side.getOpposite()), expected);
    }

    private static BlockState pane(GlassClimate climate, Direction facing) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate);
    }
}
