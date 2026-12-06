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

import mod.gottsch.forge.dungeons2.diagnostic.MotifConfigs;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shipped Catacombs motif projected onto its two levels: brick on floor 0, ossuary below.
 *
 * @author Mark Gottschling on 11/05/2026
 */
class CatacombsStrataTest {

    @Test
    void theOssuaryLevelKeepsTheBoneGalleryWallLayers() {
        MotifConfig floor1 = MotifConfigs.load("catacombs").forFloor(1);
        CorridorStyle gallery = floor1.corridor().styleFor("bone_gallery");
        assertEquals("bone_gallery", gallery.name());
        assertTrue(gallery.wallLayers().isPresent(), "floor 1's bone_gallery lost its wall_layers");
        assertEquals("dungeonblocks:jumbled_femurs",
                gallery.wallLayers().orElseThrow().layers().get(0).block());
    }

    @Test
    void theBrickLevelHasItsOwnLayers() {
        MotifConfig floor0 = MotifConfigs.load("catacombs").forFloor(0);
        CorridorStyle gallery = floor0.corridor().styleFor("bone_gallery");
        assertTrue(gallery.wallLayers().isPresent());
        assertEquals("dungeonblocks:large_bricks",
                gallery.wallLayers().orElseThrow().layers().get(0).block());
    }

    @Test
    void theBrickLevelSchemesKeepPropsAndHaveArchitecture() {
        MotifConfig floor0 = MotifConfigs.load("catacombs").forFloor(0);
        for (String name : new String[] { "catacomb_chamber", "catacomb_hall" }) {
            RoomScheme scheme = floor0.schemes().stream()
                    .filter(s -> s.name().equals(name)).findFirst().orElseThrow();
            assertTrue(!scheme.props().isEmpty(), name + " lost its props");
            assertTrue(!scheme.wall().isEmpty(), name + " has no wall slot");
            assertTrue(!scheme.ceiling().isEmpty(), name + " has no ceiling slot");
        }
    }
}
