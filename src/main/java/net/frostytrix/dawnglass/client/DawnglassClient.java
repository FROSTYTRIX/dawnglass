package net.frostytrix.dawnglass.client;

import net.frostytrix.dawnglass.Dawnglass;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;

/** The part of the mod that only exists in the game itself, never on a dedicated server. */
@Mod(value = Dawnglass.MOD_ID, dist = Dist.CLIENT)
public final class DawnglassClient {
    public DawnglassClient(IEventBus modBus) {
        modBus.addListener(RegisterBlockStateModels.class,
                event -> event.registerModel(Dawnglass.id("trimmed"), TrimmedModel.Unbaked.MAP_CODEC));
    }
}
