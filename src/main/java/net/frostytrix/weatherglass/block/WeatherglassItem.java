package net.frostytrix.weatherglass.block;

import net.frostytrix.weatherglass.ModContent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class WeatherglassItem extends BlockItem {
    public WeatherglassItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** A pane holding this climate. A clear one carries no component, so it stacks with freshly crafted panes. */
    public static ItemStack of(GlassClimate climate) {
        return new ItemStack(ModContent.WEATHERGLASS_ITEM.get());
    }
}
