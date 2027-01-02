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
package mod.gottsch.forge.dungeons2.core.world.structure;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import mod.gottsch.forge.dungeons2.core.world.structure.templatesystem.SurfaceAgingProcessor;
import mod.gottsch.forge.dungeons2.diagnostic.TestRegistries;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The libraries' own weathering: every library's pool entry names an {@code extra_processors} list,
 * and that list wears its carpet to the floor that library really has, then to that floor's planks.
 * A carpet worn to the other library's wood is a patch of the wrong colour and nothing else would say so.
 *
 * @author Mark Gottschling on 1/1/2027
 */
public class LibraryWeatheringTest {

    /**
     * The lists that only add to a level's list. Tests that expect a whole list (markers, sweep, tombs)
     * skip these by name, so a new whole list cannot slip past them.
     */
    public static final Set<String> ADD_ON_LISTS =
            Set.of("library_spruce_floor.json", "library_dark_oak_floor.json");

    private static final List<String> POOLS = List.of("normal", "mud/normal", "deepslate/normal");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void everyLibraryWearsItsCarpetToItsOwnFloor() {
        for (JsonObject library : libraries()) {
            String id = library.get("location").getAsString();
            assertTrue(library.has("extra_processors"), id + " names no extra_processors list");
            Map<String, JsonObject> rules = rules(library.get("extra_processors").getAsString());
            Set<String> palette = palette(id);
            int carpets = 0;
            for (String block : palette) {
                if (!block.startsWith("dungeonblocks:threadbare_")) {
                    continue;
                }
                carpets++;
                assertTrue(rules.containsKey(block), id + ": " + block + " never wears");
                JsonArray stages = rules.get(block).getAsJsonArray("output_blocks");
                assertEquals(2, stages.size(), id + ": " + block + " should wear to parquet, then planks");
                String parquet = stages.get(0).getAsJsonObject().get("block").getAsString();
                assertTrue(palette.contains(parquet), id + ": " + block + " wears to " + parquet
                        + ", which is not that library's floor");
                assertEquals(parquet.replace("dungeonblocks:", "minecraft:").replace("_parquet", "_planks"),
                        stages.get(1).getAsJsonObject().get("block").getAsString());
            }
            assertTrue(carpets > 0, id + " has no carpet, so this checked nothing");
            for (String block : palette) {
                if (block.matches("dungeonblocks:\\w+_(panelling|parquet|coffered_ceiling)")) {
                    assertTrue(rules.containsKey(block), id + ": " + block + " never wears");
                }
            }
        }
    }

    /** What earns a list its place in {@link #ADD_ON_LISTS}: it ages blocks and does nothing else. */
    @Test
    void theAddOnListsOnlyAge() {
        for (String file : ADD_ON_LISTS) {
            for (JsonElement processor : json("worldgen/processor_list/" + file.replace(".json", ""))
                    .getAsJsonArray("processors")) {
                assertEquals("dungeons2:surface_aging",
                        processor.getAsJsonObject().get("processor_type").getAsString(), file);
            }
        }
        for (JsonObject library : libraries()) {
            assertTrue(ADD_ON_LISTS.contains(library.get("extra_processors").getAsString()
                    .substring("dungeons2:".length()) + ".json"), library.toString());
        }
    }

    /** Listed in both, a block would age twice; a geometric rule would run after pattern_tile. */
    @Test
    void theLibraryListsShareNoBlockWithTheLevelsList() {
        for (JsonObject library : libraries()) {
            Map<String, JsonObject> extra = rules(library.get("extra_processors").getAsString());
            Set<String> both = new LinkedHashSet<>(extra.keySet());
            both.retainAll(rules(library.get("processors").getAsString()).keySet());
            assertTrue(both.isEmpty(), library.get("location") + " ages these twice: " + both);
            extra.forEach((block, rule) -> assertEquals("any", rule.get("surface").getAsString(), block));
        }
    }

    @Test
    void theExtraListRunsAfterTheLevelsAndSurvivesSaving() {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, TestRegistries.get());
        for (JsonObject library : libraries()) {
            DrySinglePoolElement element = DrySinglePoolElement.CODEC.parse(ops, library)
                    .getOrThrow(false, error -> { });
            List<StructureProcessor> with = processors(element);
            JsonObject plain = library.deepCopy();
            plain.remove("extra_processors");
            List<StructureProcessor> without = processors(DrySinglePoolElement.CODEC.parse(ops, plain)
                    .getOrThrow(false, error -> { }));
            assertEquals(without.size() + 1, with.size());
            assertInstanceOf(SurfaceAgingProcessor.class, with.get(with.size() - 1));
            // a structure piece saves its element, and a room can finish generating after a reload
            JsonObject saved = DrySinglePoolElement.CODEC.encodeStart(ops, element)
                    .getOrThrow(false, error -> { }).getAsJsonObject();
            assertEquals(library.get("extra_processors"), saved.get("extra_processors"));
        }
    }

    @Test
    void anUnknownExtraListIsAnErrorNotAnUnagedRoom() {
        JsonObject library = libraries().get(0).deepCopy();
        library.addProperty("extra_processors", "dungeons2:no_such_list");
        assertTrue(DrySinglePoolElement.CODEC.parse(
                RegistryOps.create(JsonOps.INSTANCE, TestRegistries.get()), library).error().isPresent());
    }

    private static List<StructureProcessor> processors(DrySinglePoolElement element) {
        return element.getSettings(Rotation.NONE, BoundingBox.fromCorners(BlockPos.ZERO, BlockPos.ZERO), false)
                .getProcessors();
    }

    /** The pool element of every library in a Classic room pool. */
    private static List<JsonObject> libraries() {
        List<JsonObject> found = new ArrayList<>();
        for (String pool : POOLS) {
            for (JsonElement entry : json("worldgen/template_pool/rooms/classic/" + pool)
                    .getAsJsonArray("elements")) {
                JsonObject element = entry.getAsJsonObject().getAsJsonObject("element");
                if (element.has("location") && element.get("location").getAsString().contains("library")) {
                    found.add(element);
                }
            }
        }
        assertFalse(found.isEmpty(), "no library is in any pool");
        return found;
    }

    /** Every surface_aging rule in a list, by the block it ages. */
    private static Map<String, JsonObject> rules(String list) {
        Map<String, JsonObject> rules = new LinkedHashMap<>();
        for (JsonElement processor : json("worldgen/processor_list/" + list.substring("dungeons2:".length()))
                .getAsJsonArray("processors")) {
            JsonObject entry = processor.getAsJsonObject();
            if ("dungeons2:surface_aging".equals(entry.get("processor_type").getAsString())) {
                entry.getAsJsonArray("rules").forEach(rule ->
                        rules.put(rule.getAsJsonObject().get("block").getAsString(), rule.getAsJsonObject()));
            }
        }
        return rules;
    }

    private static Set<String> palette(String template) {
        try (InputStream in = open("structures/" + template.substring("dungeons2:".length()) + ".nbt")) {
            CompoundTag root = NbtIo.readCompressed(in);
            Set<String> names = new LinkedHashSet<>();
            for (Tag state : root.getList("palette", Tag.TAG_COMPOUND)) {
                names.add(((CompoundTag) state).getString("Name"));
            }
            return names;
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    private static JsonObject json(String path) {
        try (InputStream in = open(path + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    private static InputStream open(String path) {
        InputStream in = LibraryWeatheringTest.class.getResourceAsStream("/data/dungeons2/" + path);
        assertNotNull(in, "not shipped: " + path);
        return in;
    }
}
