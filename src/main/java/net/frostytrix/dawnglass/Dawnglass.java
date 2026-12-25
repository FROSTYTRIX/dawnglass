package net.frostytrix.dawnglass;

import net.frostytrix.dawnglass.world.CauldronBuckets;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(Dawnglass.MOD_ID)
public final class Dawnglass {
    public static final String MOD_ID = "dawnglass";

    public Dawnglass(IEventBus modBus) {
        ModContent.register(modBus);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(CauldronBuckets::register));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
