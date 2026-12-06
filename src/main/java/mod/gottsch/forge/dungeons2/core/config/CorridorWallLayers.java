/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * Dungeons2 is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Dungeons2 is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Dungeons2.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.dungeons2.core.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mod.gottsch.forge.dungeons2.core.config.WallPatternEntry.CourseMix;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * A corridor wall's material as a stack of layers, bottom up, with soft boundaries between them
 * &mdash; the corridor's answer to the mud band's {@code dungeons2:gradient} room pattern.
 *
 * <h2>Why not the gradient itself</h2>
 * <p>{@code gradient} is a ROOM wall pattern, and a corridor wall reads only {@code courses}. It also
 * mixes exactly two blocks. Catacombs wants three: femurs at the foot of the wall, skulls through
 * the middle, bare tufa above, with no line you could point at between them.</p>
 *
 * <h2>Rows</h2>
 * <p>Layers stack from the lowest <em>visible</em> row up, the same row {@code bottom}/0 names for a
 * course (a corridor wall's floor-level row and ceiling-level row can never be seen; see
 * {@code BasicCorridorGenerator#courses}). Each layer covers {@code rows} rows. The LAST layer may
 * omit {@code rows} and then fills the rest of the visible wall, so one authoring fits every corridor
 * height. Rows a layer never reaches keep the corridor's own wall block.</p>
 *
 * <h2>Blend</h2>
 * <p>On a layer's top row a cell takes the next layer's block with chance {@code blend}, and on its
 * bottom row the previous layer's. So a boundary moves column by column instead of running level.
 * At most 0.5, so a one-row layer, which is both a top and a bottom row, still keeps most of its own
 * block.</p>
 *
 * <p>Each layer also takes an optional {@link CourseMix} list, the course feature, for odd blocks
 * scattered through it. Courses are drawn OVER the layers, so a style may carry both.</p>
 *
 * @author Mark Gottschling on 11/04/2026
 */
public record CorridorWallLayers(List<Layer> layers, double blend) {

    /** The most a boundary may blend: past half, a one-row layer would lose to its neighbours. */
    public static final double MAX_BLEND = 0.5;

    /**
     * One layer.
     *
     * @param rows how many visible rows it covers; empty only on the last layer, meaning "the rest"
     */
    public record Layer(String block, Optional<Integer> rows, List<CourseMix> mix) {

        public static final Codec<Layer> CODEC = Codecs.closed(RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codecs.BLOCK_ID_OR_ROLE.fieldOf("block").forGetter(Layer::block),
                Codecs.strictOptionalFieldOf(Codec.intRange(1, CorridorConfig.MAX_HEIGHT), "rows")
                        .forGetter(Layer::rows),
                Codecs.strictOptionalFieldOf(CourseMix.LIST_CODEC, "mix", List.of())
                        .forGetter(Layer::mix)
        ).apply(instance, Layer::new)));

        Layer withRoles(UnaryOperator<String> resolver) {
            return new Layer(Codecs.resolveRole(block, resolver), rows, mix.stream()
                    .map(m -> new CourseMix(Codecs.resolveRole(m.block(), resolver), m.probability()))
                    .toList());
        }
    }

    /** The same schema embedded flat, for the room {@code dungeons2:layers} wall pattern's config. */
    public static final com.mojang.serialization.MapCodec<CorridorWallLayers> MAP_CODEC = Codecs.closedMap(RecordCodecBuilder.<CorridorWallLayers>mapCodec(instance -> instance.group(
            Layer.CODEC.listOf().fieldOf("layers").forGetter(CorridorWallLayers::layers),
            Codecs.strictOptionalFieldOf(Codec.doubleRange(0.0, MAX_BLEND), "blend", 0.0)
                    .forGetter(CorridorWallLayers::blend)
    ).apply(instance, CorridorWallLayers::new))).flatXmap(CorridorWallLayers::validate, CorridorWallLayers::validate);

    public static final Codec<CorridorWallLayers> CODEC = MAP_CODEC.codec();

    private static DataResult<CorridorWallLayers> validate(CorridorWallLayers walls) {
        if (walls.layers.isEmpty()) {
            return DataResult.error(() -> "wall_layers: 'layers' must name at least one layer");
        }
        for (int i = 0; i < walls.layers.size() - 1; i++) {
            if (walls.layers.get(i).rows().isEmpty()) {
                final int index = i;
                return DataResult.error(() -> "wall_layers: layer " + index + " ("
                        + walls.layers.get(index).block() + ") has no 'rows' -- only the last layer may "
                        + "omit it, to fill the rest of the wall");
            }
        }
        return DataResult.success(walls);
    }

    /** These layers with every block id's role resolved. */
    public CorridorWallLayers withRoles(UnaryOperator<String> resolver) {
        List<Layer> resolved = layers.stream().map(layer -> layer.withRoles(resolver)).toList();
        return resolved.equals(layers) ? this : new CorridorWallLayers(resolved, blend);
    }

    /**
     * Which layer owns a visible row, or -1 for none.
     *
     * @param row     1 is the lowest visible row, as for a course
     * @param visible how many visible rows this corridor's wall has ({@code height - 2})
     */
    public int layerAt(int row, int visible) {
        if (row < 1 || row > visible) {
            return -1;
        }
        for (int i = 0; i < layers.size(); i++) {
            if (row <= lastRow(i, visible)) {
                return i;
            }
        }
        return -1;
    }

    /** The first visible row of layer {@code index}. */
    public int firstRow(int index) {
        int bottom = 1;
        for (int i = 0; i < index; i++) {
            bottom += layers.get(i).rows().orElse(0);
        }
        return bottom;
    }

    /** The last visible row of layer {@code index}, given {@code visible} rows in all. */
    public int lastRow(int index, int visible) {
        return layers.get(index).rows().map(n -> firstRow(index) + n - 1).orElse(visible);
    }
}
