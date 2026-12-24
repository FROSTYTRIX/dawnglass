package net.frostytrix.dawnglass.world;

import java.util.List;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.core.Pulse;
import net.frostytrix.dawnglass.world.ClimateEffects.Touched;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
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
     * Enough for two pulses and one tick more. A furnace goes out, or takes its own fuel, in the tick its heat reaches 0.
     * The next pulse can be missed when another pane heated the furnace and is gone, or come late after a reload.
     */
    private static final int HEAT = 2 * Pulse.PERIOD + 1;
    /** What a pane finds of its own heat at its next pulse. */
    private static final int HEAT_AFTER_A_PULSE = HEAT - Pulse.PERIOD;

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
        if (furnace.litTimeRemaining > leftWhenThePaneSteps(furnace)) {
            return false;
        }
        AbstractCookingRecipe recipe = nextRecipe(level, furnace);
        if (recipe == null) {
            return false;
        }
        furnace.litTimeRemaining = HEAT;
        furnace.litTotalTime = HEAT;
        setSpeed(level, furnace, recipe);
        level.blockEntityChanged(block.pos());
        // The furnace only updates this when it lights or goes out by itself.
        if (!block.state().getValue(AbstractFurnaceBlock.LIT)) {
            level.setBlockAndUpdate(block.pos(), block.state().setValue(AbstractFurnaceBlock.LIT, true));
        }
        return true;
    }

    /**
     * With more left than this, the pane waits. Heat above it that a pane gave comes from another pane. The furnace's own
     * fuel is taken over earlier, or it would light another piece if the next pulse came late.
     */
    private static int leftWhenThePaneSteps(AbstractFurnaceBlockEntity furnace) {
        return furnace.litTotalTime == HEAT ? HEAT_AFTER_A_PULSE : 2 * Pulse.PERIOD;
    }

    /**
     * Blast furnaces and smokers cook twice as fast, but a furnace only works out its speed when it lights fuel. This does
     * the same as if it had lit coal, and keeps the progress made so far.
     */
    private static void setSpeed(ServerLevel level, AbstractFurnaceBlockEntity furnace, AbstractCookingRecipe recipe) {
        float speed = furnace.getSpeedMultiplier(level, new ItemStack(Items.COAL));
        if (speed <= 0 || speed == furnace.speedMultiplier) {
            return;
        }
        float done = furnace.cookingTotalTime > 0 ? (float) furnace.cookingTimer / furnace.cookingTotalTime : 0;
        furnace.speedMultiplier = speed;
        furnace.cookingTotalTime = Mth.ceil(recipe.cookingTime() / speed);
        furnace.cookingTimer = Mth.ceil(done * furnace.cookingTotalTime);
    }

    /** What the furnace would cook next, or null if it can't. Vanilla's own check is private. */
    private static @Nullable AbstractCookingRecipe nextRecipe(ServerLevel level, AbstractFurnaceBlockEntity furnace) {
        RecipeType<? extends AbstractCookingRecipe> type = recipesOf(furnace);
        ItemStack input = furnace.getItem(INPUT);
        if (type == null || input.isEmpty()) {
            return null;
        }
        AbstractCookingRecipe recipe = recipeFor(level, type, input);
        return recipe != null && hasRoomFor(furnace, recipe.assemble(new SingleRecipeInput(input))) ? recipe : null;
    }

    private static boolean hasRoomFor(AbstractFurnaceBlockEntity furnace, ItemStack cooked) {
        ItemStack waiting = furnace.getItem(RESULT);
        return !cooked.isEmpty() && (waiting.isEmpty()
                || ItemStack.isSameItemSameComponents(waiting, cooked)
                && waiting.getCount() + cooked.getCount() <= Math.min(furnace.getMaxStackSize(), cooked.getMaxStackSize()));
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
        AbstractCookingRecipe recipe = recipeFor(level, RecipeType.SMELTING, stack);
        ItemStack baked = recipe == null ? ItemStack.EMPTY : recipe.assemble(new SingleRecipeInput(stack));
        return baked.getItem() instanceof BlockItem item && item.getBlock() != raw.getBlock() ? item.getBlock() : null;
    }

    private static <T extends AbstractCookingRecipe> @Nullable T recipeFor(
            ServerLevel level, RecipeType<T> type, ItemStack stack) {
        return level.recipeAccess().getRecipeFor(type, new SingleRecipeInput(stack), level).map(RecipeHolder::value).orElse(null);
    }
}
