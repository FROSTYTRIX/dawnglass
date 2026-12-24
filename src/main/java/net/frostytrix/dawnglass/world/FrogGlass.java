package net.frostytrix.dawnglass.world;

import java.util.Map;
import java.util.WeakHashMap;

import net.frostytrix.dawnglass.Dawnglass;
import net.frostytrix.dawnglass.core.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.FrogVariant;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import org.jspecify.annotations.Nullable;

/**
 * A tadpole that grows up where a cold or a dry pane reaches becomes that climate's frog.
 *
 * <p>Vanilla picks the variant from the biome after the conversion event and before the frog joins the level. So the
 * first event only notes the frog, and the second one gives it its variant.
 */
@EventBusSubscriber(modid = Dawnglass.MOD_ID)
public final class FrogGlass {
    /** Frogs between the two events. Weak, so one that never joins is forgotten. Only used on the server thread. */
    private static final Map<Frog, ResourceKey<FrogVariant>> GROWING_UP = new WeakHashMap<>();

    private FrogGlass() {
    }

    @SubscribeEvent
    static void onConversion(LivingConversionEvent.Post event) {
        if (event.getEntity() instanceof Tadpole tadpole
                && event.getOutcome() instanceof Frog frog
                && tadpole.level() instanceof ServerLevel level) {
            ResourceKey<FrogVariant> variant = variantAt(level, tadpole.blockPosition());
            if (variant != null) {
                GROWING_UP.put(frog, variant);
            }
        }
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        // The client's frogs join on another thread and can share an id, which is all that tells two entities apart.
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Frog frog) {
            ResourceKey<FrogVariant> variant = GROWING_UP.remove(frog);
            if (variant != null) {
                level.registryAccess().lookupOrThrow(Registries.FROG_VARIANT).get(variant)
                        .ifPresent(holder -> frog.setComponent(DataComponents.FROG_VARIANT, holder));
            }
        }
    }

    /** Null when the biome decides: no cold or dry pane reaches here, or both do. */
    private static @Nullable ResourceKey<FrogVariant> variantAt(ServerLevel level, BlockPos pos) {
        boolean cold = ClimateEffects.reaches(level, pos, Climate.COLD);
        boolean dry = ClimateEffects.reaches(level, pos, Climate.DRY);
        if (cold == dry) {
            return null;
        }
        return cold ? FrogVariants.COLD : FrogVariants.WARM;
    }
}
