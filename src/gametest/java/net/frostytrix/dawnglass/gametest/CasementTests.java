package net.frostytrix.dawnglass.gametest;

import java.util.List;
import java.util.Optional;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.CasementBlock;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Dawn;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A pane that opens: how it is made and moved, and that its climate rests while it is open. */
final class CasementTests {
    private static final int ON = 15;
    private static final int TWO_PULSES = 2 * Pulse.PERIOD + 10;

    /** On the floor, looking north. */
    private static final BlockPos PANE = new BlockPos(5, 1, 8);
    private static final BlockPos CAULDRON = new BlockPos(5, 1, 5);
    /** Away from what the pane reaches. */
    private static final BlockPos POWER = PANE.east();
    private static final BlockPos COMPARATOR = PANE.south();

    private CasementTests() {
    }

    static void addTo(TestIndex index) {
        for (GlassClimate climate : GlassClimate.values()) {
            String name = climate.getSerializedName();
            index.test("casement_recipe_keeps_climate_" + name, helper -> recipeKeepsClimate(helper, climate), 20);
            index.test("casement_comes_apart_" + name, helper -> comesApart(helper, climate), 20);
            index.test("casement_drops_with_climate_" + name, helper -> dropsWithClimate(helper, climate), 20);
        }
        index.test("only_one_casement_alone_comes_apart", CasementTests::onlyOneAloneComesApart, 20);
        index.test("casement_opens_and_closes_by_hand", CasementTests::opensAndClosesByHand, 20);
        index.test("casement_follows_redstone", CasementTests::followsRedstone, 20);
        index.test("casement_placed_beside_power_is_open", CasementTests::placedBesidePowerIsOpen, 20);
        index.test("casement_is_placed_like_a_pane", CasementTests::isPlacedLikeAPane, 20);
        index.test("flat_casement_picks_its_side_like_a_trapdoor", CasementTests::picksItsSideLikeATrapdoor, 20);
        index.test("flat_casement_turns_with_its_side", CasementTests::turnsWithItsSide, 20);
        index.test("casement_frees_the_way", CasementTests::freesTheWay, 20);
        index.test("casement_keeps_rain_out", CasementTests::keepsRainOut, 20);
        index.test("casement_rests_while_open", CasementTests::restsWhileOpen, 700);
        index.test("casement_signal_stops_when_opened", CasementTests::signalStopsWhenOpened, 400);
        index.test("open_casement_reaches_nothing", CasementTests::openReachesNothing, 20);
        index.test("open_casement_holds_nothing_still", CasementTests::openHoldsNothingStill, 20);
        index.alone("closed_casement_learns", CasementTests::closedLearns, 200);
        index.alone("open_casement_misses_the_dawn", CasementTests::openMissesTheDawn, 400);
    }

    // Item

    private static void recipeKeepsClimate(GameTestHelper helper, GlassClimate climate) {
        CraftingInput grid = CraftingInput.of(2, 1, List.of(DawnglassItem.of(climate), copperTrapdoor()));
        CraftingRecipe recipe = recipeFor(helper, grid)
                .orElseThrow(() -> helper.assertionException("a pane and a copper trapdoor should make a casement"));
        assertSame(helper, recipe.assemble(grid), item(climate));
        helper.assertTrue(recipe.getRemainingItems(grid).stream().allMatch(ItemStack::isEmpty), "making a casement should leave nothing");
        helper.succeed();
    }

    /** The pane comes out as it went in, and the trapdoor stays: as much as the casement was made of, and no more. */
    private static void comesApart(GameTestHelper helper, GlassClimate climate) {
        ItemStack casement = item(climate);
        ItemStack pane = DawnglassItem.of(climate);
        assertComesApart(helper, casement, pane);

        casement.set(DataComponents.CUSTOM_NAME, Component.literal("Kitchen"));
        pane.set(DataComponents.CUSTOM_NAME, Component.literal("Kitchen"));
        assertComesApart(helper, casement, pane);
        helper.succeed();
    }

    private static void assertComesApart(GameTestHelper helper, ItemStack casement, ItemStack pane) {
        CraftingInput grid = CraftingInput.of(1, 1, List.of(casement));
        CraftingRecipe recipe = recipeFor(helper, grid).orElseThrow(() -> helper.assertionException("a casement should come apart"));
        assertSame(helper, recipe.assemble(grid), pane);
        List<ItemStack> left = recipe.getRemainingItems(grid);
        helper.assertValueEqual(left.size(), 1, "slots left");
        assertSame(helper, left.getFirst(), copperTrapdoor());
    }

