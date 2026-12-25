package net.frostytrix.dawnglass.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.core.Climate;
import net.frostytrix.dawnglass.world.ClimateEffects;
import net.frostytrix.dawnglass.world.KilnGlass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.level.block.Block;

/** The data files as a player meets them: every recipe can be learned and shown, and every raw block can be baked. */
final class BreakDataTests {
    private static final Set<String> RECIPES = Set.of("dawnglass", "casement", "casement_apart");

    private BreakDataTests() {
    }

    static void addTo(TestIndex index) {
        index.test("break_data_recipes_are_in_the_recipe_book", BreakDataTests::recipesAreInTheBook, 20);
        index.test("break_data_every_raw_block_bakes", BreakDataTests::everyRawBlockBakes, 20);
    }

    private static void recipesAreInTheBook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        List<ResourceKey<Recipe<?>>> ours = new ArrayList<>();
        server.getRecipeManager().getRecipes().forEach(recipe -> {
            if (recipe.id().identifier().getNamespace().equals(Dawnglass.MOD_ID)) {
                ours.add(recipe.id());
            }
        });
        helper.assertValueEqual(ours.stream().map(key -> key.identifier().getPath()).collect(Collectors.toSet()), RECIPES, "recipes");

        for (ResourceKey<Recipe<?>> key : ours) {
            helper.assertTrue(server.getAdvancements().getAllAdvancements().stream()
                    .anyMatch(advancement -> advancement.value().rewards().recipes().contains(key)), "Nothing teaches " + key);
            List<RecipeDisplayEntry> shown = new ArrayList<>();
            server.getRecipeManager().listDisplaysForRecipe(key, shown::add);
            helper.assertFalse(shown.isEmpty(), "The recipe book can't show " + key);
        }
        helper.succeed();
    }

    private static void everyRawBlockBakes(GameTestHelper helper) {
        BlockPos pane = new BlockPos(2, 2, 5);
        BlockPos pressed = pane.relative(Direction.EAST);
        for (Holder<Block> raw : BuiltInRegistries.BLOCK.getTagOrEmpty(KilnGlass.BAKES)) {
            helper.setBlock(pressed, raw.value());
            helper.assertTrue(ClimateEffects.pulse(helper.getLevel(), helper.absolutePos(pane), Direction.EAST, Climate.KILNED),
                    raw.value() + " should bake");
            helper.assertBlockNotPresent(raw.value(), pressed);
        }
        helper.succeed();
    }
}
