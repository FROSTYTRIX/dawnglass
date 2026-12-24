package net.frostytrix.dawnglass.gametest;

import java.util.List;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.CasementBlock;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.StillGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** Attempts to break an upright casement: redstone, mobs in the way, and climates that should rest while it is open. */
final class BreakCasementTests {
    /** On the floor, looking north. */
    private static final BlockPos CASEMENT = new BlockPos(5, 1, 8);
    private static final BlockPos TARGET = new BlockPos(5, 1, 5);
    private static final BlockPos POWER = CASEMENT.east();
    /** The doorway of the pen: two casements, one above the other. */
    private static final BlockPos DOOR = new BlockPos(5, 1, 3);
    private static final BlockPos INSIDE = new BlockPos(5, 1, 5);
    private static final BlockPos OUTSIDE = new BlockPos(5, 1, 1);
    private static final int TWO_PULSES = 2 * Pulse.PERIOD + 10;
    /** For a mob to land, and a block entity to load. */
    private static final int SETTLED = 10;

    private BreakCasementTests() {
    }

    static void addTo(TestIndex index) {
        index.test("break_casement_hand_against_redstone", BreakCasementTests::handAgainstRedstone, 20);
        index.test("break_casement_opened_by_its_own_signal", BreakCasementTests::openedByItsOwnSignal, 600);
        index.test("break_casement_pistons_leave_it", BreakCasementTests::pistonsLeaveIt, 60);
        index.test("break_casement_mobs_path_through_when_open", BreakCasementTests::mobsPathThrough, 300);
        index.test("break_casement_closing_on_a_mob", BreakCasementTests::closingOnAMob, 60);
        index.test("break_casement_opened_during_a_mixture", BreakCasementTests::openedDuringAMixture, 20);
        index.test("break_casement_open_is_not_pressed", BreakCasementTests::openIsNotPressed, 20);
        index.test("break_casement_open_leaves_a_spawner", BreakCasementTests::openLeavesASpawner, 400);
        index.test("break_casement_still_glass_after_a_reload", BreakCasementTests::stillAfterReload, 60);
    }

    // Redstone

    /** Closed by hand while powered, it stays closed until the signal comes back. */
    private static void handAgainstRedstone(GameTestHelper helper) {
        hang(helper, CASEMENT, GlassClimate.COLD, false);
        helper.setBlock(POWER, Blocks.REDSTONE_BLOCK);
        assertOpen(helper, CASEMENT, true);
        helper.useBlock(CASEMENT);
        assertOpen(helper, CASEMENT, false);
        // Any other neighbour changing must not open it again.
        helper.setBlock(CASEMENT.west(), Blocks.STONE);
        assertOpen(helper, CASEMENT, false);
        helper.setBlock(POWER, Blocks.AIR);
        assertOpen(helper, CASEMENT, false);
        helper.setBlock(POWER, Blocks.REDSTONE_BLOCK);
        assertOpen(helper, CASEMENT, true);
        helper.succeed();
    }

