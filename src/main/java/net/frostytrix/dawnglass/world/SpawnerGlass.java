package net.frostytrix.dawnglass.world;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.mojang.logging.LogUtils;
import net.frostytrix.dawnglass.core.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** A pane pressed on a spawner of skeletons or zombies gives it the mob of its climate. A clear one gives the plain mob back. */
public final class SpawnerGlass {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<EntityType<?>> SKELETONS =
            List.of(EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.PARCHED);
    private static final List<EntityType<?>> ZOMBIES = List.of(EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED);
    // As vanilla saves them.
    private static final String NEXT = "SpawnData";
    private static final String LATER = "SpawnPotentials";

    private SpawnerGlass() {
    }

    /** Whether the spawner right in front of the pane changed. Only for marked panes: the caller checks. */
    public static boolean press(ServerLevel level, BlockPos pane, Direction front, Climate climate) {
        BlockPos pos = pane.relative(front);
        BlockState state = ClimateEffects.stateAt(level, pos);
        if (state == null || !state.is(Blocks.SPAWNER) || !(level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner)) {
            return false;
        }

        CompoundTag saved = spawner.saveCustomOnly(level.registryAccess());
        EntityType<?> before = onlyMob(saved);
        EntityType<?> after = before == null ? null : mobOf(before, climate);
        if (after == null || after == before) {
            return false;
        }

        // Vanilla's setEntityId only changes the next spawn: the list for the ones after it could still hold the old mob.
        // Without a list, as in vanilla's dungeons, every spawn is the next one again.
        SpawnData data = new SpawnData();
        data.getEntityToSpawn().putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(after).toString());
        saved.store(NEXT, SpawnData.CODEC, data);
        saved.store(LATER, SpawnData.LIST_CODEC, WeightedList.of());
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(spawner.problemPath(), LOGGER)) {
            spawner.loadCustomOnly(TagValueInput.create(problems, level.registryAccess(), saved));
        }
        spawner.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        level.levelEvent(LevelEvent.PARTICLES_MOBBLOCK_SPAWN, pos, 0);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
        return true;
    }

    /** The mob of a plain spawner. Null if it has several, or rules, equipment or data that a change would lose. */
    private static @Nullable EntityType<?> onlyMob(CompoundTag saved) {
        Stream<SpawnData> next = saved.read(NEXT, SpawnData.CODEC).stream();
        Stream<SpawnData> later = saved.read(LATER, SpawnData.LIST_CODEC).stream()
                .flatMap(list -> list.unwrap().stream())
                .map(Weighted::value);
        List<SpawnData> all = Stream.concat(next, later).distinct().toList();
        if (all.size() != 1) {
            return null;
        }
        SpawnData data = all.getFirst();
        boolean plain = data.getEntityToSpawn().size() == 1
                && data.getCustomSpawnRules().isEmpty()
                && data.getEquipment().isEmpty();
        Optional<EntityType<?>> mob = data.getEntityToSpawn().read("id", BuiltInRegistries.ENTITY_TYPE.byNameCodec());
        return plain ? mob.orElse(null) : null;
    }

    private static @Nullable EntityType<?> mobOf(EntityType<?> before, Climate climate) {
        if (SKELETONS.contains(before)) {
            return switch (climate) {
                case CLEAR -> EntityTypes.SKELETON;
                case COLD -> EntityTypes.STRAY;
                case WET -> EntityTypes.BOGGED;
                case DRY -> EntityTypes.PARCHED;
                default -> null;
            };
        }
        if (ZOMBIES.contains(before)) {
            return switch (climate) {
                case CLEAR -> EntityTypes.ZOMBIE;
                case WET -> EntityTypes.DROWNED;
                case DRY -> EntityTypes.HUSK;
                default -> null;
            };
        }
        return null;
    }
}
