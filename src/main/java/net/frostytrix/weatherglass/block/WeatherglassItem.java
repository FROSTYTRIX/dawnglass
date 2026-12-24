package net.frostytrix.weatherglass.block;

import java.util.function.Consumer;

import net.frostytrix.weatherglass.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public class WeatherglassItem extends BlockItem {
    public WeatherglassItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** A pane holding this climate. A clear one carries no component, so it stacks with freshly crafted panes. */
    public static ItemStack of(GlassClimate climate) {
        ItemStack stack = new ItemStack(ModContent.WEATHERGLASS_ITEM.get());
        if (climate != GlassClimate.CLEAR) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(WeatherglassBlock.CLIMATE, climate));
        }
        return stack;
    }

    /** The climate this stack holds. Clear when it has no component, or one that makes no sense. */
    public static GlassClimate climateOf(ItemStack stack) {
        GlassClimate climate = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(WeatherglassBlock.CLIMATE);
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
        String key = getDescriptionId() + "." + climateOf(stack).getSerializedName() + ".hint";
        lines.accept(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
