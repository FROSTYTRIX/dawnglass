package net.frostytrix.weatherglass.gametest;

import java.util.List;

import net.frostytrix.weatherglass.ModContent;
import net.frostytrix.weatherglass.block.GlassClimate;
import net.frostytrix.weatherglass.block.WeatherglassBlock;
import net.frostytrix.weatherglass.block.WeatherglassBlockEntity;
import net.frostytrix.weatherglass.block.WeatherglassItem;
import net.frostytrix.weatherglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Attacks on the rules in DESIGN.md: what happens when the world, or a second player, interferes. */
final class BreakItTests {
    /** Longer than one pulse, so a pane that checks for dawn only when it pulses still gets its chance. */
    private static final int SETTLE = 120;
    private static final int TWO_PULSES = 210;

    private static final long EVENING = 23_000;
    private static final long NEXT_MORNING = 24_500;

    private static final BlockPos LEFT = new BlockPos(2, 2, 5);
    private static final BlockPos RIGHT = new BlockPos(6, 2, 5);
    private static final BlockPos BETWEEN = new BlockPos(4, 1, 5);

    private BreakItTests() {
    }

    static void addTo(TestIndex index) {
        index.alone("break_saved_before_dawn", BreakItTests::savedBeforeDawn, 400);
        index.alone("break_chunk_unloaded_over_dawn", BreakItTests::chunkUnloadedOverDawn, 20_000);
        index.alone("break_moved_after_dawn", BreakItTests::movedAfterDawn, 500);
        index.alone("break_clock_turned_back", BreakItTests::clockTurnedBack, 500);
        index.alone("break_reach_over_unloaded_chunk", BreakItTests::reachOverUnloadedChunk, 200);
        index.test("break_full_inventory", BreakItTests::fullInventory, 20);
        index.test("break_two_players_one_pane", BreakItTests::twoPlayersOnePane, 40);
        index.test("break_two_players_one_cauldron", BreakItTests::twoPlayersOneCauldron, 20);
        index.test("break_facing_panes_wet_first", helper -> facingPanes(helper, GlassClimate.WET), 20);
        index.test("break_facing_panes_cold_first", helper -> facingPanes(helper, GlassClimate.COLD), 20);
        index.test("break_partner_destroyed", BreakItTests::partnerDestroyed, 300);
        index.test("break_replaced_by_stone", BreakItTests::replacedByStone, 300);
        index.test("break_replaced_by_other_climate", BreakItTests::replacedByOtherClimate, 400);
        index.test("break_explosion", BreakItTests::explosion, 40);
        index.test("break_piston_push", BreakItTests::pistonPush, 60);
        index.test("break_sticky_piston_pull", BreakItTests::stickyPistonPull, 80);
        index.test("break_world_top", BreakItTests::worldTop, 200);
        index.test("break_world_bottom", BreakItTests::worldBottom, 200);
        index.test("break_hopper", BreakItTests::hopper, 100);
        index.test("break_dispenser", BreakItTests::dispenser, 60);
    }

    // ---- Time ----

