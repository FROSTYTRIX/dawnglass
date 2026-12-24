package net.frostytrix.dawnglass.gametest;

import java.util.List;
import java.util.function.Function;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.FrogVariant;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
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
        index.test("break_explosion", helper -> explosion(helper, Direction.NORTH), 40);
        index.test("break_piston_push", helper -> pistonPush(helper, Direction.NORTH), 60);
        index.test("break_sticky_piston_pull", BreakItTests::stickyPistonPull, 80);
        index.test("break_world_top", BreakItTests::worldTop, 200);
        index.test("break_world_bottom", BreakItTests::worldBottom, 200);
        index.test("break_hopper", BreakItTests::hopper, 100);
        index.test("break_dispenser", BreakItTests::dispenser, 60);

        index.test("break_pane_saved_by_0_1", BreakItTests::paneSavedByFirstVersion, 300);
        index.test("break_signal_over_chunk_unload", BreakItTests::signalOverChunkUnload, 20_000);
        index.test("break_signal_through_solid_block", BreakItTests::signalThroughSolidBlock, 500);
        index.test("break_pane_behind_solid_block_destroyed", BreakItTests::paneBehindSolidBlockDestroyed, 300);
        index.test("break_working_pane_set_to_clear", BreakItTests::workingPaneSetToClear, 300);
        index.test("break_two_signals_one_cauldron", BreakItTests::twoSignalsOneCauldron, 900);
        index.test("break_flat_pane_world_top", BreakItTests::flatPaneWorldTop, 200);
        index.test("break_flat_pane_world_bottom", BreakItTests::flatPaneWorldBottom, 200);
        index.test("break_flat_pane_piston_push", helper -> pistonPush(helper, Direction.DOWN), 60);
        index.test("break_flat_pane_explosion", helper -> explosion(helper, Direction.DOWN), 40);
        index.test("break_flat_panes_stacked", BreakItTests::flatPanesStacked, 20);
        index.test("break_flat_pane_keeps_rain_out", BreakItTests::flatPaneKeepsRainOut, 20);
        index.test("break_frog_full_mob_cap", BreakItTests::frogWithFullMobCap, 60);
        index.test("break_frog_keeps_name_and_leash", BreakItTests::frogKeepsNameAndLeash, 20);
        index.test("break_frog_beside_unloaded_chunk", BreakItTests::frogBesideUnloadedChunk, 200);
        index.test("break_two_frogs_one_tick", BreakItTests::twoFrogsOneTick, 20);

        index.alone("break_sign_at_snow_line", BreakItTests::signAtSnowLine, 400);
        index.alone("break_sign_at_biome_border", BreakItTests::signAtBiomeBorder, 400);
        index.alone("break_sign_under_one_leaf", BreakItTests::signUnderOneLeaf, 400);
        index.alone("break_sign_at_night_in_rain", BreakItTests::signAtNightInRain, 600);
        index.alone("break_sign_world_top", BreakItTests::signWorldTop, 400);
        index.alone("break_sign_world_bottom", BreakItTests::signWorldBottom, 400);
        index.alone("break_sign_under_water", BreakItTests::signUnderWater, 400);
        index.test("break_sign_nether_and_end", BreakItTests::signNetherAndEnd, 100);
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
        DawnglassBlockEntity[] before = new DawnglassBlockEntity[1];
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(() -> assertTicking(helper, pos, "before the unload"))
                .thenExecute(() -> {
                    fillDesert(helper, pos);
                    helper.setTime(EVENING);
                    level.setBlockAndUpdate(pos, pane(GlassClimate.CLEAR, Direction.NORTH));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(level.getBlockState(pos).getValue(DawnglassBlock.CLIMATE), GlassClimate.CLEAR,
                            "climate before dawn");
                    before[0] = (DawnglassBlockEntity) level.getBlockEntity(pos);
                    helper.assertTrue(before[0].placedAt() != null, "the pane never ticked before the unload");
                    level.setChunkForced(chunk.x(), chunk.z(), false);
                })
                .thenWaitUntil(() -> helper.assertTrue(!level.hasChunk(chunk.x(), chunk.z()) && before[0].isRemoved(),
                        "the test server never unloaded the chunk, so this test proves nothing"))
                .thenExecute(() -> {
                    helper.setTime(NEXT_MORNING);
                    level.setChunkForced(chunk.x(), chunk.z(), true);
                    DawnglassBlockEntity after = (DawnglassBlockEntity) level.getBlockEntity(pos);
                    helper.assertTrue(after != null, "the pane's block entity didn't come back");
                    helper.assertTrue(after != before[0], "the chunk came back without being reloaded");
                    helper.assertTrue(before[0].placedAt().equals(after.placedAt()),
                            "placed at " + before[0].placedAt() + ", but " + after.placedAt() + " after the reload");
                })
                .thenWaitUntil(() -> assertTicking(helper, pos, "after the reload"))
                .thenWaitUntil(() -> helper.assertTrue(
                        level.getBlockState(pos).getValue(DawnglassBlock.CLIMATE) == GlassClimate.DRY,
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
        inventory.setItem(0, DawnglassItem.of(GlassClimate.COLD));
        inventory.setItem(1, DawnglassItem.of(GlassClimate.WET));

        helper.assertTrue(inventory.add(DawnglassItem.of(GlassClimate.WET)), "a wet pane didn't join the wet stack");
        helper.assertValueEqual(inventory.getItem(0).getCount(), 1, "cold panes");
        helper.assertValueEqual(inventory.getItem(1).getCount(), 2, "wet panes");
        helper.assertValueEqual(climateOf(inventory.getItem(0)), GlassClimate.COLD, "climate of the first stack");
        helper.assertValueEqual(climateOf(inventory.getItem(1)), GlassClimate.WET, "climate of the second stack");

        ItemStack dry = DawnglassItem.of(GlassClimate.DRY);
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
                    helper.assertItemEntityCountIs(ModContent.DAWNGLASS_ITEM.get(), LEFT, 5, 1);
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
    private static void explosion(GameTestHelper helper, Direction front) {
        BlockPos center = new BlockPos(5, 4, 5);
        GlassClimate[] climates = {GlassClimate.CLEAR, GlassClimate.WET};
        int placed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            if (!pos.equals(center)) {
                hang(helper, pos.immutable(), climates[placed++ % 2], front);
            }
        }
        Vec3 middle = Vec3.atCenterOf(helper.absolutePos(center));
        helper.getLevel().explode(null, middle.x, middle.y, middle.z, 2.0F, Level.ExplosionInteraction.MOB);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertBlockNotPresent(ModContent.DAWNGLASS.get(), center.north());
                    helper.assertValueEqual(droppedPanes(helper, center, GlassClimate.CLEAR), 4, "clear panes dropped");
                    helper.assertValueEqual(droppedPanes(helper, center, GlassClimate.WET), 4, "wet panes dropped");
                })
                .thenSucceed();
    }

    private static void pistonPush(GameTestHelper helper, Direction front) {
        BlockPos piston = new BlockPos(4, 1, 5);
        BlockState pane = pane(GlassClimate.COLD, front);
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
                new ItemEntity(helper.getLevel(), above.x, above.y, above.z, DawnglassItem.of(GlassClimate.DRY), 0, 0, 0));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    ItemStack held = helper.getBlockEntity(collecting, HopperBlockEntity.class).getItem(0);
                    helper.assertTrue(ItemStack.isSameItemSameComponents(held, DawnglassItem.of(GlassClimate.DRY)),
                            "the hopper holds " + held + " instead of a dry pane");
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertContainerEmpty(under);
                    helper.assertBlockPresent(ModContent.DAWNGLASS.get(), under.above());
                })
                .thenSucceed();
    }

    /** Dispensers have no rule for panes, so they throw the item out, climate and all. */
    private static void dispenser(GameTestHelper helper) {
        BlockPos dispenser = new BlockPos(4, 1, 5);
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.getBlockEntity(dispenser, DispenserBlockEntity.class).setItem(0, DawnglassItem.of(GlassClimate.WET));
        helper.setBlock(dispenser.west(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(15, () -> {
                    helper.assertContainerEmpty(dispenser);
                    helper.assertBlockPresent(Blocks.AIR, dispenser.east());
                    helper.assertValueEqual(droppedPanes(helper, dispenser, GlassClimate.WET), 1, "wet panes thrown out");
                })
                .thenSucceed();
    }

    // ---- Signal ----

    /** What 0.1 wrote: a horizontal facing, and block entity data without "working". */
    private static void paneSavedByFirstVersion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LEFT);
        CompoundTag properties = new CompoundTag();
        properties.putString("climate", "wet");
        properties.putString("facing", "north");
        CompoundTag savedState = new CompoundTag();
        savedState.putString("id", "dawnglass:dawnglass");
        savedState.put("properties", properties);
        BlockState state = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), savedState);
        helper.assertValueEqual(state, pane(GlassClimate.WET, Direction.NORTH), "block state saved by 0.1");

        CompoundTag saved = new CompoundTag();
        saved.putString("id", "dawnglass:dawnglass");
        saved.putInt("x", pos.getX());
        saved.putInt("y", pos.getY());
        saved.putInt("z", pos.getZ());
        saved.putLong("placed_at", 0L);
        BlockPos cauldron = LEFT.north();
        helper.setBlock(cauldron, Blocks.CAULDRON);
        helper.setBlock(LEFT, state);
        BlockEntity loaded = BlockEntity.loadStatic(pos, state, saved, level.registryAccess());
        helper.assertTrue(loaded instanceof DawnglassBlockEntity, "the pane saved by 0.1 could not be loaded");
        level.setBlockEntity(loaded);
        helper.assertFalse(isWorking(helper, LEFT), "a pane saved by 0.1 loaded as working");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockState(cauldron, water(1)))
                .thenExecute(() -> helper.assertTrue(isWorking(helper, LEFT), "the pane worked, but its signal stayed off"))
                .thenSucceed();
    }

    /** A pane with 25 tiles left to snow on is unloaded while working. Its comparator must never see the signal drop. */
    private static void signalOverChunkUnload(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pane = farMiddle(helper, 128);
        BlockPos comparator = pane.south();
        ChunkPos chunk = ChunkPos.containing(pane);
        DawnglassBlockEntity[] before = new DawnglassBlockEntity[1];
        level.setChunkForced(chunk.x(), chunk.z(), true);
        helper.startSequence()
                .thenWaitUntil(() -> assertTicking(helper, pane, "before the unload"))
                .thenExecute(() -> {
                    for (BlockPos floor : BlockPos.betweenClosed(pane.offset(-2, -1, -5), pane.offset(2, -1, 1))) {
                        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(comparator, comparatorReading(Direction.NORTH));
                    level.setBlockAndUpdate(pane, pane(GlassClimate.COLD, Direction.NORTH));
                })
                .thenWaitUntil(() -> helper.assertValueEqual(signal(level, comparator), 15, "comparator before the unload"))
                .thenExecute(() -> {
                    before[0] = (DawnglassBlockEntity) level.getBlockEntity(pane);
                    level.setChunkForced(chunk.x(), chunk.z(), false);
                })
                .thenWaitUntil(() -> helper.assertTrue(!level.hasChunk(chunk.x(), chunk.z()) && before[0].isRemoved(),
                        "the test server never unloaded the chunk, so this test proves nothing"))
                .thenExecute(() -> {
                    helper.assertTrue(before[0].isWorking(), "the pane had finished before the unload, so this test proves nothing");
                    level.setChunkForced(chunk.x(), chunk.z(), true);
                    DawnglassBlockEntity after = (DawnglassBlockEntity) level.getBlockEntity(pane);
                    helper.assertTrue(after != null && after != before[0], "the chunk came back without being reloaded");
                    helper.assertTrue(after.isWorking(), "the pane forgot it was working");
                })
                .thenWaitUntil(() -> assertTicking(helper, pane, "after the reload"))
                .thenExecuteFor(SETTLE, () -> helper.assertValueEqual(signal(level, comparator), 15, "comparator after the reload"))
                .thenExecute(() -> {
                    level.setBlockAndUpdate(comparator, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(pane, Blocks.AIR.defaultBlockState());
                    level.setChunkForced(chunk.x(), chunk.z(), false);
                })
                .thenSucceed();
    }

    /** The comparator stands two blocks behind the pane, with stone between. It must see the signal rise and fall. */
    private static void signalThroughSolidBlock(GameTestHelper helper) {
        BlockPos comparator = placeComparatorBehindStone(helper);
        helper.setBlock(BETWEEN, water(2));
        hang(helper, LEFT, GlassClimate.WET, Direction.EAST);
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, comparator, 15))
                .thenExecute(() -> helper.assertBlockState(BETWEEN, water(3)))
                .thenWaitUntil(() -> assertSignal(helper, comparator, 0))
                .thenSucceed();
    }

    /** Air has no comparator output, so vanilla tells nobody two blocks away that the pane is gone. */
    private static void paneBehindSolidBlockDestroyed(GameTestHelper helper) {
        BlockPos comparator = placeComparatorBehindStone(helper);
        hang(helper, LEFT, GlassClimate.COLD, Direction.EAST);
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, comparator, 15))
                .thenExecute(() -> helper.destroyBlock(LEFT))
                .thenExecuteAfter(10, () -> assertSignal(helper, comparator, 0))
                .thenSucceed();
    }

    /** A clear pane never pulses, so nothing would ever correct a signal it kept. */
    private static void workingPaneSetToClear(GameTestHelper helper) {
        BlockPos comparator = placeComparatorBehindStone(helper);
        hang(helper, LEFT, GlassClimate.COLD, Direction.EAST);
        helper.startSequence()
                .thenWaitUntil(() -> assertSignal(helper, comparator, 15))
                .thenExecute(() -> hang(helper, LEFT, GlassClimate.CLEAR, Direction.EAST))
                .thenExecuteAfter(10, () -> assertSignal(helper, comparator, 0))
                .thenSucceed();
    }

    /** Both panes fill one cauldron in turn. Each must light for its own work, and both go dark once it is full. */
    private static void twoSignalsOneCauldron(GameTestHelper helper) {
        // Bright enough that the cold pane can't snow: mixing is all it has to do.
        helper.setBlock(new BlockPos(5, 1, 3), Blocks.GLOWSTONE);
        helper.setBlock(new BlockPos(5, 1, 7), Blocks.GLOWSTONE);
        boolean[] lit = new boolean[2];
        helper.startSequence()
                .thenExecuteAfter(40, () -> {
                    helper.setBlock(BETWEEN, Blocks.CAULDRON);
                    hang(helper, LEFT, GlassClimate.COLD, Direction.EAST);
                    hang(helper, RIGHT, GlassClimate.WET, Direction.WEST);
                })
                .thenExecuteFor(5 * SETTLE, () -> {
                    lit[0] |= isWorking(helper, LEFT);
                    lit[1] |= isWorking(helper, RIGHT);
                })
                .thenExecute(() -> {
                    helper.assertBlockState(BETWEEN, powderSnow(3));
                    helper.assertTrue(lit[0], "the cold pane never lit");
                    helper.assertTrue(lit[1], "the wet pane never lit");
                    helper.assertFalse(isWorking(helper, LEFT), "the cold pane is still lit with the cauldron full");
                    helper.assertFalse(isWorking(helper, RIGHT), "the wet pane is still lit with the cauldron full");
                })
                .thenSucceed();
    }

    // ---- Flat panes ----

    private static void flatPaneWorldTop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pane = helper.absolutePos(LEFT).atY(level.getMaxY());
        level.setBlockAndUpdate(pane.below(2), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pane, pane(GlassClimate.COLD, Direction.DOWN));
        helper.assertTrue(ClimateEffects.pulse(level, pane, Direction.DOWN, Climate.COLD), "the pane did nothing");
        helper.assertTrue(level.getBlockState(pane.below()).is(Blocks.SNOW), "no snow under a flat pane at the top of the world");
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    for (BlockPos pos : List.of(pane.below(), pane, pane.below(2))) {
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                })
                .thenSucceed();
    }

    /** On the lowest layer the whole cube is outside the world. One layer up, only the lowest one is inside. */
    private static void flatPaneWorldBottom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos lowest = helper.absolutePos(LEFT).atY(level.getMinY());
        BlockPos above = lowest.above();
        BlockState oldLowest = level.getBlockState(lowest);
        BlockState oldAbove = level.getBlockState(above);
        for (GlassClimate climate : List.of(GlassClimate.COLD, GlassClimate.WET, GlassClimate.DRY)) {
            level.setBlockAndUpdate(lowest, pane(climate, Direction.DOWN));
            helper.assertFalse(ClimateEffects.pulse(level, lowest, Direction.DOWN, climate.core()),
                    "a " + climate + " pane changed a block below the world");
        }
        level.setBlockAndUpdate(lowest, Blocks.MUD.defaultBlockState());
        level.setBlockAndUpdate(above, pane(GlassClimate.DRY, Direction.DOWN));
        helper.assertTrue(ClimateEffects.pulse(level, above, Direction.DOWN, Climate.DRY), "the pane did nothing");
        helper.assertTrue(level.getBlockState(lowest).is(Blocks.CLAY), "no clay on the lowest layer");
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    level.setBlockAndUpdate(above, oldAbove);
                    level.setBlockAndUpdate(lowest, oldLowest);
                })
                .thenSucceed();
    }

    /** The upper pane's climate has to flow through the lower one, and the two still mix. */
    private static void flatPanesStacked(GameTestHelper helper) {
        BlockPos upper = new BlockPos(5, 6, 5);
        BlockPos lower = upper.below();
        BlockPos cauldron = new BlockPos(5, 1, 5);
        helper.setBlock(cauldron, Blocks.CAULDRON);
        hang(helper, upper, GlassClimate.COLD, Direction.DOWN);
        hang(helper, lower, GlassClimate.WET, Direction.DOWN);
        pulse(helper, upper, GlassClimate.COLD, Direction.DOWN);
        helper.assertBlockState(cauldron, powderSnow(1));
        pulse(helper, lower, GlassClimate.WET, Direction.DOWN);
        helper.assertBlockState(cauldron, powderSnow(2));
        helper.succeed();
    }

    /** Rain and snow land on the MOTION_BLOCKING height. If that is the floor, they fall through the skylight. */
    private static void flatPaneKeepsRainOut(GameTestHelper helper) {
        BlockPos skylight = new BlockPos(5, 5, 5);
        hang(helper, skylight, GlassClimate.CLEAR, Direction.DOWN);
        BlockPos pos = helper.absolutePos(skylight);
        helper.assertValueEqual(helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()), pos.getY() + 1,
                "height where rain lands");
        helper.succeed();
    }

    // ---- Frogs ----

    private static void frogWithFullMobCap(GameTestHelper helper) {
        hang(helper, LEFT, GlassClimate.DRY, Direction.EAST);
        List<Pig> crowd = helper.spawn(EntityTypes.PIG, new BlockPos(9, 1, 9), 40);
        crowd.forEach(Pig::removeFreeWill);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    assertVariant(helper, growUp(helper, BETWEEN, "crowded"), FrogVariants.WARM);
                    crowd.forEach(Pig::discard);
                })
                .thenSucceed();
    }

    /** A player can't leash a tadpole, but vanilla's conversion carries a leash over if there is one. */
    private static void frogKeepsNameAndLeash(GameTestHelper helper) {
        hang(helper, LEFT, GlassClimate.DRY, Direction.EAST);
        Pig holder = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(5, 1, 7));
        Tadpole tadpole = namedTadpole(helper, BETWEEN, "Bubbles");
        tadpole.setLeashedTo(holder, true);
        growUp(tadpole);
        Frog frog = frogNamed(helper, "Bubbles");
        assertVariant(helper, frog, FrogVariants.WARM);
        helper.assertTrue(frog.getLeashHolder() == holder, "the frog lost its leash");
        helper.assertTrue(tadpole.isRemoved(), "the tadpole is still there");
        helper.succeed();
    }

    /** The lookup a growing tadpole does, for one on the last column before an unloaded chunk. */
    private static void frogBesideUnloadedChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos forced = ChunkPos.containing(farMiddle(helper, 160));
        int y = helper.absolutePos(LEFT).getY();
        level.setChunkForced(forced.x(), forced.z(), true);
        // Not a sequence, for the same reason as in reachOverUnloadedChunk.
        helper.runAfterDelay(20, () -> {
            int unloaded = forced.x() + 1;
            while (level.hasChunk(unloaded, forced.z())) {
                unloaded++;
            }
            ChunkPos edge = new ChunkPos(unloaded - 1, forced.z());
            BlockPos pane = new BlockPos(edge.getMaxBlockX() - 2, y, edge.getMiddleBlockZ());
            // Only looked at, never set: a block change on the last column updates its neighbours, and that loads the chunk.
            BlockPos border = pane.east(2);
            level.setBlockAndUpdate(pane, pane(GlassClimate.DRY, Direction.EAST));
            helper.assertTrue(level.getBlockState(pane.east()).isAir() && level.getBlockState(border).isAir(),
                    "the way from the pane to the border isn't open");
            helper.assertFalse(level.hasChunk(unloaded, forced.z()), "setting up the test loaded the chunk");
            boolean dry = ClimateEffects.reaches(level, border, Climate.DRY);
            boolean cold = ClimateEffects.reaches(level, border, Climate.COLD);
            helper.assertFalse(level.hasChunk(unloaded, forced.z()), "looking for panes loaded a chunk");
            level.setBlockAndUpdate(pane, Blocks.AIR.defaultBlockState());
            level.setChunkForced(forced.x(), forced.z(), false);
            helper.assertTrue(dry, "the dry pane doesn't reach the border");
            helper.assertFalse(cold, "a cold pane was found where there is none");
            helper.succeed();
        });
    }

    /** Two tadpoles grow up back to back in front of different panes: neither may take the other's climate. */
    private static void twoFrogsOneTick(GameTestHelper helper) {
        hang(helper, new BlockPos(4, 2, 5), GlassClimate.COLD, Direction.WEST);
        hang(helper, new BlockPos(6, 2, 5), GlassClimate.DRY, Direction.EAST);
        Tadpole cold = namedTadpole(helper, new BlockPos(2, 1, 5), "cold");
        Tadpole dry = namedTadpole(helper, new BlockPos(8, 1, 5), "dry");
        growUp(cold);
        growUp(dry);
        assertVariant(helper, frogNamed(helper, "cold"), FrogVariants.COLD);
        assertVariant(helper, frogNamed(helper, "dry"), FrogVariants.WARM);
        helper.succeed();
    }

    // ---- Signs ----

    /**
     * Two panes above the room, on the last block of rain and the first of snow. The line moves by up to eight blocks from
     * place to place, so the test looks for it. Taiga's lies above any room here; in colder biomes it can be under the floor.
     */
    private static void signAtSnowLine(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CollectingTests.prepare(helper, Biomes.PLAINS);
        BlockPos column = helper.absolutePos(LEFT);
        fillBiome(helper, Biomes.TAIGA, column.offset(-4, 0, -4), column.offset(4, 100, 4));
        BlockPos lowest = column.above(10);
        helper.assertValueEqual(precipitationAt(level, lowest), Biome.Precipitation.RAIN, "weather just above the room");
        BlockPos snow = lowest;
        while (precipitationAt(level, snow) != Biome.Precipitation.SNOW) {
            snow = snow.above();
            helper.assertTrue(level.getBiome(snow).is(Biomes.TAIGA), "the biome ends below the snow line");
        }
        BlockPos firstSnow = snow;
        dawnKeepsSigns(helper, List.of(firstSnow, firstSnow.below()), pos -> {
            helper.assertTrue(level.canSeeSky(pos), "a pane at the snow line doesn't see the sky");
            return pos.equals(firstSnow) ? GlassClimate.COLD : GlassClimate.CLEAR;
        });
    }

    /** Nine panes in a row across a border. Vanilla blurs borders, so each block is asked for its own biome. */
    private static void signAtBiomeBorder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CollectingTests.prepare(helper, Biomes.DESERT);
        fillBiome(helper, Biomes.SWAMP, helper.absolutePos(new BlockPos(6, 0, 0)), helper.absolutePos(new BlockPos(10, 7, 10)));
        List<BlockPos> row = BlockPos.betweenClosedStream(new BlockPos(1, 2, 5), new BlockPos(9, 2, 5))
                .map(pos -> helper.absolutePos(pos.immutable())).toList();
        helper.assertTrue(row.stream().anyMatch(pos -> level.getBiome(pos).is(Biomes.DESERT)), "no pane stands in the desert");
        helper.assertTrue(row.stream().anyMatch(pos -> level.getBiome(pos).is(Biomes.SWAMP)), "no pane stands in the swamp");
        dawnKeepsSigns(helper, row, pos -> level.getBiome(pos).is(Biomes.SWAMP) ? GlassClimate.WET : GlassClimate.DRY);
    }

    /** One leaf above is enough to take the sky light from 15 to 14. */
    private static void signUnderOneLeaf(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CollectingTests.prepare(helper, Biomes.SWAMP);
        BlockPos covered = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos open = helper.absolutePos(new BlockPos(7, 2, 7));
        level.setBlockAndUpdate(covered.above(), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        dawnKeepsSigns(helper, List.of(covered, open), pos -> {
            helper.assertValueEqual(level.getBrightness(LightLayer.SKY, pos), pos.equals(covered) ? 14 : 15, "sky light");
            return pos.equals(covered) ? GlassClimate.CLEAR : GlassClimate.WET;
        });
    }

    /** Players look in the evening, and it may rain. The dark sky must not change the sign. */
    private static void signAtNightInRain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CollectingTests.prepare(helper, Biomes.SWAMP);
        BlockPos pos = helper.absolutePos(LEFT);
        level.setBlockAndUpdate(pos, pane(GlassClimate.CLEAR, Direction.NORTH));
        // Whatever happens below, no other test should start in the rain.
        helper.runAtTickTime(400, level::resetWeatherCycle);
        helper.startSequence()
                .thenWaitUntil(() -> assertSign(helper, pos, GlassClimate.WET))
                .thenExecute(() -> {
                    helper.setTime(CollectingTests.TODAY + 17_000);
                    level.getServer().setWeatherParameters(0, 6_000, true, true);
                })
                .thenWaitUntil(() -> helper.assertTrue(level.isRaining() && level.getSkyDarken() > 0, "it isn't dark and raining yet"))
                .thenExecute(() -> {
                    GlassClimate sign = DawnglassBlockEntity.climateAtDawn(level, pos);
                    level.resetWeatherCycle();
                    helper.assertValueEqual(sign, GlassClimate.WET, "sign at night in the rain");
                })
                .thenWaitUntil(() -> helper.assertFalse(level.isRaining(), "it is still raining"))
                .thenSucceed();
    }

    private static void signWorldTop(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.PLAINS);
        BlockPos top = helper.absolutePos(LEFT).atY(helper.getLevel().getMaxY());
        fillDesert(helper, top);
        dawnKeepsSigns(helper, List.of(top), pos -> GlassClimate.DRY);
    }

    /** On the lowest layer, one pane under the ground and one at the bottom of a shaft open to the sky. */
    private static void signWorldBottom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CollectingTests.prepare(helper, Biomes.PLAINS);
        BlockPos shaft = helper.absolutePos(LEFT).atY(level.getMinY());
        BlockPos buried = helper.absolutePos(RIGHT).atY(level.getMinY());
        fillDesert(helper, shaft);
        fillDesert(helper, buried);
        for (int y = shaft.getY(); y < helper.absolutePos(LEFT).getY(); y++) {
            level.setBlockAndUpdate(shaft.atY(y), Blocks.AIR.defaultBlockState());
        }
        dawnKeepsSigns(helper, List.of(shaft, buried), pos -> pos.equals(shaft) ? GlassClimate.DRY : GlassClimate.CLEAR);
    }

    /** One block of water above a pane dims the sky as a leaf does. The glass round it lets all light through. */
    private static void signUnderWater(GameTestHelper helper) {
        CollectingTests.prepare(helper, Biomes.SWAMP);
        BlockPos under = new BlockPos(5, 2, 5);
        BlockPos open = helper.absolutePos(new BlockPos(2, 2, 2));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(under.above().relative(side), Blocks.GLASS);
        }
        helper.setBlock(under, pane(GlassClimate.CLEAR, Direction.NORTH));
        helper.setBlock(under.above(), Blocks.WATER);
        dawnKeepsSigns(helper, List.of(helper.absolutePos(under), open),
                pos -> pos.equals(open) ? GlassClimate.WET : GlassClimate.CLEAR);
    }

    /** The Nether is hot and dry but has no sky and no clock. The End has both, but no climate. */
    private static void signNetherAndEnd(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(nether != null && end != null, "the test server has no Nether or no End, so this test proves nothing");
        BlockPos pos = new BlockPos(8, 100, 8);
        nether.getChunk(0, 0);
        Biome.ClimateSettings hot = nether.getBiome(pos).value().getModifiedClimateSettings();
        helper.assertValueEqual(Climate.of(false, hot.hasPrecipitation(), hot.temperature(), hot.downfall()), Climate.DRY,
                "climate of the Nether biome alone");
        helper.assertValueEqual(DawnglassBlockEntity.climateAtDawn(nether, pos), GlassClimate.CLEAR, "sign in the Nether");

        BlockPos high = pos.atY(200);
        end.getChunk(0, 0);
        helper.assertTrue(end.canSeeSky(high), "the End has no open sky here, so this test proves nothing");
        helper.assertValueEqual(DawnglassBlockEntity.climateAtDawn(end, high), GlassClimate.CLEAR, "sign in the End");
        helper.succeed();
    }

    // ---- Helpers ----

    /** Hangs a clear pane at each place, waits for its sign, lets dawn come, and checks that it learned what the sign said. */
    private static void dawnKeepsSigns(GameTestHelper helper, List<BlockPos> panes, Function<BlockPos, GlassClimate> expected) {
        ServerLevel level = helper.getLevel();
        panes.forEach(pos -> level.setBlockAndUpdate(pos, pane(GlassClimate.CLEAR, Direction.NORTH)));
        helper.startSequence()
                // Light is worked out on another thread, so wait for the signs rather than for a number of ticks.
                .thenWaitUntil(() -> panes.forEach(pos -> assertSign(helper, pos, expected.apply(pos))))
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> {
                    panes.forEach(pos -> assertSign(helper, pos, expected.apply(pos)));
                    helper.setTime(CollectingTests.TOMORROW);
                })
                .thenExecuteAfter(CollectingTests.A_WHILE, () -> panes.forEach(pos -> helper.assertValueEqual(
                        level.getBlockState(pos).getValue(DawnglassBlock.CLIMATE), expected.apply(pos),
                        "climate after dawn at " + pos.toShortString())))
                .thenSucceed();
    }

    private static void assertSign(GameTestHelper helper, BlockPos pos, GlassClimate expected) {
        helper.assertValueEqual(DawnglassBlockEntity.climateAtDawn(helper.getLevel(), pos), expected,
                "sign at " + pos.toShortString());
    }

    private static Biome.Precipitation precipitationAt(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel());
    }

    private static void fillBiome(GameTestHelper helper, ResourceKey<Biome> key, BlockPos from, BlockPos to) {
        ServerLevel level = helper.getLevel();
        Holder<Biome> biome = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key);
        helper.assertTrue(FillBiomeCommand.fill(level, from, to, biome).left().isPresent(), "could not fill the biome");
    }

    private static boolean isWorking(GameTestHelper helper, BlockPos pane) {
        return helper.getBlockEntity(pane, DawnglassBlockEntity.class).isWorking();
    }

    /** A comparator whose input is on this side. */
    private static BlockState comparatorReading(Direction side) {
        return Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, side);
    }

    /** Stone behind the pane at LEFT, and a comparator reading through it. */
    private static BlockPos placeComparatorBehindStone(GameTestHelper helper) {
        BlockPos comparator = LEFT.west(2);
        helper.setBlock(comparator.below(), Blocks.STONE);
        helper.setBlock(LEFT.west(), Blocks.STONE);
        helper.setBlock(comparator, comparatorReading(Direction.EAST));
        return comparator;
    }

    private static int signal(ServerLevel level, BlockPos comparator) {
        return level.getBlockEntity(comparator) instanceof ComparatorBlockEntity entity ? entity.getOutputSignal() : -1;
    }

    private static void assertSignal(GameTestHelper helper, BlockPos comparator, int expected) {
        helper.assertValueEqual(signal(helper.getLevel(), helper.absolutePos(comparator)), expected, "comparator output");
    }

    private static Tadpole namedTadpole(GameTestHelper helper, BlockPos pos, String name) {
        Tadpole tadpole = helper.spawn(EntityTypes.TADPOLE, pos);
        tadpole.setCustomName(Component.literal(name));
        return tadpole;
    }

    /** Setting the age from a bucket grows the tadpole up on the spot, through the same code as waiting does. */
    private static void growUp(Tadpole tadpole) {
        CompoundTag bucket = new CompoundTag();
        bucket.putInt("Age", Tadpole.ticksToBeFrog);
        tadpole.loadFromBucketTag(bucket);
    }

    private static Frog growUp(GameTestHelper helper, BlockPos pos, String name) {
        growUp(namedTadpole(helper, pos, name));
        return frogNamed(helper, name);
    }

    private static Frog frogNamed(GameTestHelper helper, String name) {
        List<Frog> frogs = helper.getEntities(EntityTypes.FROG, new BlockPos(5, 1, 5), 6).stream()
                .filter(frog -> frog.getCustomName() != null && frog.getCustomName().getString().equals(name))
                .toList();
        helper.assertValueEqual(frogs.size(), 1, "frogs named " + name);
        return frogs.getFirst();
    }

    private static void assertVariant(GameTestHelper helper, Frog frog, ResourceKey<FrogVariant> expected) {
        helper.assertTrue(frog.getVariant().is(expected), "expected a " + expected.identifier() + " frog, got "
                + frog.getVariant().getRegisteredName());
    }

    private static BlockState pane(GlassClimate climate, Direction front) {
        return ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, front)
                .setValue(DawnglassBlock.CLIMATE, climate);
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
        ItemStack stack = DawnglassItem.of(GlassClimate.CLEAR);
        // The placement reads the item from the player's hand, not from the stack passed to placeAt.
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, pos.below(), Direction.UP);
        assertClimate(helper, pos, GlassClimate.CLEAR);
    }

    private static void assertClimate(GameTestHelper helper, BlockPos pos, GlassClimate climate) {
        helper.assertBlockProperty(pos, DawnglassBlock.CLIMATE, climate);
    }

    private static GlassClimate climateOf(ItemStack stack) {
        GlassClimate climate = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(DawnglassBlock.CLIMATE);
        return climate == null ? GlassClimate.CLEAR : climate;
    }

    private static int droppedPanes(GameTestHelper helper, BlockPos near, GlassClimate climate) {
        ItemStack expected = DawnglassItem.of(climate);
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
