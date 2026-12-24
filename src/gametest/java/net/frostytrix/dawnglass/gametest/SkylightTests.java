package net.frostytrix.dawnglass.gametest;

import java.util.List;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Panes hung flat: how they are placed, what they reach below them, and that the rest works as for upright ones. */
final class SkylightTests {
    /** Where a pane is placed by hand, on the floor. */
    private static final BlockPos ON_FLOOR = new BlockPos(5, 1, 5);
    /** From here a flat pane reaches x 3 to 7, z 3 to 7, and y 1 to 5: down to the block standing on the floor. */
    private static final BlockPos HIGH = new BlockPos(5, 6, 5);
    /** One lower, so that the last layer it reaches is the floor itself. */
    private static final BlockPos LOWER = HIGH.below();
    private static final BlockPos LAST_REACHED = HIGH.below(5);

    private SkylightTests() {
    }

    static void addTo(TestIndex index) {
        index.test("sneaking_and_looking_up_places_flat", helper -> places(helper, true, -60, Direction.DOWN), 20);
        index.test("looking_up_alone_places_upright", helper -> places(helper, false, -60, Direction.NORTH), 20);
        index.test("sneaking_alone_places_upright", helper -> places(helper, true, 0, Direction.NORTH), 20);
        index.test("sneaking_and_looking_a_little_up_places_upright", helper -> places(helper, true, -30, Direction.NORTH), 20);
        index.test("turning_keeps_a_flat_pane_flat", SkylightTests::turningKeepsItFlat, 20);
        index.test("flat_pane_freezes_water_below", SkylightTests::freezesWaterBelow, 300);
        index.test("flat_pane_waters_field_below", SkylightTests::watersFieldBelow, 20);
        index.test("floor_stops_flat_pane", SkylightTests::floorStopsIt, 20);
        index.alone("flat_pane_learns_at_dawn", SkylightTests::learnsAtDawn, 200);
        index.test("flat_pane_drops_and_goes_back_up", SkylightTests::dropsAndGoesBackUp, 20);
    }

    /** The player looks south, so an upright pane faces north. */
    private static void places(GameTestHelper helper, boolean sneaking, float pitch, Direction expected) {
        place(helper, DawnglassItem.of(GlassClimate.COLD), sneaking, pitch);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, expected);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.CLIMATE, GlassClimate.COLD);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.PLACED_SINCE_0_4, true);
        helper.succeed();
    }

    private static void turningKeepsItFlat(GameTestHelper helper) {
        for (Rotation rotation : Rotation.values()) {
            helper.setBlock(ON_FLOOR, flat(GlassClimate.CLEAR).rotate(helper.getLevel(), helper.absolutePos(ON_FLOOR), rotation));
            helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.DOWN);
        }
        for (Mirror mirror : Mirror.values()) {
            helper.setBlock(ON_FLOOR, flat(GlassClimate.CLEAR).mirror(mirror));
            helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.DOWN);
        }
        helper.succeed();
    }

    /** Hangs the pane and leaves it to its own pulse. The water is as far down as it can reach. */
    private static void freezesWaterBelow(GameTestHelper helper) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(LAST_REACHED.relative(side), Blocks.STONE);
        }
        helper.setBlock(LAST_REACHED, Blocks.WATER);
        helper.setBlock(HIGH, flat(GlassClimate.COLD));
        helper.succeedWhenBlockPresent(Blocks.ICE, LAST_REACHED);
    }

    /** Finishes within one tick, so dry farmland has no time to turn back to dirt. */
    private static void watersFieldBelow(GameTestHelper helper) {
        for (BlockPos floor : BlockPos.betweenClosed(2, 0, 2, 8, 0, 8)) {
            helper.setBlock(floor.immutable(), Blocks.FARMLAND);
        }
        helper.setBlock(LOWER, flat(GlassClimate.WET));
        pulse(helper, LOWER);
        for (BlockPos floor : BlockPos.betweenClosed(2, 0, 2, 8, 0, 8)) {
            boolean below = Math.abs(floor.getX() - LOWER.getX()) <= 2 && Math.abs(floor.getZ() - LOWER.getZ()) <= 2;
            helper.assertBlockProperty(floor.immutable(), FarmlandBlock.MOISTURE, below ? FarmlandBlock.MAX_MOISTURE : 0);
        }
        helper.succeed();
    }

    /** Then a hole in that floor lets the climate through, so it was the floor that stopped it. */
    private static void floorStopsIt(GameTestHelper helper) {
        BlockPos floor = HIGH.below(3);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) {
            helper.setBlock(pos.immutable(), Blocks.STONE);
        }
        helper.setBlock(LAST_REACHED, Blocks.CAULDRON);
        helper.setBlock(HIGH, flat(GlassClimate.WET));
        pulse(helper, HIGH);
        helper.assertBlockPresent(Blocks.CAULDRON, LAST_REACHED);

        helper.setBlock(floor, Blocks.AIR);
        pulse(helper, HIGH);
        helper.assertBlockPresent(Blocks.WATER_CAULDRON, LAST_REACHED);
        helper.assertBlockProperty(LAST_REACHED, LayeredCauldronBlock.LEVEL, 1);
        helper.succeed();
    }

    private static void learnsAtDawn(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.DESERT);
        helper.setBlock(HIGH, flat(GlassClimate.CLEAR));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(HIGH, DawnglassBlock.CLIMATE, GlassClimate.CLEAR);
                    helper.setTime(CollectingTests.TOMORROW);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(HIGH, DawnglassBlock.CLIMATE, GlassClimate.DRY);
                    helper.assertBlockProperty(HIGH, DawnglassBlock.FACING, Direction.DOWN);
                })
                .thenSucceed();
    }

    /** The drop forgets that it hung flat: it stacks with other panes, and how it goes back is up to the player. */
    private static void dropsAndGoesBackUp(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR, flat(GlassClimate.COLD));
        helper.getLevel().destroyBlock(helper.absolutePos(ON_FLOOR), true);
        List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertValueEqual(drops.size(), 1, "stacks dropped");
        ItemStack dropped = drops.getFirst().getItem().copy();
        drops.getFirst().discard();
        helper.assertTrue(ItemStack.matches(dropped, DawnglassItem.of(GlassClimate.COLD)), "A flat pane should drop a normal one");

        place(helper, dropped.copy(), false, 0);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.CLIMATE, GlassClimate.COLD);

        helper.setBlock(ON_FLOOR, Blocks.AIR);
        place(helper, dropped, true, -90);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.DOWN);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.CLIMATE, GlassClimate.COLD);
        helper.succeed();
    }

    private static void place(GameTestHelper helper, ItemStack stack, boolean sneaking, float pitch) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(Direction.SOUTH.toYRot());
        player.setYHeadRot(Direction.SOUTH.toYRot());
        player.setXRot(pitch);
        player.setShiftKeyDown(sneaking);
        // The game reads the stack from the hand, not from the argument of placeAt.
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, ON_FLOOR.below(), Direction.UP);
    }

    private static void pulse(GameTestHelper helper, BlockPos pane) {
        BlockState state = helper.getBlockState(pane);
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(pane), state.getValue(DawnglassBlock.FACING),
                state.getValue(DawnglassBlock.CLIMATE).core());
    }

    private static BlockState flat(GlassClimate climate) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, Direction.DOWN)
                .setValue(DawnglassBlock.CLIMATE, climate);
    }
}