    /** The time a pane was placed has to survive a save, or a dawn that passed in the meantime is lost. */
    private static void savedBeforeDawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LEFT);
        helper.setBiome(Biomes.DESERT);
        helper.setTime(EVENING);
        placeClear(helper, LEFT);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertClimate(helper, LEFT, GlassClimate.CLEAR);
                    BlockState state = level.getBlockState(pos);
                    CompoundTag saved = helper.getBlockEntity(LEFT, BlockEntity.class).saveWithFullMetadata(level.registryAccess());
                    helper.setBlock(LEFT, Blocks.AIR);
                    helper.setTime(NEXT_MORNING);
                    helper.setBlock(LEFT, state);
                    BlockEntity loaded = BlockEntity.loadStatic(pos, state, saved, level.registryAccess());
                    helper.assertTrue(loaded != null, "the saved pane could not be loaded");
                    level.setBlockEntity(loaded);
                })
                .thenWaitUntil(() -> assertClimate(helper, LEFT, GlassClimate.DRY))
                .thenSucceed();
    }

    /**
     * The same with a real unload: a far chunk is forced, released, and forced again after dawn. The test server runs ticks
     * as fast as it can while chunks load on other threads, so every step waits for the chunk instead of counting ticks.
     */
    private static void chunkUnloadedOverDawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = farMiddle(helper, 64);
        ChunkPos chunk = ChunkPos.containing(pos);
        WeatherglassBlockEntity[] before = new WeatherglassBlockEntity[1];
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(() -> assertTicking(helper, pos, "before the unload"))
                .thenExecute(() -> {
                    fillDesert(helper, pos);
                    helper.setTime(EVENING);
                    level.setBlockAndUpdate(pos, pane(GlassClimate.CLEAR, Direction.NORTH));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(level.getBlockState(pos).getValue(WeatherglassBlock.CLIMATE), GlassClimate.CLEAR,
                            "climate before dawn");
                    before[0] = (WeatherglassBlockEntity) level.getBlockEntity(pos);
                    helper.assertTrue(before[0].placedAt() != null, "the pane never ticked before the unload");
                    level.setChunkForced(chunk.x(), chunk.z(), false);
                })
                .thenWaitUntil(() -> helper.assertTrue(!level.hasChunk(chunk.x(), chunk.z()) && before[0].isRemoved(),
                        "the test server never unloaded the chunk, so this test proves nothing"))
                .thenExecute(() -> {
                    helper.setTime(NEXT_MORNING);
                    level.setChunkForced(chunk.x(), chunk.z(), true);
                    WeatherglassBlockEntity after = (WeatherglassBlockEntity) level.getBlockEntity(pos);
                    helper.assertTrue(after != null, "the pane's block entity didn't come back");
                    helper.assertTrue(after != before[0], "the chunk came back without being reloaded");
                    helper.assertTrue(before[0].placedAt().equals(after.placedAt()),
                            "placed at " + before[0].placedAt() + ", but " + after.placedAt() + " after the reload");
                })
                .thenWaitUntil(() -> assertTicking(helper, pos, "after the reload"))
                .thenWaitUntil(() -> helper.assertTrue(
                        level.getBlockState(pos).getValue(WeatherglassBlock.CLIMATE) == GlassClimate.DRY,
                        "the pane missed a dawn spent unloaded: sees the sky " + level.canSeeSky(pos)
                                + ", in a desert " + level.getBiome(pos).is(Biomes.DESERT)
                                + ", clock " + level.getDefaultClockTime()))
                .thenExecute(() -> {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    level.setChunkForced(chunk.x(), chunk.z(), false);
                })
                .thenSucceed();
    }

    /** A pane picked up in the evening and set down in the morning has not waited for a dawn. */
    private static void movedAfterDawn(GameTestHelper helper) {
        helper.setBiome(Biomes.DESERT);
        helper.setTime(EVENING);
        placeClear(helper, LEFT);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.setBlock(LEFT, Blocks.AIR);
                    helper.setTime(NEXT_MORNING);
                    placeClear(helper, LEFT);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertClimate(helper, LEFT, GlassClimate.CLEAR);
                    helper.setTime(NEXT_MORNING + 24_000);
                })
                .thenWaitUntil(() -> assertClimate(helper, LEFT, GlassClimate.DRY))
                .thenSucceed();
    }

    /** Placed on day 1, clock turned back to day 0: the next dawn must count, not the one after. */
    private static void clockTurnedBack(GameTestHelper helper) {
        helper.setBiome(Biomes.DESERT);
        helper.setTime(24_000 + EVENING);
        placeClear(helper, LEFT);
        helper.startSequence()
                .thenExecuteAfter(10, () -> helper.setTime(1_000))
                .thenExecuteAfter(SETTLE, () -> {
                    assertClimate(helper, LEFT, GlassClimate.CLEAR);
                    helper.setTime(24_100);
                })
                .thenWaitUntil(() -> assertClimate(helper, LEFT, GlassClimate.DRY))
                .thenSucceed();
    }

    // ---- Chunks and world limits ----

    /** A pane two blocks from an unloaded chunk works on the loaded side and never loads the other. */
    private static void reachOverUnloadedChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos forced = ChunkPos.containing(farMiddle(helper, 96));
        int y = helper.absolutePos(LEFT).getY();
        level.setChunkForced(forced.x(), forced.z(), true);
        // Not a sequence: an exception thrown inside one would stop the whole test server.
        helper.runAfterDelay(20, () -> {
            int unloaded = forced.x() + 1;
            while (level.hasChunk(unloaded, forced.z())) {
                unloaded++;
            }
            ChunkPos edge = new ChunkPos(unloaded - 1, forced.z());
            BlockPos pane = new BlockPos(edge.getMaxBlockX() - 2, y, edge.getMiddleBlockZ());
            BlockPos cauldron = pane.east();
            level.setBlockAndUpdate(pane, pane(GlassClimate.WET, Direction.EAST));
            level.setBlockAndUpdate(cauldron, Blocks.CAULDRON.defaultBlockState());
            helper.assertFalse(level.hasChunk(unloaded, forced.z()), "setting up the test loaded the chunk");
            for (GlassClimate climate : List.of(GlassClimate.WET, GlassClimate.COLD, GlassClimate.DRY)) {
                level.setBlockAndUpdate(pane, pane(climate, Direction.EAST));
                ClimateEffects.pulse(level, pane, Direction.EAST, climate.core());
                helper.assertFalse(level.hasChunk(unloaded, forced.z()), "a " + climate + " pulse loaded a chunk");
            }
            helper.assertTrue(level.getBlockState(cauldron).is(Blocks.WATER_CAULDRON),
                    "the pane did nothing on its own side of the border");
            level.setBlockAndUpdate(pane, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(cauldron, Blocks.AIR.defaultBlockState());
            level.setChunkForced(forced.x(), forced.z(), false);
            helper.succeed();
        });
    }

    /** Half the cube is above the world. The pane still snows on the last layer, by hand and on its own. */
    private static void worldTop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pane = helper.absolutePos(LEFT).atY(level.getMaxY());
        BlockPos front = pane.east();
        level.setBlockAndUpdate(front.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pane, pane(GlassClimate.COLD, Direction.EAST));
        ClimateEffects.pulse(level, pane, Direction.EAST, GlassClimate.COLD.core());
        helper.assertTrue(level.getBlockState(front).is(Blocks.SNOW), "no snow at the top of the world");
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    for (BlockPos pos : List.of(front, pane, front.below())) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                })
                .thenSucceed();
    }

    /** Half the cube is below the world. */
    private static void worldBottom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pane = helper.absolutePos(LEFT).atY(level.getMinY());
        BlockPos front = pane.east();
        BlockState oldPane = level.getBlockState(pane);
        BlockState oldFront = level.getBlockState(front);
        level.setBlockAndUpdate(front, Blocks.MUD.defaultBlockState());
        level.setBlockAndUpdate(pane, pane(GlassClimate.DRY, Direction.EAST));
        ClimateEffects.pulse(level, pane, Direction.EAST, GlassClimate.DRY.core());
        helper.assertTrue(level.getBlockState(front).is(Blocks.CLAY), "no clay at the bottom of the world");
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    level.setBlockAndUpdate(pane, oldPane);
                    level.setBlockAndUpdate(front, oldFront);
                })
                .thenSucceed();
    }

    // ---- Players ----

    /** With no free slot, a pane may only join a stack of its own climate, and one that doesn't fit isn't lost. */
    private static void fullInventory(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        inventory.setItem(0, WeatherglassItem.of(GlassClimate.COLD));
        inventory.setItem(1, WeatherglassItem.of(GlassClimate.WET));

        helper.assertTrue(inventory.add(WeatherglassItem.of(GlassClimate.WET)), "a wet pane didn't join the wet stack");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 1, "cold panes");
        helper.assertValueEqual(inventory.getItem(1).getCount(), 2, "wet panes");
        helper.assertValueEqual(climateOf(inventory.getItem(0)), GlassClimate.COLD, "climate of the first stack");
        helper.assertValueEqual(climateOf(inventory.getItem(1)), GlassClimate.WET, "climate of the second stack");

        ItemStack dry = WeatherglassItem.of(GlassClimate.DRY);
        helper.assertFalse(inventory.add(dry), "a dry pane fitted into a full inventory");
        helper.assertValueEqual(dry.getCount(), 1, "dry panes left over");
        helper.assertValueEqual(climateOf(dry), GlassClimate.DRY, "climate of the pane left over");
        helper.succeed();
    }

    private static void twoPlayersOnePane(GameTestHelper helper) {
        helper.setBlock(LEFT, pane(GlassClimate.WET, Direction.EAST));
        BlockPos pos = helper.absolutePos(LEFT);
        for (int i = 0; i < 2; i++) {
            ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
            player.gameMode.destroyBlock(pos);
        }
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertBlockPresent(Blocks.AIR, LEFT);
                    helper.assertValueEqual(droppedPanes(helper, LEFT, GlassClimate.WET), 1, "wet panes dropped");
                    helper.assertItemEntityCountIs(ModContent.WEATHERGLASS_ITEM.get(), LEFT, 5, 1);
                })
                .thenSucceed();
    }

    /** Two buckets on one full cauldron in the same tick: one is filled, and the panes start again from empty. */
    private static void twoPlayersOneCauldron(GameTestHelper helper) {
        helper.setBlock(BETWEEN, powderSnow(3));
        hang(helper, LEFT, GlassClimate.COLD, Direction.EAST);
        hang(helper, RIGHT, GlassClimate.WET, Direction.WEST);
        Player first = helper.makeMockPlayer(GameType.SURVIVAL);
        Player second = helper.makeMockPlayer(GameType.SURVIVAL);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(BETWEEN, first);
        helper.useBlock(BETWEEN, second);
        helper.assertTrue(first.getMainHandItem().is(Items.POWDER_SNOW_BUCKET), "the first player got no powder snow");
        helper.assertTrue(second.getMainHandItem().is(Items.BUCKET), "the second player's bucket changed");
        helper.assertBlockPresent(Blocks.CAULDRON, BETWEEN);
        pulse(helper, RIGHT, GlassClimate.WET, Direction.WEST);
        helper.assertBlockState(BETWEEN, powderSnow(1));
        helper.succeed();
    }

    // ---- Two panes ----

    /** The panes stand inside each other's reach, with the cauldron between them. The order they were hung in can't matter. */
    private static void facingPanes(GameTestHelper helper, GlassClimate first) {
        boolean wetFirst = first == GlassClimate.WET;
        GlassClimate second = wetFirst ? GlassClimate.COLD : GlassClimate.WET;
        helper.setBlock(BETWEEN, Blocks.CAULDRON);
        hang(helper, LEFT, first, Direction.EAST);
        pulse(helper, LEFT, first, Direction.EAST);
        if (wetFirst) {
            helper.assertBlockState(BETWEEN, water(1));
        } else {
            helper.assertBlockPresent(Blocks.CAULDRON, BETWEEN);
        }

        hang(helper, RIGHT, second, Direction.WEST);
        for (int level = 1; level <= 3; level++) {
            // Water turns into powder snow at the level it had, so both orders climb 1, 2, 3.
            if (level % 2 == 1) {
                pulse(helper, RIGHT, second, Direction.WEST);
            } else {
                pulse(helper, LEFT, first, Direction.EAST);
            }
            helper.assertBlockState(BETWEEN, powderSnow(level));
        }
        pulse(helper, LEFT, first, Direction.EAST);
        pulse(helper, RIGHT, second, Direction.WEST);
        helper.assertBlockState(BETWEEN, powderSnow(3));
        helper.succeed();
    }

    /** Once the cold pane is gone, the wet one must neither add powder snow nor pour water on it. */
    private static void partnerDestroyed(GameTestHelper helper) {
        helper.setBlock(BETWEEN, Blocks.CAULDRON);
        hang(helper, LEFT, GlassClimate.COLD, Direction.EAST);
        hang(helper, RIGHT, GlassClimate.WET, Direction.WEST);
        pulse(helper, RIGHT, GlassClimate.WET, Direction.WEST);
        helper.assertBlockState(BETWEEN, powderSnow(1));
        helper.destroyBlock(LEFT);
        helper.startSequence()
                .thenExecuteAfter(TWO_PULSES, () -> helper.assertBlockState(BETWEEN, powderSnow(1)))
                .thenSucceed();
    }

    // ---- The pane goes away ----

    private static void replacedByStone(GameTestHelper helper) {
        helper.setBlock(BETWEEN, Blocks.CAULDRON);
        hang(helper, LEFT, GlassClimate.WET, Direction.EAST);
        helper.setBlock(LEFT, Blocks.STONE);
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(LEFT)) == null, "the pane left its block entity");
        helper.startSequence()
                .thenExecuteAfter(TWO_PULSES, () -> helper.assertBlockPresent(Blocks.CAULDRON, BETWEEN))
                .thenSucceed();
    }

    /** The block entity stays when only the state changes, so it must not remember the old climate. */
    private static void replacedByOtherClimate(GameTestHelper helper) {
        BlockPos mud = BETWEEN.north();
        helper.setBlock(BETWEEN, Blocks.CAULDRON);
        helper.setBlock(mud, Blocks.MUD);
        hang(helper, LEFT, GlassClimate.WET, Direction.EAST);
        hang(helper, LEFT, GlassClimate.DRY, Direction.EAST);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.CLAY, mud))
                .thenExecuteAfter(SETTLE, () -> helper.assertBlockPresent(Blocks.CAULDRON, BETWEEN))
                .thenSucceed();
    }

    /** A creeper-sized blast, with vanilla's drop decay on: a pane "always drops", and with its climate. */
    private static void explosion(GameTestHelper helper) {
        BlockPos center = new BlockPos(5, 4, 5);
        GlassClimate[] climates = {GlassClimate.CLEAR, GlassClimate.WET};
        int placed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            if (!pos.equals(center)) {
                hang(helper, pos.immutable(), climates[placed++ % 2], Direction.NORTH);
            }
        }
        Vec3 middle = Vec3.atCenterOf(helper.absolutePos(center));
        helper.getLevel().explode(null, middle.x, middle.y, middle.z, 2.0F, Level.ExplosionInteraction.MOB);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertBlockNotPresent(ModContent.WEATHERGLASS.get(), center.north());
                    helper.assertValueEqual(droppedPanes(helper, center, GlassClimate.CLEAR), 4, "clear panes dropped");
                    helper.assertValueEqual(droppedPanes(helper, center, GlassClimate.WET), 4, "wet panes dropped");
                })
                .thenSucceed();
    }

    private static void pistonPush(GameTestHelper helper) {
        BlockPos piston = new BlockPos(4, 1, 5);
        BlockState pane = pane(GlassClimate.COLD, Direction.NORTH);
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(piston.east(), pane);
        helper.setBlock(piston.west(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertBlockProperty(piston, BlockStateProperties.EXTENDED, false);
                    helper.assertBlockState(piston.east(), pane);
                })
                .thenSucceed();
    }

    private static void stickyPistonPull(GameTestHelper helper) {
        BlockPos piston = new BlockPos(4, 1, 5);
        BlockPos power = piston.west();
        BlockPos target = piston.east(2);
        BlockState pane = pane(GlassClimate.COLD, Direction.NORTH);
        helper.setBlock(piston, Blocks.STICKY_PISTON.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(target, pane);
        helper.setBlock(power, Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertBlockProperty(piston, BlockStateProperties.EXTENDED, true);
                    helper.setBlock(power, Blocks.AIR);
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertBlockProperty(piston, BlockStateProperties.EXTENDED, false);
                    helper.assertBlockState(target, pane);
                })
                .thenSucceed();
    }

    // ---- Machines ----

    /** A hopper keeps the climate of a dropped pane, and leaves a placed one alone. */
    private static void hopper(GameTestHelper helper) {
        BlockPos collecting = new BlockPos(3, 1, 3);
        BlockPos under = new BlockPos(7, 1, 7);
        helper.setBlock(collecting, Blocks.HOPPER);
        helper.setBlock(under, Blocks.HOPPER);
        hang(helper, under.above(), GlassClimate.CLEAR, Direction.NORTH);
        Vec3 above = Vec3.atBottomCenterOf(helper.absolutePos(collecting.above()));
        helper.getLevel().addFreshEntity(
                new ItemEntity(helper.getLevel(), above.x, above.y, above.z, WeatherglassItem.of(GlassClimate.DRY), 0, 0, 0));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    ItemStack held = helper.getBlockEntity(collecting, HopperBlockEntity.class).getItem(0);
                    helper.assertTrue(ItemStack.isSameItemSameComponents(held, WeatherglassItem.of(GlassClimate.DRY)),
                            "the hopper holds " + held + " instead of a dry pane");
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertContainerEmpty(under);
                    helper.assertBlockPresent(ModContent.WEATHERGLASS.get(), under.above());
                })
                .thenSucceed();
    }

    /** Dispensers have no rule for panes, so they throw the item out, climate and all. */
    private static void dispenser(GameTestHelper helper) {
        BlockPos dispenser = new BlockPos(4, 1, 5);
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.getBlockEntity(dispenser, DispenserBlockEntity.class).setItem(0, WeatherglassItem.of(GlassClimate.WET));
        helper.setBlock(dispenser.west(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(15, () -> {
                    helper.assertContainerEmpty(dispenser);
                    helper.assertBlockPresent(Blocks.AIR, dispenser.east());
                    helper.assertValueEqual(droppedPanes(helper, dispenser, GlassClimate.WET), 1, "wet panes thrown out");
                })
                .thenSucceed();
    }

    // ---- Helpers ----

    private static BlockState pane(GlassClimate climate, Direction front) {
        return ModContent.WEATHERGLASS.get().defaultBlockState()
                .setValue(WeatherglassBlock.FACING, front)
                .setValue(WeatherglassBlock.CLIMATE, climate);
    }

    private static BlockState water(int level) {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, level);
    }

    private static BlockState powderSnow(int level) {
        return Blocks.POWDER_SNOW_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, level);
    }

    private static void hang(GameTestHelper helper, BlockPos pos, GlassClimate climate, Direction front) {
        helper.setBlock(pos, pane(climate, front));
    }

    private static void pulse(GameTestHelper helper, BlockPos pos, GlassClimate climate, Direction front) {
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(pos), front, climate.core());
    }

    /** Places a clear pane the way a player does, from the item. */
    private static void placeClear(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = WeatherglassItem.of(GlassClimate.CLEAR);
        // The placement reads the item from the player's hand, not from the stack passed to placeAt.
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, pos.below(), Direction.UP);
        assertClimate(helper, pos, GlassClimate.CLEAR);
    }

    private static void assertClimate(GameTestHelper helper, BlockPos pos, GlassClimate climate) {
        helper.assertBlockProperty(pos, WeatherglassBlock.CLIMATE, climate);
    }

    private static GlassClimate climateOf(ItemStack stack) {
        GlassClimate climate = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(WeatherglassBlock.CLIMATE);
        return climate == null ? GlassClimate.CLEAR : climate;
    }

    private static int droppedPanes(GameTestHelper helper, BlockPos near, GlassClimate climate) {
        ItemStack expected = WeatherglassItem.of(climate);
        int count = 0;
        for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, near, 5)) {
            if (ItemStack.isSameItemSameComponents(entity.getItem(), expected)) {
                count += entity.getItem().getCount();
            }
        }
        return count;
    }

    /** The middle of a chunk far enough away that no test room keeps it loaded. */
    private static BlockPos farMiddle(GameTestHelper helper, int chunksAway) {
        BlockPos here = helper.absolutePos(LEFT);
        ChunkPos chunk = ChunkPos.containing(here);
        return new ChunkPos(chunk.x() + chunksAway, chunk.z()).getMiddleBlockPosition(here.getY());
    }

    private static void assertTicking(GameTestHelper helper, BlockPos pos, String when) {
        helper.assertTrue(helper.getLevel().isPositionTickingWithEntitiesLoaded(ChunkPos.pack(pos)),
                "the far chunk never started ticking " + when);
    }

    private static void fillDesert(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        FillBiomeCommand.fill(level, pos.offset(-4, -4, -4), pos.offset(4, 4, 4),
                level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.DESERT));
        helper.assertTrue(level.getBiome(pos).is(Biomes.DESERT), "the far chunk isn't a desert");
    }
}
