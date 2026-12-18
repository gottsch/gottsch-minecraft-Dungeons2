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
package mod.gottsch.neo.dungeons2.core.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * The other half of the block-id sweep: <strong>the block palettes inside the shipped {@code .nbt}
 * templates</strong>.
 *
 * <h2>The blind spot this closes</h2>
 * <p>{@link ShippedBlockIdsTest} sweeps every shipped <em>JSON</em> file, and that is all it can do
 * &mdash; a structure template is gzipped NBT. The unreachable aging rules already caught this from the other end: the
 * "nothing authors this block" analysis that declared six aging rules dead had consulted the JSON
 * and not the palettes, and three of the six turned out to be placed by prefabs. <em>"Nothing
 * authors this block" is a claim about two sources, and one of them is binary.</em></p>
 *
 * <h2>Why bedrock gets its own test</h2>
 * <p>Found in game on Aug 13 2026: a room-shaped mass of {@code minecraft:bedrock} inside a
 * dungeon, which turned out to be the dead quadrant of {@code 11x11_corner_2} &mdash; authored as
 * bedrock while blocking the room out, and never swapped for {@code structure_void}. It placed
 * verbatim. Ten of the shipped templates carried it, 145 cells of it in the one dungeon that was
 * walked.
 *
 * <p>Bedrock is the natural thing to block out with (it is unmistakable in a creative world and
 * nothing else uses it), which is exactly what makes it dangerous: it looks deliberate right up
 * until it ships. Unlike a misspelled id, which quietly becomes air and does nothing, this one is
 * <strong>loud in the world and silent in every log</strong> &mdash; no codec sees it, no registry
 * lookup fails, and the only way to find it is to stand next to it. A test is the only affordance
 * that can catch it before a player does.</p>
 *
 * <p>{@code structure_void} is the intended stand-in: it means <em>leave whatever terrain is
 * here</em>, which is what a walled-off quadrant wants. Note the one place the two are genuinely
 * not equivalent &mdash; bedrock is solid unconditionally, {@code structure_void} is only as solid
 * as the terrain it leaves, so where a cave cuts through, it leaves the cave. That is the terminal-room guarantee's lesson
 * ("an unbuilt slot is not a hole, it is untouched terrain &mdash; until the terrain is a cave")
 * and it applies to any {@code structure_void} fill authored below cave depth.</p>
 *
 * @author Mark Gottschling on Aug 13, 2026
 */
class ShippedTemplateBlocksTest {

    private static final String TEMPLATE_ROOT = "/data/dungeons2/structure";

    /**
     * Blocks that only ever mean "I was still drawing this". Kept as a set rather than a single
     * check because the next one somebody reaches for (a wool marker, a glass shell) belongs here
     * too, and adding it should be one line.
     */
    private static final Set<String> BLOCKOUT_PLACEHOLDERS = Set.of("minecraft:bedrock");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** One palette entry, kept with the file it came from so the failure is actionable. */
    private record PaletteEntry(String file, String block) {
        @Override
        public String toString() {
            return file + " -> " + block;
        }
    }

    // ---------- the sweeps ----------

    /**
     * Every template that still holds a block-out placeholder must only ever be placed through a
     * processor list that skips it.
     *
     * <p>This used to assert that no shipped template contains bedrock at all, and ran only in
     * {@code ./gradlew releaseCheck}: a room is blocked out in bedrock while it is authored and
     * swapped for {@code structure_void} once finished (Mark, 2026-08-25), so the old check was
     * red by design on any day a room was being worked on. Since Dec 17 2026 every pool's
     * processor list starts with a {@code minecraft:block_ignore} of bedrock, which drops it the
     * way a saved {@code structure_void} is left out. Leftover bedrock is then harmless, so the
     * check runs in the main suite and guards what can still go wrong: a template with bedrock
     * in a pool whose list lacks the rule. A template in no pool is never placed, so it is
     * skipped until a pool names it.
     *
     * <p>The rule must come first, so no aging processor sees a block that is not there.
     */
    @Test
    void everyBlockoutPlaceholderIsSkippedWhenPlaced() {
        Map<String, Set<String>> listsByTemplate = processorListsByTemplate();
        List<String> offenders = new ArrayList<>();
        Path root = resourceRoot(TEMPLATE_ROOT);
        for (Path file : templateFiles()) {
            CompoundTag tag = read(file);
            List<PaletteEntry> entries = new ArrayList<>();
            collect(tag.getList("palette", Tag.TAG_COMPOUND), "", entries);
            for (Tag palette : tag.getList("palettes", Tag.TAG_LIST)) {
                collect((ListTag) palette, "", entries);
            }
            if (entries.stream().noneMatch(e -> BLOCKOUT_PLACEHOLDERS.contains(e.block()))) {
                continue;
            }
            String relative = root.relativize(file).toString().replace('\\', '/');
            String id = "dungeons2:" + relative.substring(0, relative.length() - ".nbt".length());
            Set<String> lists = listsByTemplate.get(id);
            if (lists == null) {
                // In no pool, so Dungeons2 never places it. Once a pool names it, that pool's
                // list is checked here like any other.
                continue;
            }
            for (String list : lists) {
                if (!skipsPlaceholdersFirst(list)) {
                    offenders.add(relative + " is placed with " + list
                            + ", which does not start by skipping " + BLOCKOUT_PLACEHOLDERS);
                }
            }
        }
        if (!offenders.isEmpty()) {
            fail(offenders.size() + " template(s) would place a block-out placeholder into the"
                    + " world. Add the minecraft:block_ignore rule first in the list, or swap the"
                    + " placeholder for minecraft:structure_void:\n  "
                    + String.join("\n  ", offenders));
        }
    }

