package net.frostytrix.dawnglass;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Dawnglass.MOD_ID)
public final class Dawnglass {
    public static final String MOD_ID = "dawnglass";

    public Dawnglass(IEventBus modBus) {
        ModContent.register(modBus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
