package net.frostytrix.weatherglass.gametest;

import java.util.List;

import net.frostytrix.weatherglass.ModContent;
import net.frostytrix.weatherglass.block.GlassClimate;
import net.frostytrix.weatherglass.block.WeatherglassBlock;
import net.frostytrix.weatherglass.block.WeatherglassItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;

/** Crafting, breaking and placing a pane. */
final class ItemTests {
    private static final BlockPos FLOOR = new BlockPos(5, 0, 5);
    private static final BlockPos PANE = FLOOR.above();

    private ItemTests() {
    }

    static void addTo(TestIndex index) {
        index.test("recipe_crafts_one_clear_pane", ItemTests::recipeCraftsOneClearPane, 20);
        index.test("clear_pane_stacks_after_use", ItemTests::clearPaneStacksAfterUse, 20);
        for (GlassClimate climate : GlassClimate.values()) {
            String name = climate.getSerializedName();
            index.test("breaking_keeps_climate_" + name, helper -> breakingKeepsClimate(helper, climate), 20);
            index.test("placing_restores_climate_" + name, helper -> placingRestoresClimate(helper, climate), 20);
        }
    }

    private static void recipeCraftsOneClearPane(GameTestHelper helper) {
        ItemStack crafted = craft(helper);
        helper.assertTrue(crafted.is(ModContent.WEATHERGLASS_ITEM.get()), "the recipe should give a weatherglass");
        helper.assertValueEqual(crafted.getCount(), 1, "panes crafted");
        assertClimate(helper, crafted, GlassClimate.CLEAR);
        helper.succeed();
    }

    private static void breakingKeepsClimate(GameTestHelper helper, GlassClimate climate) {
        assertClimate(helper, breakPane(helper, climate), climate);
        helper.succeed();
    }

    private static void clearPaneStacksAfterUse(GameTestHelper helper) {
        ItemStack dropped = breakPane(helper, GlassClimate.CLEAR);
        helper.assertTrue(ItemStack.isSameItemSameComponents(dropped, craft(helper)), "a used clear pane should stack with a crafted one");
        helper.assertTrue(ItemStack.isSameItemSameComponents(dropped, WeatherglassItem.of(GlassClimate.CLEAR)),
                "a used clear pane should stack with one from the creative menu");
        helper.succeed();
    }

    private static void placingRestoresClimate(GameTestHelper helper, GlassClimate climate) {
        ItemStack dropped = breakPane(helper, climate);
        helper.assertTrue(ItemStack.isSameItemSameComponents(dropped, WeatherglassItem.of(climate)),
                "a dropped pane should stack with one from the creative menu");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        helper.placeAt(player, dropped, FLOOR, Direction.UP);
        helper.assertBlockPresent(ModContent.WEATHERGLASS.get(), PANE);
        helper.assertBlockProperty(PANE, WeatherglassBlock.CLIMATE, climate);
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper) {
        CraftingInput column = CraftingInput.of(1, 3,
                List.of(new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.GLASS_PANE), new ItemStack(Items.COPPER_INGOT)));
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, column, helper.getLevel())
                .map(recipe -> recipe.value().assemble(column))
                .orElseThrow(() -> helper.assertionException("no recipe matches copper, glass pane, copper in a column"));
    }

    /** Breaks a pane with nothing in hand and returns the one stack it dropped. */
    private static ItemStack breakPane(GameTestHelper helper, GlassClimate climate) {
        helper.setBlock(PANE, ModContent.WEATHERGLASS.get().defaultBlockState().setValue(WeatherglassBlock.CLIMATE, climate));
        helper.getLevel().destroyBlock(helper.absolutePos(PANE), true);
        List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertValueEqual(drops.size(), 1, "stacks dropped");
        ItemStack stack = drops.getFirst().getItem().copy();
        drops.getFirst().discard();
        helper.assertTrue(stack.is(ModContent.WEATHERGLASS_ITEM.get()), "a weatherglass should drop itself");
        helper.assertValueEqual(stack.getCount(), 1, "panes dropped");
        return stack;
    }

    /** A clear pane must have no block state at all, not one that says clear. */
    private static void assertClimate(GameTestHelper helper, ItemStack stack, GlassClimate climate) {
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        if (climate == GlassClimate.CLEAR) {
            helper.assertTrue(state == null, "a clear pane should carry no block state");
        } else {
            helper.assertTrue(state != null && state.get(WeatherglassBlock.CLIMATE) == climate,
                    "the dropped pane should be " + climate.getSerializedName());
        }
    }
}
