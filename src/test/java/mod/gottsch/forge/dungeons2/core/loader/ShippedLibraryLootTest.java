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
package mod.gottsch.forge.dungeons2.core.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The table a library room's cabinets, desks, side tables and coffers name.
 *
 * @author Mark Gottschling on 12/28/2026
 */
class ShippedLibraryLootTest {

    private static final String PATH = "libraries/classic";

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Furniture is filled as a chest is, so the pots' entity type would not do. */
    @Test
    void itIsAContainerTableWithItsOwnSequence() throws Exception {
        JsonObject table = table();
        assertEquals("minecraft:chest", table.get("type").getAsString());
        assertEquals("dungeons2:" + PATH, table.get("random_sequence").getAsString());
    }

    /** One unknown item throws out the whole table, and the furniture would be empty without a word. */
    @Test
    void everyItemExists() throws Exception {
        for (JsonElement pool : table().getAsJsonArray("pools")) {
            for (JsonElement element : pool.getAsJsonObject().getAsJsonArray("entries")) {
                JsonObject entry = element.getAsJsonObject();
                if (!"minecraft:empty".equals(entry.get("type").getAsString())) {
                    String name = entry.get("name").getAsString();
                    assertTrue(BuiltInRegistries.ITEM.containsKey(new ResourceLocation(name)), "no such item: " + name);
                }
            }
        }
    }

    /** {@code set_potion} throws out the whole table when the potion is missing, as with an older GMM. */
    @Test
    void theDeathWardCannotBreakTheTable() throws Exception {
        String text = table().toString();
        assertTrue(text.contains("gmm:death_ward"), "the Death Ward is gone");
        assertFalse(text.contains("\"function\":\"minecraft:set_potion\""), "set the potion by NBT");
    }

    /** A display case shows the first stack of one roll, so an empty entry or an unknown item is an empty case. */
    @Test
    void aDisplayCaseAlwaysHasSomethingInIt() throws Exception {
        JsonObject table = table("libraries/classic_display");
        assertEquals("minecraft:chest", table.get("type").getAsString());
        assertEquals("dungeons2:libraries/classic_display", table.get("random_sequence").getAsString());
        assertEquals(1, table.getAsJsonArray("pools").size());
        JsonObject pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        assertEquals(1, pool.get("rolls").getAsInt());
        assertFalse(pool.has("conditions"));
        String items = Files.readString(Path.of("src/main/java/mod/gottsch/forge/dungeons2/core/item/DungeonsItems.java"));
        for (JsonElement element : pool.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            assertEquals("minecraft:item", entry.get("type").getAsString());
            assertFalse(entry.has("conditions"));
            ResourceLocation name = new ResourceLocation(entry.get("name").getAsString());
            assertTrue("dungeons2".equals(name.getNamespace()) ? items.contains("\"" + name.getPath() + "\"")
                    : BuiltInRegistries.ITEM.containsKey(name), "no such item: " + name);
        }
    }

    private static JsonObject table() throws Exception {
        return table(PATH);
    }

    private static JsonObject table(String path) throws Exception {
        try (InputStream in = ShippedLibraryLootTest.class.getResourceAsStream("/data/dungeons2/loot_tables/" + path + ".json")) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
