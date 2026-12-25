package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.SpawnerGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

/** Panes pressed on a block: it stands right in front of their copper side. */
final class PressedTests {
    private static final BlockPos BLOCK = new BlockPos(5, 1, 5);
    private static final int LONG_ENOUGH = 300;

    private static final Map<EntityType<?>, Map<Climate, EntityType<?>>> SPAWNERS = Map.of(
            EntityTypes.SKELETON, Map.of(Climate.COLD, EntityTypes.STRAY, Climate.WET, EntityTypes.BOGGED,
                    Climate.DRY, EntityTypes.PARCHED, Climate.CLEAR, EntityTypes.SKELETON),
            EntityTypes.ZOMBIE, Map.of(Climate.WET, EntityTypes.DROWNED, Climate.DRY, EntityTypes.HUSK,
                    Climate.CLEAR, EntityTypes.ZOMBIE));

    private PressedTests() {
    }

    static void addTo(TestIndex index) {
        index.test("pressed_wet_and_dry_weather_stone", PressedTests::weathersStone, 20);
        index.test("pressed_cold_and_dry_pack_ice", PressedTests::packsIce, 20);
        index.test("pressed_works_from_above", PressedTests::worksFromAbove, 20);
        index.test("pressed_needs_the_right_pair", PressedTests::needsTheRightPair, 20);
        index.test("pressed_needs_both_panes_right_in_front", PressedTests::needsBothInFront, 20);
        index.test("pressed_leaves_other_blocks_alone", PressedTests::leavesOtherBlocksAlone, 20);
        index.test("pressed_panes_work_by_themselves", PressedTests::workByThemselves, LONG_ENOUGH);
        index.test("pressed_wet_soaks_dirt", PressedTests::soaksDirt, 20);
        index.test("pressed_wet_needs_to_touch_dirt", PressedTests::soaksOnlyWhatItTouches, 20);
        index.test("pressed_dirt_becomes_clay", PressedTests::dirtBecomesClay, 20);
        index.test("pressed_mud_gives_a_signal", PressedTests::mudGivesSignal, LONG_ENOUGH);
        index.test("pressed_piston_feeds_dirt", PressedTests::pistonFeedsDirt, 3 * LONG_ENOUGH);
        index.test("spawner_changes_with_each_climate", PressedTests::spawnerChanges, 20);
        index.test("spawner_leaves_others_alone", PressedTests::spawnerLeavesOthersAlone, 20);
        index.test("spawner_keeps_its_settings", PressedTests::spawnerKeepsSettings, 20);
        index.test("spawner_stays_changed_after_spawns_and_reload", PressedTests::spawnerStaysChanged, 200);
        index.test("spawner_changes_under_a_placed_pane", PressedTests::spawnerUnderPlacedPane, LONG_ENOUGH);
    }

    // Two panes

    private static void weathersStone(GameTestHelper helper) {
        for (Climate working : List.of(Climate.WET, Climate.DRY)) {
            helper.setBlock(BLOCK, Blocks.COBBLESTONE);
            pressBoth(helper, GlassClimate.of(working), working == Climate.WET ? GlassClimate.DRY : GlassClimate.WET);
            changes(helper, working);
            helper.assertBlockPresent(Blocks.GRAVEL, BLOCK);
            changes(helper, working);
            helper.assertBlockPresent(Blocks.SAND, BLOCK);
            changesNothing(helper, working);
            helper.assertBlockPresent(Blocks.SAND, BLOCK);
        }
        helper.succeed();
    }

    private static void packsIce(GameTestHelper helper) {
        for (Climate working : List.of(Climate.COLD, Climate.DRY)) {
            helper.setBlock(BLOCK, Blocks.ICE);
            pressBoth(helper, GlassClimate.of(working), working == Climate.COLD ? GlassClimate.DRY : GlassClimate.COLD);
            changes(helper, working);
            helper.assertBlockPresent(Blocks.PACKED_ICE, BLOCK);
            // Blue ice is still crafted.
            changesNothing(helper, working);
            helper.assertBlockPresent(Blocks.PACKED_ICE, BLOCK);
        }
        helper.succeed();
    }

