package net.frostytrix.dawnglass.client;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.dawnglass.block.DawnglassBlock;
import net.frostytrix.dawnglass.core.Cell;
import net.frostytrix.dawnglass.core.Frame;
import net.frostytrix.dawnglass.core.Side;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;

/**
 * A trimmed pane: its sheet of glass, and the parts of the frame that no trimmed neighbour takes away. The neighbours are
 * read when the pane is drawn. The game redraws everything within one block of a change, corners included, so nothing here
 * has to ask for it.
 */
final class TrimmedModel implements DynamicBlockStateModel {
    private final BlockStateModelPart glass;
    private final Map<Frame, BlockStateModelPart> frame;
    @BakedQuad.MaterialFlags
    private final int materialFlags;

    private TrimmedModel(BlockStateModelPart glass, Map<Frame, BlockStateModelPart> frame) {
        this.glass = glass;
        this.frame = frame;
        int flags = glass.materialFlags();
        for (BlockStateModelPart part : frame.values()) {
            flags |= part.materialFlags();
        }
        this.materialFlags = flags;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        parts.add(glass);
        for (Frame part : shown(level, pos, state)) {
            parts.add(frame.get(part));
        }
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return new GeometryKey(this, shown(level, pos, state));
    }

    private record GeometryKey(TrimmedModel model, Set<Frame> shown) {
    }

    /** The whole frame when the game draws the model without saying which pane it is. */
    private static Set<Frame> shown(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (!isTrimmed(state)) {
            return Set.of(Frame.values());
        }
        Direction facing = state.getValue(DawnglassBlock.FACING);
        return Frame.shown(side(facing), cell -> joins(level.getBlockState(at(pos, cell)), facing));
    }

    private static boolean joins(BlockState neighbour, Direction facing) {
        return isTrimmed(neighbour) && neighbour.getValue(DawnglassBlock.FACING) == facing;
    }

    private static boolean isTrimmed(BlockState state) {
        return state.getBlock() instanceof DawnglassBlock && state.getValueOrElse(DawnglassBlock.TRIMMED, false);
    }

    private static BlockPos at(BlockPos pos, Cell cell) {
        return pos.offset(cell.x(), cell.y(), cell.z());
    }

    private static Side side(Direction direction) {
        return Side.valueOf(direction.name());
    }

    @Override
    @Deprecated
    public Material.Baked particleMaterial() {
        return glass.particleMaterial();
    }

    @Override
    @Deprecated
    @BakedQuad.MaterialFlags
    public int materialFlags() {
        return materialFlags;
    }

    /**
     * In a block state file: {@code "type": "dawnglass:trimmed"}, the model of the sheet as {@code glass}, the folder with
     * one model for each part of the frame as {@code frame}, and the usual {@code x} and {@code y}.
     */
    record Unbaked(Identifier glass, Identifier frame, Variant.SimpleModelState turned) implements CustomUnbakedBlockStateModel {
        static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("glass").forGetter(Unbaked::glass),
                Identifier.CODEC.fieldOf("frame").forGetter(Unbaked::frame),
                Variant.SimpleModelState.MAP_CODEC.forGetter(Unbaked::turned)).apply(instance, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            Map<Frame, BlockStateModelPart> parts = new EnumMap<>(Frame.class);
            for (Frame part : Frame.values()) {
                parts.put(part, variant(part).bake(baker));
            }
            return new TrimmedModel(new Variant(glass, turned).bake(baker), parts);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(glass);
            for (Frame part : Frame.values()) {
                variant(part).resolveDependencies(resolver);
            }
        }

        private Variant variant(Frame part) {
            return new Variant(frame.withSuffix("/" + part.name().toLowerCase(Locale.ROOT)), turned);
        }

        @Override
        public MapCodec<Unbaked> codec() {
            return MAP_CODEC;
        }
    }
}
