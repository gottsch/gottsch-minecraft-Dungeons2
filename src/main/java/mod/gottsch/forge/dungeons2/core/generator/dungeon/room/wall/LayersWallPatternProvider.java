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
package mod.gottsch.forge.dungeons2.core.generator.dungeon.room.wall;

import mod.gottsch.forge.dungeons2.core.config.CorridorWallLayers;
import mod.gottsch.forge.dungeons2.core.generator.dungeon.room.surface.ISurfacePatternProvider;
import mod.gottsch.forge.dungeons2.core.generator.dungeon.room.surface.SurfacePlan;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * A room wall as a stack of layers, bottom up, with soft boundaries &mdash; the room twin of a
 * corridor style's {@code wall_layers}, and the one place that rule is written.
 *
 * <p>Like {@code gradient} it fills every cell, so list it FIRST in a scheme's patterns and let
 * {@code courses} and the rest draw over it. A row no layer reaches is left unset (the surface's own
 * wall block shows). Row 1 is the wall's lowest row, as for a course.</p>
 *
 * @author Mark Gottschling on 11/05/2026
 */
public class LayersWallPatternProvider implements ISurfacePatternProvider {

    private final CorridorWallLayers spec;
    private final List<BlockState> blocks;
    private final List<List<CoursesWallPatternProvider.Mix>> mixes;

    public LayersWallPatternProvider(CorridorWallLayers spec, List<BlockState> blocks,
                                     List<List<CoursesWallPatternProvider.Mix>> mixes) {
        this.spec = spec;
        this.blocks = blocks;
        this.mixes = mixes;
    }

    @Override
    public SurfacePlan plan(int uSize, int vSize, Direction facing, RandomSource random) {
        SurfacePlan plan = SurfacePlan.of(uSize, vSize);
        for (int v = 0; v < vSize; v++) {
            for (int u = 0; u < uSize; u++) {
                BlockState state = state(spec, blocks, mixes, v + 1, vSize, random, null);
                if (state != null) {
                    plan.set(u, v, state);
                }
            }
        }
        return plan;
    }

    /**
     * The layered wall's block at a visible row, or {@code fallback} where no layer reaches.
     *
     * <p>On a layer's first row the block below it may come up, and on its last row the block above
     * may come down, each at {@code blend}: one roll, split between the two, so a one-row layer keeps
     * at least half its cells. Then the layer's own {@code mix}. A row with no neighbour to blend with
     * and no mix draws nothing.</p>
     *
     * @param row     1 is the lowest visible row
     * @param visible how many visible rows the wall has
     */
    public static BlockState state(CorridorWallLayers spec, List<BlockState> blocks,
                                   List<List<CoursesWallPatternProvider.Mix>> mixes, int row,
                                   int visible, RandomSource random, BlockState fallback) {
        int own = spec.layerAt(row, visible);
        if (own < 0) {
            return fallback;
        }
        int index = own;
        double blend = spec.blend();
        boolean canDown = own > 0 && row == spec.firstRow(own);
        boolean canUp = own < spec.layers().size() - 1 && row == spec.lastRow(own, visible);
        if (blend > 0 && (canDown || canUp)) {
            double roll = random.nextDouble();
            if (canDown) {
                if (roll < blend) {
                    index = own - 1;
                } else {
                    roll -= blend;
                }
            }
            if (index == own && canUp && roll < blend) {
                index = own + 1;
            }
        }
        return CoursesWallPatternProvider.broken(blocks.get(index), mixes.get(index), random);
    }
}
