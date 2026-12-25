package net.frostytrix.dawnglass.crafting;

import java.util.List;

import com.mojang.serialization.MapCodec;
import net.frostytrix.dawnglass.ModContent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

/**
 * A casement alone gives back its pane, with its climate and its name. Vanilla's transmute recipe does the same but needs a
 * second item. The trapdoor is the casement's crafting remainder, so it stays in the grid.
 */
public final class CasementApartRecipe extends NormalCraftingRecipe {
    private static final CasementApartRecipe INSTANCE = new CasementApartRecipe();
    public static final RecipeSerializer<CasementApartRecipe> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    private CasementApartRecipe() {
        super(new CommonInfo(true), new CraftingBookInfo(CraftingBookCategory.REDSTONE, ""));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.ingredientCount() == 1 && !casementIn(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack casement = casementIn(input);
        return casement.isEmpty() ? ItemStack.EMPTY : TransmuteRecipe.createWithOriginalComponents(pane(), casement);
    }

    private static ItemStack casementIn(CraftingInput input) {
        return input.items().stream().filter(stack -> stack.is(ModContent.CASEMENT_ITEM.get())).findFirst().orElse(ItemStack.EMPTY);
    }

    private static ItemStackTemplate pane() {
        return new ItemStackTemplate(ModContent.DAWNGLASS_ITEM.get());
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(ingredient());
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new ShapelessCraftingRecipeDisplay(
                List.of(ingredient().display()),
                new SlotDisplay.ItemStackSlotDisplay(pane()),
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    }

    private static Ingredient ingredient() {
        return Ingredient.of(ModContent.CASEMENT_ITEM.get());
    }

    @Override
    public RecipeSerializer<CasementApartRecipe> getSerializer() {
        return SERIALIZER;
    }
}