    /** Template id to the processor lists the pools place it with. */
    private static Map<String, Set<String>> processorListsByTemplate() {
        Map<String, Set<String>> out = new HashMap<>();
        Path pools = resourceRoot("/data/dungeons2/worldgen/template_pool");
        try (Stream<Path> files = Files.walk(pools)) {
            files.filter(f -> f.toString().endsWith(".json"))
                    .forEach(f -> collectElements(parse(f), out));
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not walk " + pools, unreadable);
        }
        return out;
    }

    private static void collectElements(JsonElement json, Map<String, Set<String>> out) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(child -> collectElements(child, out));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("location") && object.get("location").isJsonPrimitive()) {
                Set<String> lists = out.computeIfAbsent(object.get("location").getAsString(),
                        key -> new LinkedHashSet<>());
                JsonElement processors = object.get("processors");
                // An inline list, or none, can't name the rule by id; record it so it fails.
                lists.add(processors != null && processors.isJsonPrimitive()
                        ? processors.getAsString() : "(inline or no processor list)");
            }
            object.entrySet().forEach(entry -> collectElements(entry.getValue(), out));
        }
    }

    /** Whether the list's first processor is a block_ignore naming every placeholder. */
    private static boolean skipsPlaceholdersFirst(String listId) {
        ResourceLocation id = ResourceLocation.tryParse(listId);
        if (id == null) {
            return false;
        }
        URL url = ShippedTemplateBlocksTest.class.getResource(
                "/data/" + id.getNamespace() + "/worldgen/processor_list/" + id.getPath() + ".json");
        if (url == null) {
            return false;
        }
        JsonElement json;
        try {
            json = parse(Paths.get(url.toURI()));
        } catch (URISyntaxException bad) {
            return false;
        }
        JsonArray processors = json.getAsJsonObject().getAsJsonArray("processors");
        if (processors == null || processors.isEmpty()) {
            return false;
        }
        JsonObject first = processors.get(0).getAsJsonObject();
        if (!"minecraft:block_ignore".equals(first.get("processor_type").getAsString())) {
            return false;
        }
        Set<String> ignored = new HashSet<>();
        first.getAsJsonArray("blocks").forEach(b -> ignored.add(b.getAsJsonObject().get("Name").getAsString()));
        return ignored.containsAll(BLOCKOUT_PLACEHOLDERS);
    }

    private static JsonElement parse(Path file) {
        try (Reader reader = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            // Lenient by default: the processor lists are authored with // comments.
            return JsonParser.parseReader(reader);
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not read " + file, unreadable);
        }
    }

    private static Path resourceRoot(String resource) {
        URL url = ShippedTemplateBlocksTest.class.getResource(resource);
        if (url == null) {
            return fail("no shipped resources at " + resource);
        }
        try {
            return Paths.get(url.toURI());
        } catch (URISyntaxException bad) {
            return fail("could not resolve " + resource + ": " + bad);
        }
    }

    @Test
    void everyTemplatePaletteBlockExists() {
        List<String> bad = new ArrayList<>();
        for (PaletteEntry entry : sweep()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.block());
            if (id == null) {
                bad.add(entry + "  (not a valid resource location)");
            } else if (!exists(id)) {
                bad.add(entry + "  (no such block)");
            }
        }
        if (!bad.isEmpty()) {
            fail("shipped templates name " + bad.size() + " block(s) that do not exist:\n  "
                    + String.join("\n  ", bad));
        }
    }

    /**
     * Every {@code entity} id a template's block entities carry (a pot marker's variants, for one)
     * names a registered entity type. An unknown one is skipped at generation with only a log line
     * &mdash; 16 templates' pot markers named {@code dungeonblocks:clay_pot}, which never existed
     * (the plain clay pot is {@code dungeonblocks:pot}), until the NeoForge port's first in-game run.
     */
    @Test
    void everyTemplateEntityIdExists() {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (Path file : templateFiles()) {
            List<String> ids = new ArrayList<>();
            collectEntityIds(read(file), ids);
            for (String id : ids) {
                checked++;
                ResourceLocation location = ResourceLocation.tryParse(id);
                if (location == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(location)) {
                    bad.add(file.getFileName() + " -> " + id);
                }
            }
        }
        assertTrue(checked > 0, "no entity ids found in any template -- the walk is reading nothing");
        if (!bad.isEmpty()) {
            fail("shipped templates name " + bad.size() + " entity id(s) that do not exist:\n  "
                    + String.join("\n  ", bad));
        }
    }

    /** Every string under a key named {@code entity}, anywhere in the tag. */
    private static void collectEntityIds(Tag tag, List<String> out) {
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                Tag child = compound.get(key);
                if ("entity".equals(key) && child.getId() == Tag.TAG_STRING) {
                    out.add(child.getAsString());
                } else {
                    collectEntityIds(child, out);
                }
            }
        } else if (tag instanceof ListTag list) {
            for (Tag child : list) {
                collectEntityIds(child, out);
            }
        }
    }

    /** Both sweeps above pass vacuously if the templates are not being found or not being read. */
    @Test
    void theSweepFindsTheShippedTemplates() {
        List<PaletteEntry> all = sweep();
        Set<String> files = new LinkedHashSet<>();
        all.forEach(entry -> files.add(entry.file()));
        assertTrue(files.size() >= 10,
                "expected the shipped template set, read " + files.size() + " file(s)");
        assertTrue(all.stream().anyMatch(entry -> entry.block().startsWith("dungeonblocks:")),
                "expected at least one dungeonblocks block in a palette -- the prefabs are full of"
                        + " them, so finding none means the palettes are not being read");
        assertTrue(all.stream().anyMatch(entry -> entry.block().equals("minecraft:structure_void")),
                "expected structure_void in at least one palette -- it is what the block-out fills"
                        + " were swapped to, and its absence would mean this sweep reads nothing");
    }

    // ---------- reading the binary templates ----------

    private static List<PaletteEntry> sweep() {
        List<PaletteEntry> found = new ArrayList<>();
        for (Path file : templateFiles()) {
            CompoundTag root = read(file);
            String name = file.getFileName().toString();
            // Single-palette templates carry "palette"; ones saved with rotation variants carry
            // "palettes", a list of them. Both shapes ship, so both are swept.
            collect(root.getList("palette", Tag.TAG_COMPOUND), name, found);
            for (Tag palette : root.getList("palettes", Tag.TAG_LIST)) {
                collect((ListTag) palette, name, found);
            }
        }
        return found;
    }

    private static void collect(ListTag palette, String file, List<PaletteEntry> out) {
        for (int i = 0; i < palette.size(); i++) {
            out.add(new PaletteEntry(file, palette.getCompound(i).getString("Name")));
        }
    }

    /**
     * Read and data-fixed to the current version, the way {@code StructureTemplateManager} loads a
     * template in game. Templates saved on 1.20.1 still say {@code minecraft:grass}, which 1.20.3
     * renamed to {@code short_grass}; the game fixes it on load, so the sweep must too.
     */
    private static CompoundTag read(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            CompoundTag tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            return DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), tag,
                    NbtUtils.getDataVersion(tag, 500));
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not read template " + file, unreadable);
        }
    }

    /** The mods are loaded under NeoForge's unit-test runner &mdash; see {@link ShippedBlockIdsTest}. */
    private static boolean exists(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.containsKey(id);
    }

    private static List<Path> templateFiles() {
        URL url = ShippedTemplateBlocksTest.class.getResource(TEMPLATE_ROOT);
        if (url == null) {
            return fail("no shipped templates at " + TEMPLATE_ROOT);
        }
        try (Stream<Path> paths = Files.walk(Paths.get(url.toURI()))) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".nbt"))
                    .sorted()
                    .toList();
        } catch (IOException | URISyntaxException unreadable) {
            return fail("could not walk " + TEMPLATE_ROOT + ": " + unreadable);
        }
    }
}