    private static void onlyOneAloneComesApart(GameTestHelper helper) {
        ItemStack casement = item(GlassClimate.COLD);
        for (ItemStack other : List.of(casement, DawnglassItem.of(GlassClimate.COLD), copperTrapdoor())) {
            helper.assertTrue(recipeFor(helper, CraftingInput.of(2, 1, List.of(casement, other))).isEmpty(),
                    "a casement should craft into nothing with " + other);
        }
        helper.succeed();
    }

    private static Optional<CraftingRecipe> recipeFor(GameTestHelper helper, CraftingInput grid) {
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).map(RecipeHolder::value);
    }

    private static ItemStack copperTrapdoor() {
        return new ItemStack(Items.COPPER_TRAPDOOR.weathering().unaffected());
    }

    private static void assertSame(GameTestHelper helper, ItemStack stack, ItemStack expected) {
        helper.assertTrue(ItemStack.matches(stack, expected), "expected " + expected + " but got " + stack);
    }


    private static void dropsWithClimate(GameTestHelper helper, GlassClimate climate) {
        helper.setBlock(PANE, casement(climate).setValue(CasementBlock.OPEN, true));
        helper.getLevel().destroyBlock(helper.absolutePos(PANE), true);
        List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertValueEqual(drops.size(), 1, "stacks dropped");
        helper.assertTrue(ItemStack.matches(drops.getFirst().getItem(), item(climate)),
                "it should drop like one from the creative menu, not " + drops.getFirst().getItem());
        helper.succeed();
    }

    // Opening

    private static void opensAndClosesByHand(GameTestHelper helper) {
        helper.setBlock(PANE, casement(GlassClimate.COLD));
        assertOpen(helper, false);
        helper.useBlock(PANE);
        assertOpen(helper, true);
        helper.useBlock(PANE);
        assertOpen(helper, false);

        // On a pane this lays it in the floor. A casement only opens.
        Player sneaking = helper.makeMockPlayer(GameType.SURVIVAL);
        sneaking.setShiftKeyDown(true);
        helper.useBlock(PANE, sneaking);
        assertOpen(helper, true);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.NORTH);
        helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.COLD);
        helper.succeed();
    }

    private static void followsRedstone(GameTestHelper helper) {
        helper.setBlock(PANE, casement(GlassClimate.COLD));
        helper.setBlock(POWER, Blocks.REDSTONE_BLOCK);
        assertOpen(helper, true);
        helper.setBlock(POWER, Blocks.AIR);
        assertOpen(helper, false);

        // Opened by hand first, power changes nothing, and losing it closes the casement.
        helper.useBlock(PANE);
        helper.setBlock(POWER, Blocks.REDSTONE_BLOCK);
        assertOpen(helper, true);
        helper.setBlock(POWER, Blocks.AIR);
        assertOpen(helper, false);
        helper.succeed();
    }

    private static void placedBesidePowerIsOpen(GameTestHelper helper) {
        helper.setBlock(POWER, Blocks.REDSTONE_BLOCK);
        place(helper, false, 0);
        assertOpen(helper, true);
        helper.setBlock(POWER, Blocks.AIR);
        assertOpen(helper, false);
        helper.succeed();
    }

    /** The player looks south, so an upright casement faces north. */
    private static void isPlacedLikeAPane(GameTestHelper helper) {
        place(helper, false, 0);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.NORTH);
        helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.COLD);
        assertOpen(helper, false);

        helper.setBlock(PANE, Blocks.AIR);
        place(helper, true, -60);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.DOWN);

        helper.setBlock(PANE, Blocks.AIR);
        place(helper, true, 60);
        helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.NORTH);
        helper.succeed();
    }

    /** Compared with a real trapdoor placed by the same player on the same face. A trapdoor rests opposite its facing. */
    private static void picksItsSideLikeATrapdoor(GameTestHelper helper) {
        ItemStack trapdoor = new ItemStack(Items.OAK_TRAPDOOR);
        for (Direction looking : Direction.Plane.HORIZONTAL) {
            for (Direction clicked : Direction.values()) {
                placeAgainst(helper, trapdoor.copy(), looking, clicked, true, -60);
                Direction expected = helper.getBlockState(PANE).getValue(TrapDoorBlock.FACING).getOpposite();
                helper.assertValueEqual(expected, clicked.getAxis().isHorizontal() ? clicked.getOpposite() : looking,
                        "side of a trapdoor placed looking " + looking + " on a " + clicked + " face");
                helper.setBlock(PANE, Blocks.AIR);

                placeAgainst(helper, item(GlassClimate.COLD), looking, clicked, true, -60);
                helper.assertBlockProperty(PANE, DawnglassBlock.FACING, Direction.DOWN);
                helper.assertBlockProperty(PANE, CasementBlock.HINGE, expected);
                helper.setBlock(PANE, Blocks.AIR);

                placeAgainst(helper, item(GlassClimate.COLD), looking, clicked, false, 0);
                helper.assertBlockProperty(PANE, DawnglassBlock.FACING, looking.getOpposite());
                helper.assertBlockProperty(PANE, CasementBlock.HINGE, Direction.NORTH);
                helper.setBlock(PANE, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    private static void turnsWithItsSide(GameTestHelper helper) {
        BlockState upright = casement(GlassClimate.CLEAR);
        BlockState flat = upright.setValue(DawnglassBlock.FACING, Direction.DOWN).setValue(CasementBlock.HINGE, Direction.EAST);
        for (Rotation rotation : Rotation.values()) {
            BlockState turned = flat.rotate(helper.getLevel(), helper.absolutePos(PANE), rotation);
            helper.assertValueEqual(CasementBlock.restingSide(turned), rotation.rotate(Direction.EAST), "side after " + rotation);
            helper.assertValueEqual(upright.rotate(helper.getLevel(), helper.absolutePos(PANE), rotation).getValue(CasementBlock.HINGE),
                    Direction.NORTH, "unused side of an upright casement after " + rotation);
        }
        for (Mirror mirror : Mirror.values()) {
            helper.assertValueEqual(CasementBlock.restingSide(flat.mirror(mirror)), mirror.mirror(Direction.EAST), "side after " + mirror);
        }
        helper.succeed();
    }

    /** Closed, something is in the middle of the block. Open, everything is against the side the model shows. */
    private static void freesTheWay(GameTestHelper helper) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState upright = casement(GlassClimate.CLEAR).setValue(DawnglassBlock.FACING, side.getCounterClockWise());
            assertRestsOn(helper, upright, side);
            BlockState flat = casement(GlassClimate.CLEAR).setValue(DawnglassBlock.FACING, Direction.DOWN).setValue(CasementBlock.HINGE, side);
            assertRestsOn(helper, flat, side);
        }
        helper.succeed();
    }

    private static void assertRestsOn(GameTestHelper helper, BlockState closed, Direction side) {
        helper.setBlock(PANE, closed);
        helper.assertTrue(shape(helper).contains(0.5, 0.5, 0.5), "closed, it should block the way: " + closed);

        helper.setBlock(PANE, closed.setValue(CasementBlock.OPEN, true));
        AABB open = shape(helper);
        helper.assertFalse(open.intersects(0.15, 0.15, 0.15, 0.85, 0.85, 0.85), "open, it should free the way: " + closed);
        helper.assertTrue(open.contains(0.5 + side.getStepX() * 0.45, 0.5, 0.5 + side.getStepZ() * 0.45),
                "open, it should rest on the " + side + " side: " + closed);
    }

    private static void keepsRainOut(GameTestHelper helper) {
        BlockPos roof = PANE.above(4);
        BlockPos absolute = helper.absolutePos(roof);
        for (boolean open : new boolean[] {false, true}) {
            helper.setBlock(roof, casement(GlassClimate.CLEAR).setValue(DawnglassBlock.FACING, Direction.DOWN).setValue(CasementBlock.OPEN, open));
            helper.assertValueEqual(helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, absolute.getX(), absolute.getZ()),
                    absolute.getY() + 1, "height where rain lands, open: " + open);
        }
        helper.succeed();
    }

    // Its climate

    private static void restsWhileOpen(GameTestHelper helper) {
        helper.setBlock(CAULDRON, Blocks.CAULDRON);
        helper.setBlock(PANE, casement(GlassClimate.WET).setValue(CasementBlock.OPEN, true));
        helper.startSequence()
                .thenExecuteFor(TWO_PULSES, () -> helper.assertBlockPresent(Blocks.CAULDRON, CAULDRON))
                .thenExecute(() -> helper.useBlock(PANE))
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.WATER_CAULDRON, CAULDRON))
                .thenSucceed();
    }

    /** Closed again, it has to work once more before it signals. */
    private static void signalStopsWhenOpened(GameTestHelper helper) {
        helper.setBlock(CAULDRON, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        helper.setBlock(PANE, casement(GlassClimate.WET));
        helper.setBlock(COMPARATOR, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.NORTH));
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, ON))
                .thenExecute(() -> {
                    helper.useBlock(PANE);
                    helper.assertFalse(helper.getBlockEntity(PANE, DawnglassBlockEntity.class).isWorking(), "an open casement still works");
                })
                .thenWaitUntil(() -> assertSignal(helper, 0))
                .thenExecute(() -> {
                    helper.useBlock(PANE);
                    helper.assertFalse(helper.getBlockEntity(PANE, DawnglassBlockEntity.class).isWorking(),
                            "a closed casement took up its old signal");
                })
                .thenSucceed();
    }

    /** Mixtures, frogs and the hush all ask one of these two. */
    private static void openReachesNothing(GameTestHelper helper) {
        BlockPos target = helper.absolutePos(CAULDRON);
        for (GlassClimate climate : GlassClimate.values()) {
            if (climate == GlassClimate.CLEAR) {
                continue;
            }
            Climate core = climate.core();
            helper.setBlock(PANE, casement(climate));
            helper.assertTrue(DawnglassBlock.isAtWork(helper.getBlockState(PANE)), "closed, it should be at work: " + climate);
            helper.assertTrue(ClimateEffects.reaches(helper.getLevel(), target, core), "closed, it should reach the block: " + climate);
            helper.useBlock(PANE);
            helper.assertFalse(DawnglassBlock.isAtWork(helper.getBlockState(PANE)), "open, it should rest: " + climate);
            helper.assertFalse(ClimateEffects.reaches(helper.getLevel(), target, core), "open, it should reach nothing: " + climate);
            helper.setBlock(PANE, Blocks.AIR);
        }
        helper.succeed();
    }

    private static void openHoldsNothingStill(GameTestHelper helper) {
        BlockPos target = helper.absolutePos(CAULDRON);
        helper.setBlock(PANE, casement(GlassClimate.STILLED));
        // A block entity is only loaded on the next tick, and that is when it starts to hold.
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(StillGlass.holds(helper.getLevel(), target), "closed, it should hold the block");
            helper.useBlock(PANE);
            helper.assertFalse(StillGlass.holds(helper.getLevel(), target), "open, it should let go");
            helper.useBlock(PANE);
            helper.assertTrue(StillGlass.holds(helper.getLevel(), target), "closed again, it should hold the block again");
            helper.succeed();
        });
    }

    /** The ocean only teaches panes placed in 0.4. A casement always counts as one. */
    private static void closedLearns(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.OCEAN);
        helper.setBlock(PANE, casement(GlassClimate.CLEAR));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.SALTED);
                    helper.assertBlockPresent(ModContent.CASEMENT.get(), PANE);
                })
                .thenSucceed();
    }

    /** Closed after that dawn, it waits for the next one. */
    private static void openMissesTheDawn(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.SWAMP);
        helper.setBlock(PANE, casement(GlassClimate.CLEAR).setValue(CasementBlock.OPEN, true));
        helper.startSequence()
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.setTime(CollectingTests.TOMORROW))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.CLEAR);
                    helper.useBlock(PANE);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.CLEAR);
                    helper.setTime(CollectingTests.TOMORROW + Dawn.DAY);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, GlassClimate.WET))
                .thenSucceed();
    }

    // Shared

    private static BlockState casement(GlassClimate climate) {
        return ModContent.CASEMENT.get().defaultBlockState().setValue(DawnglassBlock.CLIMATE, climate);
    }

    private static ItemStack item(GlassClimate climate) {
        return DawnglassItem.of(ModContent.CASEMENT_ITEM.get(), climate);
    }

    private static void place(GameTestHelper helper, boolean sneaking, float pitch) {
        ItemStack stack = item(GlassClimate.COLD);
        helper.placeAt(placer(helper, stack, Direction.SOUTH, sneaking, pitch), stack, PANE.below(), Direction.UP);
    }

    /** Clicks this face of a real block next to the pane's spot. {@code placeAt} clicks the empty spot, which no wall can answer. */
    private static void placeAgainst(GameTestHelper helper, ItemStack stack, Direction looking, Direction clicked, boolean sneaking,
            float pitch) {
        BlockPos wall = PANE.relative(clicked.getOpposite());
        BlockState before = helper.getBlockState(wall);
        helper.setBlock(wall, Blocks.STONE);
        BlockPos absolute = helper.absolutePos(wall);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).relative(clicked, 0.5), clicked, absolute, false);
        stack.useOn(new UseOnContext(placer(helper, stack, looking, sneaking, pitch), InteractionHand.MAIN_HAND, hit));
        helper.setBlock(wall, before);
    }

    private static Player placer(GameTestHelper helper, ItemStack stack, Direction looking, boolean sneaking, float pitch) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(looking.toYRot());
        player.setYHeadRot(looking.toYRot());
        player.setXRot(pitch);
        player.setShiftKeyDown(sneaking);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static AABB shape(GameTestHelper helper) {
        return helper.getBlockState(PANE).getCollisionShape(helper.getLevel(), helper.absolutePos(PANE)).bounds();
    }

    private static void assertOpen(GameTestHelper helper, boolean open) {
        helper.assertBlockPresent(ModContent.CASEMENT.get(), PANE);
        helper.assertBlockProperty(PANE, CasementBlock.OPEN, open);
    }

    private static void assertSignal(GameTestHelper helper, int expected) {
        helper.assertValueEqual(helper.getBlockEntity(COMPARATOR, ComparatorBlockEntity.class).getOutputSignal(), expected, "comparator output");
    }
}