    /** Its comparator opens it, which ends the signal, which closes it: a slow cycle, and never a storm of updates. */
    private static void openedByItsOwnSignal(GameTestHelper helper) {
        helper.setBlock(TARGET, Blocks.CAULDRON);
        helper.setBlock(TARGET.west(), Blocks.CAULDRON);
        helper.setBlock(CASEMENT.south(), Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.NORTH));
        for (BlockPos wire : List.of(new BlockPos(5, 1, 10), new BlockPos(6, 1, 10), new BlockPos(7, 1, 10), new BlockPos(7, 1, 9),
                new BlockPos(7, 1, 8))) {
            helper.setBlock(wire, Blocks.REDSTONE_WIRE);
        }
        // Reads the wire in the east and powers the casement in the west.
        helper.setBlock(POWER, Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.EAST));
        hang(helper, CASEMENT, GlassClimate.WET, false);
        helper.startSequence()
                .thenWaitUntil(() -> assertOpen(helper, CASEMENT, true))
                .thenWaitUntil(() -> assertOpen(helper, CASEMENT, false))
                .thenExecute(() -> helper.assertFalse(helper.getBlockEntity(CASEMENT, DawnglassBlockEntity.class).isWorking(),
                        "Closed again, it hasn't worked yet"))
                .thenWaitUntil(() -> assertOpen(helper, CASEMENT, true))
                .thenWaitUntil(() -> assertOpen(helper, CASEMENT, false))
                .thenSucceed();
    }

    private static void pistonsLeaveIt(GameTestHelper helper) {
        BlockPos piston = CASEMENT.south();
        hang(helper, CASEMENT, GlassClimate.COLD, false);
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.NORTH));
        helper.setBlock(piston.south(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertBlockPresent(ModContent.CASEMENT.get(), CASEMENT);
                    helper.assertBlockProperty(piston, PistonBaseBlock.EXTENDED, false);
                    helper.useBlock(CASEMENT);
                    // Taken away and put back, so the piston tries again.
                    helper.setBlock(piston.south(), Blocks.AIR);
                    helper.setBlock(piston.south(), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    assertOpen(helper, CASEMENT, true);
                    helper.assertBlockProperty(piston, PistonBaseBlock.EXTENDED, false);
                })
                .thenSucceed();
    }

    // Mobs

    /** A pen with no other way out. */
    private static void mobsPathThrough(GameTestHelper helper) {
        buildPen(helper);
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.HUSK, INSIDE);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> {
                    helper.assertFalse(findsWayOut(helper, mob), "A mob should not plan a way through closed glass");
                    swingDoor(helper);
                    helper.assertTrue(findsWayOut(helper, mob), "A mob should find the way through an open casement");
                })
                .thenWaitUntil(() -> {
                    Vec3 goal = Vec3.atBottomCenterOf(helper.absolutePos(OUTSIDE));
                    if (mob.getNavigation().isDone()) {
                        mob.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.0);
                    }
                    helper.assertTrue(mob.position().distanceTo(goal) < 1.5, "The mob is still on its way");
                })
                .thenSucceed();
    }

    /** Whoever stands in the doorway isn't hurt, and can still leave. */
    private static void closingOnAMob(GameTestHelper helper) {
        buildPen(helper);
        swingDoor(helper);
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.HUSK, DOOR);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> swingDoor(helper))
                .thenExecuteAfter(2 * SETTLED, () -> {
                    assertOpen(helper, DOOR, false);
                    helper.assertValueEqual(mob.getHealth(), mob.getMaxHealth(), "health after standing in the glass");
                    double before = mob.getZ();
                    mob.move(MoverType.SELF, new Vec3(0, 0, -0.8));
                    helper.assertTrue(before - mob.getZ() > 0.7, "The mob is stuck in the glass");
                })
                .thenSucceed();
    }

    // Climates

    private static void openedDuringAMixture(GameTestHelper helper) {
        BlockState water = Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
        BlockPos cold = new BlockPos(5, 1, 2);
        hang(helper, CASEMENT, GlassClimate.WET, true);
        helper.setBlock(TARGET, water);
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(cold), Direction.SOUTH, Climate.COLD);
        helper.assertBlockPresent(Blocks.WATER_CAULDRON, TARGET);

        helper.useBlock(CASEMENT);
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(cold), Direction.SOUTH, Climate.COLD);
        helper.assertBlockPresent(Blocks.POWDER_SNOW_CAULDRON, TARGET);
        helper.succeed();
    }

    private static void openIsNotPressed(GameTestHelper helper) {
        BlockPos wet = TARGET.south();
        BlockPos dry = TARGET.north();
        helper.setBlock(TARGET, Blocks.COBBLESTONE);
        hang(helper, wet, GlassClimate.WET, true);
        helper.setBlock(dry, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, Direction.SOUTH)
                .setValue(DawnglassBlock.CLIMATE, GlassClimate.DRY)
                .setValue(DawnglassBlock.PLACED_SINCE_0_4, true));
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(dry), Direction.SOUTH, Climate.DRY);
        helper.assertBlockPresent(Blocks.COBBLESTONE, TARGET);

        helper.useBlock(wet);
        ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(dry), Direction.SOUTH, Climate.DRY);
        helper.assertBlockPresent(Blocks.GRAVEL, TARGET);
        helper.succeed();
    }

    private static void openLeavesASpawner(GameTestHelper helper) {
        BlockPos casement = TARGET.south();
        helper.setBlock(TARGET, Blocks.SPAWNER);
        helper.getBlockEntity(TARGET, SpawnerBlockEntity.class).setEntityId(EntityTypes.SKELETON, helper.getLevel().getRandom());
        hang(helper, casement, GlassClimate.COLD, true);
        helper.startSequence()
                .thenExecuteAfter(TWO_PULSES, () -> {
                    assertSpawns(helper, EntityTypes.SKELETON);
                    helper.useBlock(casement);
                })
                .thenWaitUntil(() -> assertSpawns(helper, EntityTypes.STRAY))
                .thenSucceed();
    }

    /** Saved while open, it must not hold anything once loaded, and must again once closed. */
    private static void stillAfterReload(GameTestHelper helper) {
        hang(helper, CASEMENT, GlassClimate.STILLED, true);
        reload(helper);
        helper.startSequence()
                .thenExecuteAfter(SETTLED, () -> {
                    assertHolds(helper, false);
                    helper.useBlock(CASEMENT);
                    assertHolds(helper, true);
                    reload(helper);
                })
                .thenExecuteAfter(SETTLED, () -> {
                    assertHolds(helper, true);
                    helper.useBlock(CASEMENT);
                    assertHolds(helper, false);
                })
                .thenSucceed();
    }

    // Helpers

    private static void hang(GameTestHelper helper, BlockPos pos, GlassClimate climate, boolean open) {
        helper.setBlock(pos, ModContent.CASEMENT.get().defaultBlockState()
                .setValue(DawnglassBlock.CLIMATE, climate)
                .setValue(CasementBlock.OPEN, open));
    }

    private static void assertOpen(GameTestHelper helper, BlockPos pos, boolean open) {
        helper.assertBlockProperty(pos, CasementBlock.OPEN, open);
    }

    private static void buildPen(GameTestHelper helper) {
        for (BlockPos wall : BlockPos.betweenClosed(3, 1, 3, 7, 2, 7)) {
            boolean inside = wall.getX() > 3 && wall.getX() < 7 && wall.getZ() > 3 && wall.getZ() < 7;
            if (!inside) {
                helper.setBlock(wall, Blocks.STONE);
            }
        }
        hang(helper, DOOR, GlassClimate.CLEAR, false);
        hang(helper, DOOR.above(), GlassClimate.CLEAR, false);
    }

    private static void swingDoor(GameTestHelper helper) {
        helper.useBlock(DOOR);
        helper.useBlock(DOOR.above());
    }

    private static boolean findsWayOut(GameTestHelper helper, Mob mob) {
        Path path = mob.getNavigation().createPath(helper.absolutePos(OUTSIDE), 0);
        return path != null && path.canReach();
    }

    private static void assertSpawns(GameTestHelper helper, EntityType<?> type) {
        SpawnerBlockEntity spawner = helper.getBlockEntity(TARGET, SpawnerBlockEntity.class);
        String mob = spawner.saveCustomOnly(helper.getLevel().registryAccess()).read("SpawnData", SpawnData.CODEC)
                .flatMap(data -> data.getEntityToSpawn().getString("id")).orElse("none");
        helper.assertValueEqual(mob, BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), "mob in the spawner");
    }

    private static void assertHolds(GameTestHelper helper, boolean holds) {
        helper.assertValueEqual(StillGlass.holds(helper.getLevel(), helper.absolutePos(TARGET)), holds, "whether the block is held still");
    }

    /** As a chunk does: saved, and read by a new block entity. */
    private static void reload(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CASEMENT);
        BlockEntity before = helper.getBlockEntity(CASEMENT, DawnglassBlockEntity.class);
        CompoundTag saved = before.saveWithFullMetadata(helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(pos);
        BlockEntity after = BlockEntity.loadStatic(pos, helper.getBlockState(CASEMENT), saved, helper.getLevel().registryAccess());
        helper.assertTrue(after != null, "The casement's data should load");
        helper.getLevel().setBlockEntity(after);
    }
}