    private static void worksFromAbove(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.COBBLESTONE);
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET);
        pane(helper, BLOCK.above(), Direction.DOWN, GlassClimate.DRY);
        changes(helper, Climate.WET);
        helper.assertTrue(ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(BLOCK.above()), Direction.DOWN, Climate.DRY),
                "the pane above should have changed the gravel");
        helper.assertBlockPresent(Blocks.SAND, BLOCK);
        helper.succeed();
    }

    private static void needsTheRightPair(GameTestHelper helper) {
        assertUnchanged(helper, Blocks.COBBLESTONE, GlassClimate.COLD, GlassClimate.DRY);
        assertUnchanged(helper, Blocks.COBBLESTONE, GlassClimate.WET, GlassClimate.COLD);
        assertUnchanged(helper, Blocks.COBBLESTONE, GlassClimate.WET, GlassClimate.WET);
        assertUnchanged(helper, Blocks.COBBLESTONE, GlassClimate.WET, GlassClimate.CLEAR);
        assertUnchanged(helper, Blocks.ICE, GlassClimate.WET, GlassClimate.DRY);
        assertUnchanged(helper, Blocks.ICE, GlassClimate.COLD, GlassClimate.WET);
        assertUnchanged(helper, Blocks.ICE, GlassClimate.COLD, GlassClimate.CLEAR);
        helper.succeed();
    }

    private static void needsBothInFront(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.COBBLESTONE);
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET);
        // Reached by the dry climate, but with a gap.
        pane(helper, BLOCK.north(2), Direction.SOUTH, GlassClimate.DRY);
        changesNothing(helper, Climate.WET);
        // Beside it, looking away.
        pane(helper, BLOCK.north(), Direction.NORTH, GlassClimate.DRY);
        changesNothing(helper, Climate.WET);
        helper.assertBlockPresent(Blocks.COBBLESTONE, BLOCK);
        helper.succeed();
    }

    private static void leavesOtherBlocksAlone(GameTestHelper helper) {
        for (Block block : List.of(Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLED_DEEPSLATE, Blocks.SAND, Blocks.RED_SAND)) {
            assertUnchanged(helper, block, GlassClimate.WET, GlassClimate.DRY);
        }
        for (Block block : List.of(Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK, Blocks.GLASS)) {
            assertUnchanged(helper, block, GlassClimate.COLD, GlassClimate.DRY);
        }
        helper.succeed();
    }

    private static void workByThemselves(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.COBBLESTONE);
        pressBoth(helper, GlassClimate.WET, GlassClimate.DRY);
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.SAND, BLOCK));
    }

    // One wet pane

    private static void soaksDirt(GameTestHelper helper) {
        for (Block block : List.of(Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT)) {
            helper.setBlock(BLOCK, block);
            pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET);
            changes(helper, Climate.WET);
            helper.assertBlockPresent(Blocks.MUD, BLOCK);
            changesNothing(helper, Climate.WET);
            helper.assertBlockPresent(Blocks.MUD, BLOCK);
        }
        for (Block block : List.of(Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.CLAY)) {
            assertUnchanged(helper, block, GlassClimate.WET, GlassClimate.WET);
        }
        assertUnchanged(helper, Blocks.DIRT, GlassClimate.COLD, GlassClimate.CLEAR);
        assertUnchanged(helper, Blocks.DIRT, GlassClimate.DRY, GlassClimate.CLEAR);
        helper.succeed();
    }

    private static void soaksOnlyWhatItTouches(GameTestHelper helper) {
        List<BlockPos> notTouched = List.of(BLOCK, BLOCK.north(), BLOCK.north().east(), BLOCK.north().west());
        notTouched.forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
        pane(helper, BLOCK.south(2), Direction.NORTH, GlassClimate.WET);
        helper.assertFalse(ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(BLOCK.south(2)), Direction.NORTH, Climate.WET),
                "a pane one block away should soak nothing");
        // Beside it, looking away.
        pane(helper, BLOCK.south(), Direction.SOUTH, GlassClimate.WET);
        helper.assertFalse(ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(BLOCK.south()), Direction.SOUTH, Climate.WET),
                "a pane looking away should soak nothing");
        notTouched.forEach(pos -> helper.assertBlockPresent(Blocks.DIRT, pos));
        helper.succeed();
    }

    private static void dirtBecomesClay(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.DIRT);
        pressBoth(helper, GlassClimate.WET, GlassClimate.DRY);
        BlockPos dry = helper.absolutePos(BLOCK.north());
        helper.assertFalse(ClimateEffects.pulse(helper.getLevel(), dry, Direction.SOUTH, Climate.DRY), "dirt is dry already");
        changes(helper, Climate.WET);
        helper.assertBlockPresent(Blocks.MUD, BLOCK);
        helper.assertTrue(ClimateEffects.pulse(helper.getLevel(), dry, Direction.SOUTH, Climate.DRY), "the mud should have dried");
        helper.assertBlockPresent(Blocks.CLAY, BLOCK);
        changesNothing(helper, Climate.WET);
        helper.succeed();
    }

    private static void mudGivesSignal(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.DIRT);
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.MUD, BLOCK);
                    helper.assertTrue(isWorking(helper), "the pane should give a signal");
                })
                .thenWaitUntil(() -> helper.assertFalse(isWorking(helper), "nothing is left to soak"))
                .thenSucceed();
    }

    private static boolean isWorking(GameTestHelper helper) {
        return helper.getBlockEntity(BLOCK.south(), DawnglassBlockEntity.class).isWorking();
    }

    /** Each block of dirt pushed between the two panes comes out as clay. */
    private static void pistonFeedsDirt(GameTestHelper helper) {
        BlockPos feed = BLOCK.west();
        BlockPos piston = feed.west();
        BlockPos power = piston.west();
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        pressBoth(helper, GlassClimate.WET, GlassClimate.DRY);
        helper.setBlock(feed, Blocks.DIRT);
        helper.startSequence()
                .thenExecute(() -> helper.setBlock(power, Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.CLAY, BLOCK))
                .thenExecute(() -> helper.setBlock(power, Blocks.AIR))
                .thenWaitUntil(() -> {
                    helper.assertBlockProperty(piston, PistonBaseBlock.EXTENDED, false);
                    helper.assertBlockPresent(Blocks.AIR, feed);
                })
                .thenExecute(() -> {
                    helper.setBlock(feed, Blocks.DIRT);
                    helper.setBlock(power, Blocks.REDSTONE_BLOCK);
                })
                .thenWaitUntil(() -> {
                    helper.assertBlockPresent(Blocks.CLAY, BLOCK.east());
                    helper.assertBlockPresent(Blocks.CLAY, BLOCK);
                })
                .thenSucceed();
    }

    // Spawners

    private static void spawnerChanges(GameTestHelper helper) {
        SPAWNERS.forEach((plain, results) -> {
            Set<EntityType<?>> family = new HashSet<>(results.values());
            for (EntityType<?> before : family) {
                for (Climate climate : Climate.values()) {
                    spawnerOf(helper, List.of(plainData(before)));
                    EntityType<?> after = results.getOrDefault(climate, before);
                    String step = before.toShortString() + " with " + climate;
                    helper.assertValueEqual(press(helper, climate), after != before, step + ": changed");
                    helper.assertValueEqual(mobs(spawner(helper)), Set.of(id(after)), step + ": mobs in the spawner");
                }
            }
        });
        helper.succeed();
    }

    private static void spawnerLeavesOthersAlone(GameTestHelper helper) {
        SpawnData skeleton = plainData(EntityTypes.SKELETON);
        CompoundTag named = skeleton.getEntityToSpawn().copy();
        named.putBoolean("Glowing", true);
        SpawnData withData = new SpawnData(named, Optional.empty(), Optional.empty());
        SpawnData withRules = new SpawnData(skeleton.getEntityToSpawn().copy(),
                Optional.of(new SpawnData.CustomSpawnRules(new InclusiveRange<>(0, 7), new InclusiveRange<>(0, 15))), Optional.empty());
        List<List<SpawnData>> custom = List.of(
                List.of(plainData(EntityTypes.SPIDER)),
                List.of(plainData(EntityTypes.WITHER_SKELETON)),
                List.of(skeleton, plainData(EntityTypes.ZOMBIE)),
                List.of(withData),
                List.of(withRules));
        for (List<SpawnData> mobs : custom) {
            spawnerOf(helper, mobs);
            CompoundTag before = saved(spawner(helper));
            for (Climate climate : Climate.values()) {
                helper.assertFalse(press(helper, climate), climate + " changed a spawner it should leave alone: " + mobs);
            }
            helper.assertValueEqual(saved(spawner(helper)), before, "the spawner's data");
        }

        helper.setBlock(BLOCK, Blocks.SPAWNER);
        helper.assertFalse(press(helper, Climate.COLD), "an empty spawner changed");
        helper.setBlock(BLOCK, Blocks.TRIAL_SPAWNER);
        helper.assertFalse(press(helper, Climate.COLD), "a trial spawner changed");
        helper.setBlock(BLOCK, Blocks.STONE);
        helper.assertFalse(press(helper, Climate.COLD), "a stone changed");
        helper.succeed();
    }

    private static void spawnerKeepsSettings(GameTestHelper helper) {
        spawnerOf(helper, List.of(plainData(EntityTypes.SKELETON)));
        CompoundTag settings = saved(spawner(helper));
        settings.putShort("MaxNearbyEntities", (short) 9);
        settings.putShort("SpawnRange", (short) 2);
        load(helper, spawner(helper), settings);

        helper.assertTrue(press(helper, Climate.WET), "the spawner should have changed");
        CompoundTag after = saved(spawner(helper));
        for (String mobs : List.of("SpawnData", "SpawnPotentials")) {
            settings.remove(mobs);
            after.remove(mobs);
        }
        helper.assertValueEqual(after, settings, "everything but the mob");
        helper.succeed();
    }

    /** The old mob waits in the list for later spawns, which is where a change could be lost. */
    private static void spawnerStaysChanged(GameTestHelper helper) {
        // Monsters need the dark.
        for (BlockPos shell : BlockPos.betweenClosed(2, 0, 2, 8, 5, 8)) {
            boolean inside = shell.getX() > 2 && shell.getX() < 8 && shell.getZ() > 2 && shell.getZ() < 8
                    && shell.getY() > 0 && shell.getY() < 5;
            if (!inside) {
                helper.setBlock(shell, Blocks.STONE);
            }
        }
        spawnerOf(helper, List.of(plainData(EntityTypes.SKELETON)));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(
                        helper.getLevel().getBrightness(LightLayer.SKY, helper.absolutePos(BLOCK.above())), 0, "sky light in the box"))
                .thenExecute(() -> {
                    helper.assertTrue(press(helper, Climate.COLD), "the spawner should have changed");
                    spawnOnce(helper);
                    // As a chunk does: saved, and read by a new block entity.
                    CompoundTag saved = saved(spawner(helper));
                    helper.setBlock(BLOCK, Blocks.AIR);
                    helper.setBlock(BLOCK, Blocks.SPAWNER);
                    load(helper, spawner(helper), saved);
                    spawnOnce(helper);
                    spawnOnce(helper);
                })
                .thenSucceed();
    }

    /** Lets the spawner act beside a player until it has spawned something, and checks that they are all strays. */
    private static void spawnOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BLOCK);
        SpawnerBlockEntity spawner = spawner(helper);
        CompoundTag ready = saved(spawner);
        ready.putShort("Delay", (short) 0);
        ready.putShort("SpawnRange", (short) 1);
        load(helper, spawner, ready);

        List<Entity> spawned = new ArrayList<>();
        EffectTests.withPlayer(helper, new BlockPos(3, 1, 3), player -> {
            // A spot can be taken or refused, so it may need several tries.
            for (int attempt = 0; attempt < 200 && spawned.isEmpty(); attempt++) {
                spawner.getSpawner().serverTick(level, pos);
                spawned.addAll(level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(4)));
            }
        });
        helper.assertFalse(spawned.isEmpty(), "the spawner never spawned anything");
        for (Entity mob : spawned) {
            helper.assertValueEqual(id(mob.getType()), id(EntityTypes.STRAY), "spawned mob");
            mob.discard();
        }
        helper.assertValueEqual(mobs(spawner), Set.of(id(EntityTypes.STRAY)), "mobs in the spawner after a spawn");
    }

    private static void spawnerUnderPlacedPane(GameTestHelper helper) {
        spawnerOf(helper, List.of(plainData(EntityTypes.ZOMBIE)));
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.DRY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(mobs(spawner(helper)), Set.of(id(EntityTypes.HUSK)), "after a dry pane"))
                .thenExecute(() -> pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.CLEAR))
                .thenWaitUntil(() -> helper.assertValueEqual(mobs(spawner(helper)), Set.of(id(EntityTypes.ZOMBIE)), "after a clear pane"))
                .thenSucceed();
    }

    // Helpers

    private static void pressBoth(GameTestHelper helper, GlassClimate south, GlassClimate north) {
        pane(helper, BLOCK.south(), Direction.NORTH, south);
        pane(helper, BLOCK.north(), Direction.SOUTH, north);
    }

    private static void pane(GameTestHelper helper, BlockPos pos, Direction facing, GlassClimate climate) {
        helper.setBlock(pos, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate));
    }

    /** The southern pane's pulse. */
    private static boolean pulse(GameTestHelper helper, Climate climate) {
        return ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(BLOCK.south()), Direction.NORTH, climate);
    }

    private static void changes(GameTestHelper helper, Climate climate) {
        helper.assertTrue(pulse(helper, climate), "the " + climate + " pulse should have changed the block");
    }

    private static void changesNothing(GameTestHelper helper, Climate climate) {
        helper.assertFalse(pulse(helper, climate), "the " + climate + " pulse should have changed nothing");
    }

    private static void assertUnchanged(GameTestHelper helper, Block block, GlassClimate south, GlassClimate north) {
        helper.setBlock(BLOCK, block);
        pressBoth(helper, south, north);
        changesNothing(helper, south.core());
        helper.assertBlockPresent(block, BLOCK);
    }

    private static boolean press(GameTestHelper helper, Climate climate) {
        return SpawnerGlass.press(helper.getLevel(), helper.absolutePos(BLOCK.south()), Direction.NORTH, climate);
    }

    private static SpawnData plainData(EntityType<?> type) {
        CompoundTag entity = new CompoundTag();
        entity.putString("id", id(type));
        return new SpawnData(entity, Optional.empty(), Optional.empty());
    }

    /** A new spawner that spawns the first mob next, and picks from all of them afterwards. */
    private static void spawnerOf(GameTestHelper helper, List<SpawnData> mobs) {
        helper.setBlock(BLOCK, Blocks.AIR);
        helper.setBlock(BLOCK, Blocks.SPAWNER);
        CompoundTag tag = saved(spawner(helper));
        tag.store("SpawnData", SpawnData.CODEC, mobs.getFirst());
        tag.store("SpawnPotentials", SpawnData.LIST_CODEC, WeightedList.of(mobs.stream().map(mob -> new Weighted<>(mob, 1)).toList()));
        load(helper, spawner(helper), tag);
    }

    private static SpawnerBlockEntity spawner(GameTestHelper helper) {
        return helper.getBlockEntity(BLOCK, SpawnerBlockEntity.class);
    }

    private static CompoundTag saved(SpawnerBlockEntity spawner) {
        return spawner.saveCustomOnly(spawner.getLevel().registryAccess());
    }

    private static void load(GameTestHelper helper, SpawnerBlockEntity spawner, CompoundTag tag) {
        spawner.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
    }

    /** Every mob the spawner could spawn, next or later. */
    private static Set<String> mobs(SpawnerBlockEntity spawner) {
        CompoundTag saved = saved(spawner);
        Set<String> ids = new HashSet<>();
        saved.read("SpawnData", SpawnData.CODEC).ifPresent(data -> ids.add(idOf(data)));
        saved.read("SpawnPotentials", SpawnData.LIST_CODEC)
                .ifPresent(list -> list.unwrap().forEach(entry -> ids.add(idOf(entry.value()))));
        return ids;
    }

    private static String idOf(SpawnData data) {
        return data.getEntityToSpawn().getString("id").orElse("none");
    }

    private static String id(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }
}
