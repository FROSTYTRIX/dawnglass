package net.frostytrix.dawnglass.gametest;

import java.util.List;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Panes hung flat or laid in the floor: how they get there, what they reach, and that the rest works as for upright ones. */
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
        index.test("sneaking_with_empty_hands_turns_the_pane", SkylightTests::turnsAllTheWay, 20);
        index.test("only_sneaking_with_empty_hands_turns_a_pane", SkylightTests::otherwiseStays, 20);
        index.test("laying_a_pane_lifts_who_stands_there", SkylightTests::liftsWhoStandsThere, 20);
        index.test("pane_turns_in_a_passage_two_blocks_high", SkylightTests::turnsInLowPassage, 20);
        index.test("pane_waits_for_who_has_no_room_on_top", SkylightTests::waitsUnderLowCeiling, 20);
        index.test("pane_waits_for_a_rider_with_no_room_on_top", SkylightTests::waitsForRider, 20);
        index.test("floor_pane_reaches_up", SkylightTests::floorPaneReachesUp, 20);
        index.test("turning_keeps_a_floor_pane_in_the_floor", SkylightTests::turningKeepsItInTheFloor, 20);
        index.alone("laying_a_pane_down_keeps_its_night", SkylightTests::keepsItsNight, 200);
        index.test("turning_a_working_pane_ends_its_signal", SkylightTests::turningEndsTheSignal, 200);
        index.test("shears_trim_and_mend_the_frame", SkylightTests::shearsTrim, 20);
        index.test("trimmed_pane_drops_an_ordinary_one", SkylightTests::trimmedDropsOrdinary, 20);
    }

    /** The player looks south, so an upright pane faces north. */
    private static void places(GameTestHelper helper, boolean sneaking, float pitch, Direction expected) {
        place(helper, DawnglassItem.of(GlassClimate.COLD), sneaking, pitch);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, expected);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.CLIMATE, GlassClimate.COLD);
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

    /** Goes through the server's own handling of a click, which decides whether a sneaking player reaches the block. */
    private static void turnsAllTheWay(GameTestHelper helper) {
        for (Direction looking : Direction.Plane.HORIZONTAL) {
            helper.setBlock(ON_FLOOR, pane(GlassClimate.COLD, Direction.NORTH).setValue(DawnglassBlock.TRIMMED, true));
            ServerPlayer player = sneaking(helper, looking);
            click(helper, player);
            BlockState laid = helper.getBlockState(ON_FLOOR);
            helper.assertValueEqual(laid, pane(GlassClimate.COLD, Direction.UP).setValue(DawnglassBlock.TRIMMED, true), "pane laid down");
            AABB box = laid.getShape(helper.getLevel(), helper.absolutePos(ON_FLOOR)).bounds();
            helper.assertValueEqual(box, new AABB(0, 0, 0, 1, 2 / 16.0, 1), "shape of a floor pane");

            click(helper, player);
            helper.assertValueEqual(helper.getBlockState(ON_FLOOR), flat(GlassClimate.COLD).setValue(DawnglassBlock.TRIMMED, true),
                    "pane hung flat");

            click(helper, player);
            helper.assertValueEqual(helper.getBlockState(ON_FLOOR),
                    pane(GlassClimate.COLD, looking.getOpposite()).setValue(DawnglassBlock.TRIMMED, true), "pane stood up");
        }
        helper.succeed();
    }

    private static void otherwiseStays(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR, pane(GlassClimate.COLD, Direction.NORTH));

        ServerPlayer standing = sneaking(helper, Direction.SOUTH);
        standing.setShiftKeyDown(false);
        click(helper, standing);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);

        for (InteractionHand hand : InteractionHand.values()) {
            ServerPlayer holding = sneaking(helper, Direction.SOUTH);
            holding.setItemInHand(hand, new ItemStack(Items.STICK));
            click(helper, holding);
            helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);
        }

        ServerPlayer visitor = sneaking(helper, Direction.SOUTH);
        GameType.ADVENTURE.updatePlayerAbilities(visitor.getAbilities());
        click(helper, visitor);
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);

        helper.succeed();
    }

    /** They stand beside the upright glass, in the same block. */
    private static void liftsWhoStandsThere(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR, pane(GlassClimate.CLEAR, Direction.NORTH));
        Chicken chicken = helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new Vec3(5.5, 1, 5.79));
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(5.5, 1, 5.1));
        double floor = helper.absolutePos(ON_FLOOR).getY();
        Villager below = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(5.5, -0.9, 5.1));
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.UP);
        for (Entity lifted : List.of(chicken, villager)) {
            assertOnGlass(helper, lifted);
        }
        helper.assertTrue(below.getY() < floor, "Whoever is under the floor should stay there");

        // The next turn would hang the glass across them, so it's skipped.
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);
        for (Entity left : List.of(chicken, villager)) {
            assertOnGlass(helper, left);
        }
        helper.succeed();
    }

    /** As tall as a player, in a passage two blocks high. */
    private static void turnsInLowPassage(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.setBlock(ON_FLOOR.above(2), Blocks.STONE);
        Mannequin person = helper.spawn(EntityTypes.MANNEQUIN, new Vec3(5.5, 1, 5.1));
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.UP);
        assertOnGlass(helper, person);
        helper.succeed();
    }

    /** The trapdoor leaves 1.81 blocks for someone 1.8 tall, and nothing for the glass on the floor or across them. */
    private static void waitsUnderLowCeiling(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.setBlock(ON_FLOOR.above(), Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        Mannequin person = helper.spawn(EntityTypes.MANNEQUIN, new Vec3(5.5, 1, 5.1));
        double floor = person.getY();
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);
        helper.assertValueEqual(person.getY(), floor, "height of someone with no room");
        // Both flat positions are skipped, which leaves an upright pane that faces whoever clicks.
        click(helper, sneaking(helper, Direction.EAST));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.WEST);

        person.discard();
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.UP);
        helper.succeed();
    }

    /** The sheep alone would fit under this ceiling, but not whoever rides it. */
    private static void waitsForRider(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.setBlock(ON_FLOOR.above(2), Blocks.STONE);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new Vec3(5.5, 1, 5));
        Chicken rider = helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new Vec3(5.5, 1, 5));
        helper.assertTrue(rider.startRiding(sheep, true, false), "The chicken should ride the sheep");
        sheep.positionRider(rider);
        double ceiling = helper.absolutePos(ON_FLOOR.above(2)).getY();
        helper.assertTrue(rider.getBoundingBox().maxY <= ceiling, "The chicken should fit before the glass is laid");
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.NORTH);

        rider.discard();
        click(helper, sneaking(helper, Direction.SOUTH));
        helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.UP);
        helper.succeed();
    }

    private static void assertOnGlass(GameTestHelper helper, Entity entity) {
        double top = helper.absolutePos(ON_FLOOR).getY() + 2 / 16.0;
        helper.assertTrue(Math.abs(entity.getY() - top) < 0.01, entity.getType() + " should stand at " + top + ", not at " + entity.getY());
    }

    /** As far up as a flat pane reaches down, and nothing below the glass. */
    private static void floorPaneReachesUp(GameTestHelper helper) {
        BlockPos pane = ON_FLOOR.above();
        BlockPos highest = pane.above(5);
        helper.setBlock(highest, Blocks.CAULDRON);
        helper.setBlock(ON_FLOOR, Blocks.CAULDRON);
        helper.setBlock(pane, pane(GlassClimate.WET, Direction.UP));
        pulse(helper, pane);
        helper.assertBlockPresent(Blocks.WATER_CAULDRON, highest);
        helper.assertBlockPresent(Blocks.CAULDRON, ON_FLOOR);
        helper.succeed();
    }

    private static void turningKeepsItInTheFloor(GameTestHelper helper) {
        BlockState floor = pane(GlassClimate.CLEAR, Direction.UP);
        for (Rotation rotation : Rotation.values()) {
            helper.assertValueEqual(floor.rotate(helper.getLevel(), helper.absolutePos(ON_FLOOR), rotation), floor, "rotated floor pane");
        }
        for (Mirror mirror : Mirror.values()) {
            helper.assertValueEqual(floor.mirror(mirror), floor, "mirrored floor pane");
        }
        helper.succeed();
    }

    /** Laid down late in its night, a pane still learns at the next dawn. */
    private static void keepsItsNight(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.DESERT);
        helper.setBlock(ON_FLOOR, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    DawnglassBlockEntity before = helper.getBlockEntity(ON_FLOOR, DawnglassBlockEntity.class);
                    Long placedAt = before.placedAt();
                    helper.assertTrue(placedAt != null, "The pane should have noted when it was placed");
                    click(helper, sneaking(helper, Direction.SOUTH));
                    DawnglassBlockEntity after = helper.getBlockEntity(ON_FLOOR, DawnglassBlockEntity.class);
                    helper.assertTrue(after == before, "The block entity should stay");
                    helper.assertValueEqual(after.placedAt(), placedAt, "time since when the pane waits");
                    helper.setTime(CollectingTests.TOMORROW);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.CLIMATE, GlassClimate.DRY);
                    helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.UP);
                })
                .thenSucceed();
    }

    /** The cauldron is only in reach of the upright pane. Trimming doesn't turn it, so that leaves the signal alone. */
    private static void turningEndsTheSignal(GameTestHelper helper) {
        helper.setBlock(ON_FLOOR.north(), Blocks.CAULDRON);
        helper.setBlock(ON_FLOOR, pane(GlassClimate.WET, Direction.NORTH));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(signal(helper), 15, "signal of a pane at work"))
                .thenExecute(() -> {
                    helper.setBlock(ON_FLOOR, helper.getBlockState(ON_FLOOR).setValue(DawnglassBlock.TRIMMED, true));
                    helper.assertValueEqual(signal(helper), 15, "signal after trimming");
                    click(helper, sneaking(helper, Direction.SOUTH));
                    helper.assertBlockProperty(ON_FLOOR, DawnglassBlock.FACING, Direction.UP);
                    helper.assertValueEqual(signal(helper), 0, "signal after turning");
                })
                .thenSucceed();
    }

    private static int signal(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ON_FLOOR);
        return helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos, Direction.NORTH);
    }

    private static void shearsTrim(GameTestHelper helper) {
        for (Direction facing : Direction.values()) {
            BlockState whole = pane(GlassClimate.COLD, facing);
            helper.setBlock(ON_FLOOR, whole);
            ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            click(helper, player);
            helper.assertValueEqual(helper.getBlockState(ON_FLOOR), whole.setValue(DawnglassBlock.TRIMMED, true), "trimmed pane");
            helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear after one cut");
            click(helper, player);
            helper.assertValueEqual(helper.getBlockState(ON_FLOOR), whole, "mended pane");
            helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 2, "wear after two cuts");
        }
        helper.succeed();
    }

    private static void trimmedDropsOrdinary(GameTestHelper helper) {
        for (GlassClimate climate : GlassClimate.values()) {
            BlockState trimmed = pane(climate, Direction.UP).setValue(DawnglassBlock.TRIMMED, true);
            List<ItemStack> drops = Block.getDrops(trimmed, helper.getLevel(), helper.absolutePos(ON_FLOOR), null);
            helper.assertValueEqual(drops.size(), 1, "stacks dropped");
            helper.assertTrue(ItemStack.matches(drops.getFirst(), DawnglassItem.of(climate)), "A trimmed pane should drop an ordinary one");
        }
        helper.succeed();
    }

    private static ServerPlayer sneaking(GameTestHelper helper, Direction looking) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setYRot(looking.toYRot());
        player.setShiftKeyDown(true);
        return player;
    }

    private static void click(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(ON_FLOOR);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    private static BlockState pane(GlassClimate climate, Direction facing) {
        return flat(climate).setValue(DawnglassBlock.FACING, facing);
    }
}
