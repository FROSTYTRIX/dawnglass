package net.frostytrix.weatherglass;

import java.util.function.Supplier;

import net.frostytrix.weatherglass.block.GlassClimate;
import net.frostytrix.weatherglass.block.WeatherglassBlock;
import net.frostytrix.weatherglass.block.WeatherglassBlockEntity;
import net.frostytrix.weatherglass.block.WeatherglassItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Weatherglass.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Weatherglass.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Weatherglass.MOD_ID);

    public static final DeferredBlock<WeatherglassBlock> WEATHERGLASS = BLOCKS.registerBlock("weatherglass",
            WeatherglassBlock::new,
            properties -> properties.strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));

    public static final DeferredItem<WeatherglassItem> WEATHERGLASS_ITEM = ITEMS.registerItem("weatherglass",
            properties -> new WeatherglassItem(WEATHERGLASS.get(), properties.useBlockDescriptionPrefix()));

    public static final Supplier<BlockEntityType<WeatherglassBlockEntity>> WEATHERGLASS_ENTITY =
            BLOCK_ENTITIES.register("weatherglass",
                    () -> new BlockEntityType<>(WeatherglassBlockEntity::new, WEATHERGLASS.get()));

    private ModContent() {
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(ModContent::fillCreativeTabs);
    }

    private static void fillCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (GlassClimate climate : GlassClimate.values()) {
                event.accept(WeatherglassItem.of(climate));
            }
        }
    }
}
