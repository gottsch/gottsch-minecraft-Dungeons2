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

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The room {@code dungeons2:layers} wall pattern: registered, and the corridor's schema flat in its
 * config. The row maths is {@code CorridorWallLayersTest}'s.
 *
 * @author Mark Gottschling on 11/05/2026
 */
class LayersWallPatternTest {

    private static final Gson GSON = new Gson();

    private static com.mojang.serialization.DataResult<WallPattern> parse(String json) {
        return WallPatternRegistry.CODEC.parse(JsonOps.INSTANCE, GSON.fromJson(json, JsonElement.class));
    }

    @Test
    void isRegisteredUnderItsName() {
        assertTrue(WallPatternRegistry.ids().contains(new ResourceLocation("dungeons2", "layers")));
    }

    @Test
    void decodesTheCorridorSchemaFlatInConfig() {
        WallPattern pattern = parse("{\"type\": \"dungeons2:layers\", \"config\": {\"layers\": ["
                + "{\"block\": \"minecraft:bricks\", \"rows\": 2},"
                + "{\"block\": \"minecraft:tuff\"}], \"blend\": 0.3}}")
                .result().orElseThrow(() -> new AssertionError("expected this to decode"));
        LayersWallPattern layers = (LayersWallPattern) pattern;
        assertEquals(2, layers.layers().layers().size());
        assertEquals(0.3, layers.layers().blend());
    }

    @Test
    void anEarlierLayerWithoutRowsIsRejected() {
        assertTrue(parse("{\"type\": \"dungeons2:layers\", \"config\": {\"layers\": ["
                + "{\"block\": \"minecraft:bricks\"},"
                + "{\"block\": \"minecraft:tuff\", \"rows\": 1}]}}").error().isPresent());
    }

    @Test
    void aStrayKeyIsRejected() {
        assertTrue(parse("{\"type\": \"dungeons2:layers\", \"config\": {\"layers\": ["
                + "{\"block\": \"minecraft:tuff\"}], \"rows\": 3}}").error().isPresent());
    }
}
