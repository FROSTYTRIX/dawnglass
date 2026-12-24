package net.frostytrix.dawnglass.gametest;

import java.util.List;

import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.FrogVariant;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/**
 * Tadpoles growing up in front of panes. The biome is always one whose own frog differs from the one the pane would
 * give, so a test can't pass by accident.
 */
final class FrogTests {
    private static final BlockPos POND = new BlockPos(5, 1, 5);
    /** Both stand on the floor, on either side of the pond. */
    private static final BlockPos SOUTH_PANE = new BlockPos(5, 1, 8);
    private static final BlockPos NORTH_PANE = new BlockPos(5, 1, 2);
    private static final BlockPos SKYLIGHT = new BlockPos(5, 4, 5);

    private FrogTests() {
    }

    static void addTo(TestIndex index) {
        index.alone("cold_pane_raises_cold_frog", helper -> {
            pond(helper, Biomes.DESERT);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.COLD);
            growsInto(helper, FrogVariants.COLD);
        }, 100);
        index.alone("dry_pane_raises_warm_frog", helper -> {
            pond(helper, Biomes.SNOWY_PLAINS);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.DRY);
            growsInto(helper, FrogVariants.WARM);
        }, 100);
        // In plains neither cold nor warm is the biome's own, so this also catches one pane winning over the other.
        index.alone("cold_and_dry_leave_the_biomes_frog", helper -> {
            pond(helper, Biomes.PLAINS);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.COLD);
            pane(helper, NORTH_PANE, Direction.SOUTH, GlassClimate.DRY);
            growsInto(helper, FrogVariants.TEMPERATE);
        }, 100);
        index.alone("wet_pane_leaves_the_biomes_frog", helper -> {
            pond(helper, Biomes.DESERT);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.WET);
            growsInto(helper, FrogVariants.WARM);
        }, 100);
        index.alone("wet_pane_does_not_cancel_cold", helper -> {
            pond(helper, Biomes.DESERT);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.COLD);
            pane(helper, NORTH_PANE, Direction.SOUTH, GlassClimate.WET);
            growsInto(helper, FrogVariants.COLD);
        }, 100);
        index.alone("clear_pane_leaves_the_biomes_frog", helper -> {
            pond(helper, Biomes.DESERT);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.CLEAR);
            growsInto(helper, FrogVariants.WARM);
        }, 100);
        index.alone("no_pane_leaves_the_biomes_frog", helper -> {
            pond(helper, Biomes.SNOWY_PLAINS);
            growsInto(helper, FrogVariants.COLD);
        }, 100);
        index.alone("wall_keeps_the_climate_from_a_tadpole", helper -> {
            pond(helper, Biomes.DESERT);
            pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.COLD);
            for (BlockPos pos : BlockPos.betweenClosed(3, 1, 7, 7, 3, 7)) {
                helper.setBlock(pos, Blocks.STONE);
            }
            growsInto(helper, FrogVariants.WARM);
        }, 100);
        index.alone("skylight_raises_cold_frog", helper -> {
            pond(helper, Biomes.DESERT);
            pane(helper, SKYLIGHT, Direction.DOWN, GlassClimate.COLD);
            growsInto(helper, FrogVariants.COLD);
        }, 100);
        index.alone("spawned_frog_keeps_the_biomes_variant", FrogTests::spawnedFrogKeepsItsVariant, 100);
    }

    private static void spawnedFrogKeepsItsVariant(GameTestHelper helper) {
        pond(helper, Biomes.DESERT);
        pane(helper, SOUTH_PANE, Direction.NORTH, GlassClimate.COLD);
        Frog frog = helper.spawn(EntityTypes.FROG, POND, EntitySpawnReason.SPAWN_ITEM_USE);
        assertVariant(helper, frog, FrogVariants.WARM);
        helper.succeed();
    }

    /**
     * One block of water in a stone basin, open above. The biome isn't put back: every test gets a place of its own, and
     * by the time a listener hears that the test is over, its chunks may already be unloaded.
     */
    private static void pond(GameTestHelper helper, ResourceKey<Biome> biome) {
        helper.setBiome(biome);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(POND.relative(side), Blocks.STONE);
        }
        helper.setBlock(POND, Blocks.WATER);
    }

    private static void pane(GameTestHelper helper, BlockPos pos, Direction facing, GlassClimate climate) {
        helper.setBlock(pos, ModContent.DAWNGLASS.get().defaultBlockState()
                .setValue(DawnglassBlock.FACING, facing)
                .setValue(DawnglassBlock.CLIMATE, climate));
    }

    /** Releases a tadpole one tick short of growing up, as a bucket would, and lets it grow by itself. */
    private static void growsInto(GameTestHelper helper, ResourceKey<FrogVariant> expected) {
        Tadpole tadpole = helper.spawn(EntityTypes.TADPOLE, POND);
        CompoundTag bucket = new CompoundTag();
        bucket.putInt("Age", Tadpole.ticksToBeFrog - 1);
        tadpole.loadFromBucketTag(bucket);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(frogs(helper).size(), 1, "grown frogs"))
                .thenExecute(() -> {
                    helper.assertTrue(tadpole.isRemoved(), "the tadpole is still there");
                    assertVariant(helper, frogs(helper).getFirst(), expected);
                })
                .thenSucceed();
    }

    private static List<Frog> frogs(GameTestHelper helper) {
        return helper.getEntities(EntityTypes.FROG);
    }

    private static void assertVariant(GameTestHelper helper, Frog frog, ResourceKey<FrogVariant> expected) {
        helper.assertTrue(frog.getVariant().is(expected),
                "expected a " + expected.identifier() + " frog, got " + frog.getVariant().getRegisteredName());
    }
}
