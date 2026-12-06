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
package mod.gottsch.forge.dungeons2.core.config.wall;

import com.mojang.serialization.MapCodec;
import mod.gottsch.forge.dungeons2.core.config.CorridorWallLayers;
import mod.gottsch.forge.dungeons2.core.generator.dungeon.room.surface.ISurfacePatternProvider;
import mod.gottsch.forge.dungeons2.core.generator.dungeon.room.wall.CoursesWallPatternProvider;
import mod.gottsch.forge.dungeons2.core.generator.dungeon.room.wall.LayersWallPatternProvider;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * {@code dungeons2:layers}: the room wall as a stack of layers with soft boundaries and per-layer
 * mixes, exactly the schema of a corridor style's {@code wall_layers} (see
 * {@link CorridorWallLayers}), flat in the pattern's {@code config}. Unlike {@code gradient} it takes
 * any number of materials and says how many rows each covers. List it first; {@code courses} draw
 * over it.
 *
 * @author Mark Gottschling on 11/05/2026
 */
public record LayersWallPattern(CorridorWallLayers layers) implements WallPattern {

    public static final String NAME = "layers";

    public static final MapCodec<LayersWallPattern> CODEC =
            CorridorWallLayers.MAP_CODEC.xmap(LayersWallPattern::new, LayersWallPattern::layers);

    @Override
    public WallPattern withRoles(UnaryOperator<String> resolver) {
        CorridorWallLayers resolved = layers.withRoles(resolver);
        return resolved == layers ? this : new LayersWallPattern(resolved);
    }

    @Override
    public MapCodec<? extends WallPattern> codec() {
        return CODEC;
    }

    @Override
    public ISurfacePatternProvider provider() {
        List<BlockState> blocks = new ArrayList<>();
        List<List<CoursesWallPatternProvider.Mix>> mixes = new ArrayList<>();
        for (CorridorWallLayers.Layer layer : layers.layers()) {
            BlockState state = WallPattern.state(layer.block(), java.util.Map.of());
            if (state == null) {
                return null;
            }
            blocks.add(state);
            List<CoursesWallPatternProvider.Mix> mix = new ArrayList<>();
            for (var m : layer.mix()) {
                BlockState ms = WallPattern.state(m.block(), java.util.Map.of());
                if (ms == null) {
                    return null;
                }
                mix.add(new CoursesWallPatternProvider.Mix(ms, m.probability()));
            }
            mixes.add(mix);
        }
        return new LayersWallPatternProvider(layers, blocks, mixes);
    }
}
