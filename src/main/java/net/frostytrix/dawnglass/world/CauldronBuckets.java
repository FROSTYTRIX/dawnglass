package net.frostytrix.dawnglass.world;

import net.frostytrix.dawnglass.core.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * Dispensers empty the cauldrons that a wet or cold pane fills, once they are full. Until then they keep their bucket, which
 * vanilla would throw out at any cauldron.
 */
public final class CauldronBuckets {
    private CauldronBuckets() {
    }

    /** Goes in front of whatever a dispenser does with an empty bucket now, and leaves it every other case. */
    public static void register() {
        DispenseItemBehavior before = DispenserBlock.DISPENSER_REGISTRY.getOrDefault(Items.BUCKET, new DefaultDispenseItemBehavior());
        DispenseItemBehavior emptying = new Emptying();
        DispenserBlock.registerBehavior(Items.BUCKET, (source, buckets) ->
                (isFilledByPane(source.level(), target(source)) ? emptying : before).dispense(source, buckets));
    }

    private static BlockPos target(BlockSource source) {
        return source.pos().relative(source.state().getValue(DispenserBlock.FACING));
    }

    /** Whether a pane at work reaches this cauldron and could fill it, or has. Lava is none of its business. */
    private static boolean isFilledByPane(ServerLevel level, BlockPos pos) {
        BlockState state = ClimateEffects.stateAt(level, pos);
        return state != null
                && (state.is(Blocks.CAULDRON) || filledFrom(state) != null)
                && (ClimateEffects.reaches(level, pos, Climate.WET) || ClimateEffects.reaches(level, pos, Climate.COLD));
    }

    /** What an empty bucket becomes here, however much there is. */
    private static @Nullable Item filledFrom(BlockState cauldron) {
        return cauldron.is(Blocks.WATER_CAULDRON) ? Items.WATER_BUCKET
                : cauldron.is(Blocks.POWDER_SNOW_CAULDRON) ? Items.POWDER_SNOW_BUCKET : null;
    }

    /** A failed try only clicks. */
    private static final class Emptying extends OptionalDispenseItemBehavior {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack buckets) {
            ServerLevel level = source.level();
            BlockPos pos = target(source);
            BlockState cauldron = level.getBlockState(pos);
            Item filled = filledFrom(cauldron);
            setSuccess(filled != null && cauldron.getValue(LayeredCauldronBlock.LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL);
            if (!isSuccess()) {
                return buckets;
            }
            level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            return consumeWithRemainder(source, buckets, new ItemStack(filled));
        }
    }
}
