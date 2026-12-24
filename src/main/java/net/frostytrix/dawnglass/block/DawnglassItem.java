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
        String name = climate.getSerializedName();
        lines.accept(line(name + ".hint"));
        boolean casement = getBlock() instanceof CasementBlock;
        if (casement) {
            lines.accept(gray(getDescriptionId() + ".opens"));
        }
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
            lines.accept(line(name + ".spawner"));
        }
        if (climate == GlassClimate.CLEAR) {
            lines.accept(line(name + ".spawner"));
            lines.accept(line("clear.wind"));
            if (!casement) {
                lines.accept(line("trim"));
            }
            return;
        }
        if (climate != GlassClimate.HUSHED) {
            lines.accept(line("flat"));
        }
        if (!casement) {
            if (climate != GlassClimate.HUSHED) {
                lines.accept(line("floor"));
            }
            lines.accept(line("trim"));
        }
        // Hushed and stilled panes change nothing, so they give no signal, and more of them do no more.
        if (climate != GlassClimate.HUSHED && climate != GlassClimate.STILLED) {
            lines.accept(line("signal"));
            // Not said of kilned panes: several bake faster, but a furnace gains nothing.
            if (climate != GlassClimate.KILNED) {
                lines.accept(line("side_by_side"));
            }
        }
    }

    private static Component line(String key) {
        return gray(TEXTS + key);
    }

    private static Component gray(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }
}
