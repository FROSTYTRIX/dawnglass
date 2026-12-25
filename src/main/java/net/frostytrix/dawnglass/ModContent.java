package net.frostytrix.dawnglass;

import java.util.function.Supplier;

import net.frostytrix.dawnglass.block.CasementBlock;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.DawnglassItem;
import net.frostytrix.dawnglass.crafting.CasementApartRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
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
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Dawnglass.MOD_ID);

    public static final DeferredBlock<DawnglassBlock> DAWNGLASS = BLOCKS.registerBlock("dawnglass",
            DawnglassBlock::new, ModContent::glass);

    public static final DeferredBlock<CasementBlock> CASEMENT = BLOCKS.registerBlock("casement",
            CasementBlock::new, ModContent::glass);

    public static final DeferredItem<DawnglassItem> DAWNGLASS_ITEM = ITEMS.registerItem("dawnglass",
            properties -> new DawnglassItem(DAWNGLASS.get(), properties.useBlockDescriptionPrefix()));

    public static final DeferredItem<DawnglassItem> CASEMENT_ITEM = ITEMS.registerItem("casement",
            // Taking one apart in the crafting grid leaves its trapdoor there.
            properties -> new DawnglassItem(CASEMENT.get(), properties.useBlockDescriptionPrefix()
                    .craftRemainder(Items.COPPER_TRAPDOOR.weathering().unaffected())));

    public static final Supplier<BlockEntityType<DawnglassBlockEntity>> DAWNGLASS_ENTITY =
            BLOCK_ENTITIES.register("dawnglass",
                    () -> new BlockEntityType<>(DawnglassBlockEntity::new, DAWNGLASS.get(), CASEMENT.get()));

    private ModContent() {
    }

    private static BlockBehaviour.Properties glass(BlockBehaviour.Properties properties) {
        return properties.strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                .isValidSpawn((state, level, pos, type) -> false);
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        RECIPE_SERIALIZERS.register("casement_apart", () -> CasementApartRecipe.SERIALIZER);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(ModContent::fillCreativeTabs);
    }

    private static void fillCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (GlassClimate climate : GlassClimate.values()) {
                event.accept(DawnglassItem.of(climate));
            }
            for (GlassClimate climate : GlassClimate.values()) {
                event.accept(DawnglassItem.of(CASEMENT_ITEM.get(), climate));
            }
        }
    }
}
