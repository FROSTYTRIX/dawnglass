package net.frostytrix.dawnglass.block;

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

    static ItemStack of(ItemLike item, GlassClimate climate) {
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
        String name = climate.getSerializedName();
        lines.accept(line(name + ".hint"));
        if (climate == GlassClimate.CLEAR) {
            lines.accept(line("clear.signs"));
            lines.accept(line("clear.several"));
        } else if (climate != GlassClimate.HUSHED) {
            lines.accept(line("reach"));
        }

        if (!flag.hasShiftDown()) {
            lines.accept(line("shift"));
            return;
        }
        lines.accept(line(name + ".more"));
        if (climate == GlassClimate.COLD || climate == GlassClimate.WET || climate == GlassClimate.DRY) {
            lines.accept(line(name + ".pressed"));
            if (climate != GlassClimate.WET) {
                lines.accept(line(name + ".frogs"));
            }
            lines.accept(line("spawner"));
        }
        if (climate == GlassClimate.CLEAR || climate == GlassClimate.HUSHED) {
            return;
        }
        lines.accept(line("flat"));
        // A stilled pane changes nothing, so it gives no signal, and more of them do no more.
        if (climate != GlassClimate.STILLED) {
            lines.accept(line("signal"));
            lines.accept(line("side_by_side"));
        }
    }

    private static Component line(String key) {
        return Component.translatable(TEXTS + key).withStyle(ChatFormatting.GRAY);
    }
}
