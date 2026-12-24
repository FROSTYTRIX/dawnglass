package net.frostytrix.dawnglass;

import java.util.function.Supplier;

import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.DawnglassItem;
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
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Dawnglass.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Dawnglass.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Dawnglass.MOD_ID);

    public static final DeferredBlock<DawnglassBlock> DAWNGLASS = BLOCKS.registerBlock("dawnglass",
            DawnglassBlock::new,
            properties -> properties.strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));

    public static final DeferredItem<DawnglassItem> DAWNGLASS_ITEM = ITEMS.registerItem("dawnglass",
            properties -> new DawnglassItem(DAWNGLASS.get(), properties.useBlockDescriptionPrefix()));

    public static final Supplier<BlockEntityType<DawnglassBlockEntity>> DAWNGLASS_ENTITY =
            BLOCK_ENTITIES.register("dawnglass",
                    () -> new BlockEntityType<>(DawnglassBlockEntity::new, DAWNGLASS.get()));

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
                event.accept(DawnglassItem.of(climate));
            }
        }
    }
}
