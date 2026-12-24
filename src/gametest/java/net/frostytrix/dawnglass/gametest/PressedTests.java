package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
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
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

/** Panes pressed on a block: it stands right in front of their copper side. */
final class PressedTests {
    private static final BlockPos BLOCK = new BlockPos(5, 1, 5);
    /** Longer than two pulses, so a pane hung in the world has had its turn. */
    private static final int TWO_PULSES = 210;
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
        index.test("pressed_needs_both_panes_marked", PressedTests::needsBothMarked, 20);
        index.test("pressed_needs_both_panes_right_in_front", PressedTests::needsBothInFront, 20);
        index.test("pressed_leaves_other_blocks_alone", PressedTests::leavesOtherBlocksAlone, 20);
        index.test("pressed_panes_work_by_themselves", PressedTests::workByThemselves, LONG_ENOUGH);
        index.test("pressed_unmarked_panes_do_nothing", PressedTests::unmarkedDoNothing, LONG_ENOUGH);
        index.test("spawner_changes_with_each_climate", PressedTests::spawnerChanges, 20);
        index.test("spawner_leaves_others_alone", PressedTests::spawnerLeavesOthersAlone, 20);
        index.test("spawner_keeps_its_settings", PressedTests::spawnerKeepsSettings, 20);
        index.test("spawner_stays_changed_after_spawns_and_reload", PressedTests::spawnerStaysChanged, 200);
        index.test("spawner_changes_under_a_placed_pane", PressedTests::spawnerUnderPlacedPane, LONG_ENOUGH);
        index.test("spawner_ignores_an_unmarked_pane", PressedTests::spawnerIgnoresUnmarked, LONG_ENOUGH);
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
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET, true);
        pane(helper, BLOCK.above(), Direction.DOWN, GlassClimate.DRY, true);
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

    private static void needsBothMarked(GameTestHelper helper) {
        for (boolean first : List.of(true, false)) {
            helper.setBlock(BLOCK, Blocks.COBBLESTONE);
            pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET, first);
            pane(helper, BLOCK.north(), Direction.SOUTH, GlassClimate.DRY, !first);
            changesNothing(helper, Climate.WET);
            helper.assertBlockPresent(Blocks.COBBLESTONE, BLOCK);
        }
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET, false);
        pane(helper, BLOCK.north(), Direction.SOUTH, GlassClimate.DRY, false);
        changesNothing(helper, Climate.WET);
        helper.assertBlockPresent(Blocks.COBBLESTONE, BLOCK);
        helper.succeed();
    }

    private static void needsBothInFront(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.COBBLESTONE);
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET, true);
        // Reached by the dry climate, but with a gap.
        pane(helper, BLOCK.north(2), Direction.SOUTH, GlassClimate.DRY, true);
        changesNothing(helper, Climate.WET);
        // Beside it, looking away.
        pane(helper, BLOCK.north(), Direction.NORTH, GlassClimate.DRY, true);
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

    private static void unmarkedDoNothing(GameTestHelper helper) {
        helper.setBlock(BLOCK, Blocks.COBBLESTONE);
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.WET, false);
        pane(helper, BLOCK.north(), Direction.SOUTH, GlassClimate.DRY, false);
        helper.runAfterDelay(TWO_PULSES, () -> {
            helper.assertBlockPresent(Blocks.COBBLESTONE, BLOCK);
            helper.succeed();
        });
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
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.DRY, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(mobs(spawner(helper)), Set.of(id(EntityTypes.HUSK)), "after a dry pane"))
                .thenExecute(() -> pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.CLEAR, true))
                .thenWaitUntil(() -> helper.assertValueEqual(mobs(spawner(helper)), Set.of(id(EntityTypes.ZOMBIE)), "after a clear pane"))
                .thenSucceed();
    }

    private static void spawnerIgnoresUnmarked(GameTestHelper helper) {
        spawnerOf(helper, List.of(plainData(EntityTypes.SKELETON)));
        pane(helper, BLOCK.south(), Direction.NORTH, GlassClimate.COLD, false);
        helper.runAfterDelay(TWO_PULSES, () -> {
            helper.assertValueEqual(mobs(spawner(helper)), Set.of(id(EntityTypes.SKELETON)), "mobs in the spawner");
            helper.succeed();
        });
    }

    // Helpers

    private static void pressBoth(GameTestHelper helper, GlassClimate south, GlassClimate north) {
        pane(helper, BLOCK.south(), Direction.NORTH, south, true);
        pane(helper, BLOCK.north(), Direction.SOUTH, north, true);
    }

    private static void pane(GameTestHelper helper, BlockPos pos, Direction facing, GlassClimate climate, boolean marked) {
        helper.setBlock(pos, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate)
                .setValue(DawnglassBlock.PLACED_SINCE_0_4, marked));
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
