package net.frostytrix.dawnglass.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.ModContent;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;

/** Crafting, breaking and placing a pane, and what its tooltip says. */
final class ItemTests {
    private static final BlockPos FLOOR = new BlockPos(5, 0, 5);
    private static final BlockPos PANE = FLOOR.above();
    private static final String TEXT = "block.dawnglass.dawnglass";

    private ItemTests() {
    }

    static void addTo(TestIndex index) {
        index.test("recipe_crafts_one_clear_pane", ItemTests::recipeCraftsOneClearPane, 20);
        index.test("clear_pane_stacks_after_use", ItemTests::clearPaneStacksAfterUse, 20);
        index.test("texts_match_the_language_file", ItemTests::textsMatchTheLanguageFile, 20);
        for (GlassClimate climate : GlassClimate.values()) {
            String name = climate.getSerializedName();
            index.test("breaking_keeps_climate_" + name, helper -> breakingKeepsClimate(helper, climate), 20);
            index.test("placing_restores_climate_" + name, helper -> placingRestoresClimate(helper, climate), 20);
            index.test("tooltip_lines_" + name, helper -> tooltipLines(helper, climate), 20);
        }
    }

    private static void recipeCraftsOneClearPane(GameTestHelper helper) {
        ItemStack crafted = craft(helper);
        helper.assertTrue(crafted.is(ModContent.DAWNGLASS_ITEM.get()), "the recipe should give a dawnglass");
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
        helper.assertTrue(ItemStack.isSameItemSameComponents(dropped, DawnglassItem.of(GlassClimate.CLEAR)),
                "a used clear pane should stack with one from the creative menu");
        helper.succeed();
    }

    private static void placingRestoresClimate(GameTestHelper helper, GlassClimate climate) {
        ItemStack dropped = breakPane(helper, climate);
        helper.assertTrue(ItemStack.isSameItemSameComponents(dropped, DawnglassItem.of(climate)),
                "a dropped pane should stack with one from the creative menu");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        helper.placeAt(player, dropped, FLOOR, Direction.UP);
        helper.assertBlockPresent(ModContent.DAWNGLASS.get(), PANE);
        helper.assertBlockProperty(PANE, DawnglassBlock.CLIMATE, climate);
        helper.succeed();
    }

    private static void tooltipLines(GameTestHelper helper, GlassClimate climate) {
        List<String> expected = switch (climate) {
            case CLEAR -> List.of("clear.hint", "clear.signs");
            case COLD -> List.of("cold.hint", "reach", "use", "cold.frogs");
            case WET -> List.of("wet.hint", "reach", "use");
            case DRY -> List.of("dry.hint", "reach", "use", "dry.frogs");
        };
        helper.assertValueEqual(tooltipKeys(helper, climate), expected.stream().map(key -> TEXT + "." + key).toList(), "tooltip lines");
        helper.succeed();
    }

    /** A missing text would show its raw key to the player, and one nothing asks for is a leftover. */
    private static void textsMatchTheLanguageFile(GameTestHelper helper) {
        Set<String> asked = new TreeSet<>();
        for (GlassClimate climate : GlassClimate.values()) {
            ItemStack stack = DawnglassItem.of(climate);
            asked.add(key(stack.getItem().getName(stack)));
            asked.addAll(tooltipKeys(helper, climate));
        }
        Map<String, String> texts = englishTexts();
        helper.assertValueEqual(new TreeSet<>(texts.keySet()), asked, "keys in en_us.json");
        texts.forEach((key, text) -> helper.assertFalse(text.isBlank(), key + " should have a text"));
        helper.succeed();
    }

    /** The keys of our own lines, in order, from the tooltip a player sees. */
    private static List<String> tooltipKeys(GameTestHelper helper, GlassClimate climate) {
        return DawnglassItem.of(climate).getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL).stream()
                .map(ItemTests::key)
                .filter(key -> key.startsWith(TEXT + "."))
                .toList();
    }

    /** The translation key of this text, or nothing for any other kind. The name on top of a tooltip is wrapped, so it has none. */
    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }

    private static Map<String, String> englishTexts() {
        Map<String, String> texts = new HashMap<>();
        try (InputStream file = Dawnglass.class.getResourceAsStream("/assets/dawnglass/lang/en_us.json")) {
            Language.loadFromJson(file, texts::put);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return texts;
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
        helper.setBlock(PANE, ModContent.DAWNGLASS.get().defaultBlockState().setValue(DawnglassBlock.CLIMATE, climate));
        helper.getLevel().destroyBlock(helper.absolutePos(PANE), true);
        List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertValueEqual(drops.size(), 1, "stacks dropped");
        ItemStack stack = drops.getFirst().getItem().copy();
        drops.getFirst().discard();
        helper.assertTrue(stack.is(ModContent.DAWNGLASS_ITEM.get()), "a dawnglass should drop itself");
        helper.assertValueEqual(stack.getCount(), 1, "panes dropped");
        return stack;
    }

    /** A clear pane must have no block state at all, not one that says clear. */
    private static void assertClimate(GameTestHelper helper, ItemStack stack, GlassClimate climate) {
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        if (climate == GlassClimate.CLEAR) {
            helper.assertTrue(state == null, "a clear pane should carry no block state");
        } else {
            helper.assertTrue(state != null && state.get(DawnglassBlock.CLIMATE) == climate,
                    "the dropped pane should be " + climate.getSerializedName());
        }
    }
}
