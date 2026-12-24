package net.frostytrix.dawnglass.world;

import java.util.LinkedHashMap;
import java.util.Map;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.block.DawnglassBlockEntity;
import net.frostytrix.dawnglass.block.GlassClimate;
import net.frostytrix.dawnglass.core.Rings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Finds the nearest place with a climate for clear panes that learned nothing. All panes on the server share a few points a
 * tick, first come, first served. The world is never loaded or generated for it. Only used on the server thread.
 */
@EventBusSubscriber(modid = Dawnglass.MOD_ID)
public final class MorningWind {
    public static final int POINTS_PER_TICK = 64;

    /** Whether the weather at these block coordinates gives a climate. */
    @FunctionalInterface
    public interface Weather {
        boolean givesClimate(int x, int z);
    }

    private record Pane(ServerLevel level, BlockPos pos) {
    }

    private static final class Search {
        private final Weather weather;
        /** The next point to look at. Point 0 is the pane itself, which has just learned nothing. */
        private int next = 1;

        private Search(Weather weather) {
            this.weather = weather;
        }
    }

    private static final Map<Pane, Search> SEARCHES = new LinkedHashMap<>();

    private MorningWind() {
    }

    /** The pane hears about it through {@link DawnglassBlockEntity#windFound}. */
    public static void seek(ServerLevel level, BlockPos pane) {
        seek(level, pane, weatherOf(level));
    }

    /** The same search over other weather. Tests use it, as their world is desert all over. */
    public static void seek(ServerLevel level, BlockPos pane, Weather weather) {
        SEARCHES.put(new Pane(level, pane.immutable()), new Search(weather));
    }

    public static void forget(ServerLevel level, BlockPos pane) {
        SEARCHES.remove(new Pane(level, pane));
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        int left = POINTS_PER_TICK;
        while (left > 0 && !SEARCHES.isEmpty()) {
            Map.Entry<Pane, Search> oldest = SEARCHES.entrySet().iterator().next();
            Pane pane = oldest.getKey();
            Search search = oldest.getValue();
            Rings.Offset found = null;
            while (left > 0 && found == null && search.next < Rings.COUNT) {
                Rings.Offset offset = Rings.at(search.next);
                search.next++;
                left--;
                if (search.weather.givesClimate(pane.pos.getX() + offset.x(), pane.pos.getZ() + offset.z())) {
                    found = offset;
                }
            }
            if (found != null || search.next == Rings.COUNT) {
                SEARCHES.remove(pane);
                tell(pane, found);
            }
        }
    }

    @SubscribeEvent
    static void onLevelUnload(LevelEvent.Unload event) {
        SEARCHES.keySet().removeIf(pane -> pane.level == event.getLevel());
    }

    private static void tell(Pane pane, Rings.@Nullable Offset found) {
        if (pane.level.isLoaded(pane.pos) && pane.level.getBlockEntity(pane.pos) instanceof DawnglassBlockEntity entity) {
            entity.windFound(found);
        }
    }

    /**
     * Asks the world generator, which needs no chunk. It looks from the top of the world, where no cave gets in the way of
     * what lies under open sky. Snow is judged at sea level, because the height of the ground there isn't known.
     */
    private static Weather weatherOf(ServerLevel level) {
        int y = level.getMaxY();
        int seaLevel = level.getSeaLevel();
        WorldBorder border = level.getWorldBorder();
        return (x, z) -> {
            if (!border.isWithinBounds(x, z)) {
                return false;
            }
            Biome biome = level.getUncachedNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)).value();
            return DawnglassBlockEntity.climateOfWeather(biome, new BlockPos(x, seaLevel, z), seaLevel) != GlassClimate.CLEAR;
        };
    }
}
