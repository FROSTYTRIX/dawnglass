package net.frostytrix.dawnglass.client;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.core.Reach;
import net.frostytrix.dawnglass.world.HushGlass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Blocks, animals and villagers in reach of a hushed pane make no sound, except when there is danger. */
@EventBusSubscriber(modid = Dawnglass.MOD_ID, value = Dist.CLIENT)
public final class HushedSound {
    /** What the panes of each chunk reach. Worked out once a tick, however many sounds play, and only near a sound. */
    private static final Map<Long, Set<BlockPos>> QUIET_BY_CHUNK = new HashMap<>();

    /** Explosions and warnings that vanilla files under blocks or animals. What monsters say is never hushed anyway. */
    private static final Set<Identifier> DANGERS = dangers();

    private HushedSound() {
    }

    private static Set<Identifier> dangers() {
        Stream<SoundEvent> growls = SoundEvents.WOLF_SOUNDS.values().stream()
                .flatMap(wolf -> Stream.of(wolf.adultSounds(), wolf.babySounds()))
                .map(sounds -> sounds.growlSound().value());
        // Every explosion in vanilla makes one of these, whatever blew up.
        Stream<SoundEvent> explosions = Stream.of(SoundEvents.GENERIC_EXPLODE, SoundEvents.WIND_CHARGE_BURST,
                SoundEvents.BREEZE_WIND_CHARGE_BURST).map(Holder::value);
        Stream<SoundEvent> warnings = Stream.of(SoundEvents.TNT_PRIMED, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundEvents.RAID_HORN.value(),
                SoundEvents.TRIAL_SPAWNER_ABOUT_TO_SPAWN_ITEM, SoundEvents.POLAR_BEAR_WARNING, SoundEvents.GOAT_PREPARE_RAM,
                SoundEvents.GOAT_SCREAMING_PREPARE_RAM);
        return Stream.of(growls, explosions, warnings).flatMap(sounds -> sounds).map(SoundEvent::location).collect(Collectors.toUnmodifiableSet());
    }

    @SubscribeEvent
    static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        ClientLevel level = Minecraft.getInstance().level;
        if (sound != null && level != null && canBeHushed(sound)
                && isQuiet(level, BlockPos.containing(sound.getX(), sound.getY(), sound.getZ()))) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        QUIET_BY_CHUNK.clear();
    }

    private static boolean canBeHushed(SoundInstance sound) {
        boolean fromSource = sound.getSource() == SoundSource.BLOCKS || sound.getSource() == SoundSource.NEUTRAL;
        // A looping sound follows its minecart or bee and starts only once, so it would stay silent far from the pane.
        return fromSource && !sound.isRelative() && !sound.isLooping() && !DANGERS.contains(sound.getIdentifier());
    }

    private static boolean isQuiet(ClientLevel level, BlockPos pos) {
        int lastX = SectionPos.blockToSectionCoord(pos.getX() + Reach.SIZE);
        int lastZ = SectionPos.blockToSectionCoord(pos.getZ() + Reach.SIZE);
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - Reach.SIZE); x <= lastX; x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - Reach.SIZE); z <= lastZ; z++) {
                if (quietBlocks(level, x, z).contains(pos)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Set<BlockPos> quietBlocks(ClientLevel level, int chunkX, int chunkZ) {
        return QUIET_BY_CHUNK.computeIfAbsent(ChunkPos.pack(chunkX, chunkZ), key -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            return chunk == null ? Set.of() : HushGlass.quietBlocks(chunk);
        });
    }
}
