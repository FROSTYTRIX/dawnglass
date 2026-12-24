package net.frostytrix.weatherglass;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Weatherglass.MOD_ID)
public final class Weatherglass {
    public static final String MOD_ID = "weatherglass";

    public Weatherglass(IEventBus modBus) {
        ModContent.register(modBus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
