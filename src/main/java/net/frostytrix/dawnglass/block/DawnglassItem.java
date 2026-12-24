package net.frostytrix.dawnglass.block;

import java.util.List;
import java.util.function.Consumer;

import net.frostytrix.dawnglass.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

public class DawnglassItem extends BlockItem {
    /** Every glass block shares the pane's tooltip. */
    private static final String TEXTS = "block.dawnglass.dawnglass.";

    public DawnglassItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** A pane holding this climate. A clear one carries no component, so it stacks with freshly crafted panes. */
    public static ItemStack of(GlassClimate climate) {
        return of(ModContent.DAWNGLASS_ITEM.get(), climate);
    }

    public static ItemStack of(ItemLike item, GlassClimate climate) {
        ItemStack stack = new ItemStack(item);
        if (climate != GlassClimate.CLEAR) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(DawnglassBlock.CLIMATE, climate));
        }
        return stack;
    }

    /** The climate this stack holds. Clear when it has no component, or one that makes no sense. */
    public static GlassClimate climateOf(ItemStack stack) {
        GlassClimate climate = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(DawnglassBlock.CLIMATE);
        return climate == null ? GlassClimate.CLEAR : climate;
    }

    @Override
    public Component getName(ItemStack stack) {
        GlassClimate climate = climateOf(stack);
        return climate == GlassClimate.CLEAR
                ? super.getName(stack)
                : Component.translatable(getDescriptionId() + "." + climate.getSerializedName());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines,
            TooltipFlag flag) {
        GlassClimate climate = climateOf(stack);
        boolean casement = getBlock() instanceof CasementBlock;
        lines.accept(line(climate.getSerializedName() + ".hint"));
        if (casement) {
            lines.accept(gray(getDescriptionId() + ".opens"));
        }
        if (!flag.hasShiftDown()) {
            lines.accept(line("shift"));
            return;
        }
        for (String key : more(climate)) {
            lines.accept(line(key));
        }
        // How to place and trim is only on the clear pane, which everyone holds first.
        if (climate == GlassClimate.CLEAR) {
            lines.accept(line("ceiling"));
            if (!casement) {
                lines.accept(line("floor"));
                lines.accept(line("trim"));
            }
        }
    }

    private static List<String> more(GlassClimate climate) {
        return switch (climate) {
            case CLEAR -> List.of("clear.places", "clear.signs", "clear.wind", "clear.spawner");
            case COLD -> List.of("reach", "cold.light", "cold.mix", "cold.pressed", "cold.frogs", "cold.spawner");
            case WET -> List.of("reach", "wet.mix", "wet.pressed", "wet.spawner");
            case DRY -> List.of("reach", "dry.mix", "dry.pressed", "dry.frogs", "dry.spawner");
            case KILNED -> List.of("kilned.touch", "kilned.blocks", "reach");
            case SALTED -> List.of("reach", "salted.wax", "salted.breathe");
            case HUSHED -> List.of("hushed.except");
            case STILLED -> List.of("reach");
        };
    }

    private static Component line(String key) {
        return gray(TEXTS + key);
    }

    private static Component gray(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }
}
