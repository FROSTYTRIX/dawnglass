package net.frostytrix.dawnglass.world;

import java.util.List;
import java.util.Optional;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects.Touched;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The Nether's heat: runs the furnace a pane is pressed on, or bakes raw blocks where they stand. */
public final class KilnGlass {
    /** Raw blocks only. Baking everything a furnace takes would crack brick walls and glaze coloured terracotta. */
    public static final TagKey<Block> BAKES = TagKey.create(Registries.BLOCK, Dawnglass.id("bakes"));

    /**
     * One tick longer than a pulse. A furnace goes out, or takes its own fuel, in the tick its heat reaches 0, so at
     * least 1 must be left when the next pulse comes.
     */
    private static final int HEAT = Pulse.PERIOD + 1;

    private static final int INPUT = 0;
    private static final int RESULT = 2;

    private KilnGlass() {
    }

    /** Returns whether the pane heated a furnace or baked a block. */
    static boolean pulse(ServerLevel level, BlockPos pane, Direction front, List<Touched> reach) {
        // Nothing is touched when the block in front isn't loaded.
        if (reach.isEmpty()) {
            return false;
        }
        Touched pressed = reach.getFirst();
        if (pressed.pos().equals(pane.relative(front))
                && level.getBlockEntity(pressed.pos()) instanceof AbstractFurnaceBlockEntity furnace) {
            return heat(level, pressed, furnace);
        }
        return bake(level, reach);
    }

    // Furnaces

    private static boolean heat(ServerLevel level, Touched block, AbstractFurnaceBlockEntity furnace) {
        int left = furnace.litTimeRemaining;
        // While its own fuel lasts until the next pulse, the pane waits. Any later, and the furnace would take another piece.
        if (left > Pulse.PERIOD || isHeatedByAnotherPane(furnace) || !canCook(level, furnace)) {
            return false;
        }
        furnace.litTimeRemaining = HEAT;
        furnace.litTotalTime = HEAT;
        level.blockEntityChanged(block.pos());
        // The furnace only updates this when it lights or goes out by itself.
        if (!block.state().getValue(AbstractFurnaceBlock.LIT)) {
            level.setBlockAndUpdate(block.pos(), block.state().setValue(AbstractFurnaceBlock.LIT, true));
        }
        return true;
    }

    /** A pane's own heat is down to its last tick at its next pulse. More than that comes from another pane. */
    private static boolean isHeatedByAnotherPane(AbstractFurnaceBlockEntity furnace) {
        return furnace.litTotalTime == HEAT && furnace.litTimeRemaining > 1;
    }

    /** Vanilla's own check is private: something to cook, and room for what comes out. */
    private static boolean canCook(ServerLevel level, AbstractFurnaceBlockEntity furnace) {
        RecipeType<? extends AbstractCookingRecipe> type = recipesOf(furnace);
        ItemStack input = furnace.getItem(INPUT);
        if (type == null || input.isEmpty()) {
            return false;
        }
        ItemStack cooked = cook(level, type, input).orElse(ItemStack.EMPTY);
        if (cooked.isEmpty()) {
            return false;
        }
        ItemStack waiting = furnace.getItem(RESULT);
        return waiting.isEmpty()
                || ItemStack.isSameItemSameComponents(waiting, cooked)
                && waiting.getCount() + cooked.getCount() <= Math.min(furnace.getMaxStackSize(), cooked.getMaxStackSize());
    }

    /** Null for another mod's furnace: there is no telling what it cooks. */
    private static @Nullable RecipeType<? extends AbstractCookingRecipe> recipesOf(AbstractFurnaceBlockEntity furnace) {
        return switch (furnace) {
            case FurnaceBlockEntity ignored -> RecipeType.SMELTING;
            case BlastFurnaceBlockEntity ignored -> RecipeType.BLASTING;
            case SmokerBlockEntity ignored -> RecipeType.SMOKING;
            default -> null;
        };
    }

    // Blocks

    private static boolean bake(ServerLevel level, List<Touched> reach) {
        for (Touched block : reach) {
            Block baked = block.state().is(BAKES) ? bakedFrom(level, block.state()) : null;
            if (baked != null) {
                BlockState result = baked.defaultBlockState();
                // Another mod's block may be lower than what it bakes into: lift whoever stands on it.
                ClimateEffects.change(level, block.pos(), Block.pushEntitiesUp(block.state(), result, level, block.pos()));
                return true;
            }
        }
        return false;
    }

    private static @Nullable Block bakedFrom(ServerLevel level, BlockState raw) {
        ItemStack stack = new ItemStack(raw.getBlock());
        if (stack.isEmpty()) {
            return null;
        }
        ItemStack baked = cook(level, RecipeType.SMELTING, stack).orElse(ItemStack.EMPTY);
        return baked.getItem() instanceof BlockItem item && item.getBlock() != raw.getBlock() ? item.getBlock() : null;
    }

    private static <T extends AbstractCookingRecipe> Optional<ItemStack> cook(ServerLevel level, RecipeType<T> type, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return level.recipeAccess().getRecipeFor(type, input, level).map(recipe -> recipe.value().assemble(input));
    }
}
