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

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A corridor style's {@code wall_layers}: the codec's rules and the row each layer owns.
 *
 * @author Mark Gottschling on 11/04/2026
 */
class CorridorWallLayersTest {

    private static final Gson GSON = new Gson();

    private static <A> DataResult<A> parse(Codec<A> codec, String json) {
        return codec.parse(JsonOps.INSTANCE, GSON.fromJson(json, JsonElement.class));
    }

    private static CorridorWallLayers decode(String json) {
        return parse(CorridorWallLayers.CODEC, json).result()
                .orElseThrow(() -> new AssertionError("expected this to decode: " + json));
    }

    private static final String BONES = "{\"layers\": ["
            + "{\"block\": \"minecraft:bone_block\", \"rows\": 1},"
            + "{\"block\": \"minecraft:andesite\", \"rows\": 2},"
            + "{\"block\": \"minecraft:tuff\"}], \"blend\": 0.3}";

    @Test
    void theCatacombsShapeDecodes() {
        CorridorWallLayers layers = decode(BONES);
        assertEquals(3, layers.layers().size());
        assertEquals(0.3, layers.blend());
    }

    @Test
    void blendDefaultsToZero() {
        assertEquals(0.0, decode("{\"layers\": [{\"block\": \"minecraft:tuff\"}]}").blend());
    }

    /** Only the last layer may mean "the rest": an earlier one would hide every layer above it. */
    @Test
    void onlyTheLastLayerMayOmitRows() {
        assertTrue(parse(CorridorWallLayers.CODEC, "{\"layers\": ["
                + "{\"block\": \"minecraft:bone_block\"},"
                + "{\"block\": \"minecraft:tuff\", \"rows\": 1}]}").error().isPresent());
    }

    @Test
    void anEmptyStackIsRejected() {
        assertTrue(parse(CorridorWallLayers.CODEC, "{\"layers\": []}").error().isPresent());
    }

    /** Past half, a one-row layer (both a top and a bottom row) would lose most of its cells. */
    @Test
    void blendPastHalfIsRejected() {
        assertTrue(parse(CorridorWallLayers.CODEC,
                "{\"layers\": [{\"block\": \"minecraft:tuff\"}], \"blend\": 0.6}").error().isPresent());
    }

    @Test
    void aStrayKeyIsRejected() {
        assertTrue(parse(CorridorWallLayers.CODEC,
                "{\"layers\": [{\"block\": \"minecraft:tuff\", \"height\": 2}]}").error().isPresent());
    }

    /** Height 6 shows 4 rows: bone 1, andesite 2-3, tufa 4; nothing on the unseen rows. */
    @Test
    void eachRowBelongsToItsLayer() {
        CorridorWallLayers layers = decode(BONES);
        int visible = 4;
        assertEquals(-1, layers.layerAt(0, visible));
        assertEquals(0, layers.layerAt(1, visible));
        assertEquals(1, layers.layerAt(2, visible));
        assertEquals(1, layers.layerAt(3, visible));
        assertEquals(2, layers.layerAt(4, visible));
        assertEquals(-1, layers.layerAt(5, visible));
    }

    /** A short corridor simply runs out of wall: the top layer is clipped, never squeezed. */
    @Test
    void aShortWallClipsTheUpperLayers() {
        CorridorWallLayers layers = decode(BONES);
        assertEquals(1, layers.layerAt(2, 2));
        assertEquals(-1, layers.layerAt(3, 2));
    }

    @Test
    void layersAndTheirMixesTakeRoles() {
        CorridorWallLayers layers = decode("{\"layers\": [{\"block\": \"$rock\", "
                + "\"mix\": [{\"block\": \"$rock\", \"probability\": 0.1}]}]}");
        CorridorWallLayers resolved = layers.withRoles(role -> role.equals("rock") ? "minecraft:tuff" : role);
        assertEquals("minecraft:tuff", resolved.layers().get(0).block());
        assertEquals("minecraft:tuff", resolved.layers().get(0).mix().get(0).block());
    }
}
