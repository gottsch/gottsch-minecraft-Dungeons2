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

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import mod.gottsch.forge.dungeons2.core.config.SpawnerConfig;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The mob-set spawner's content sweep: the shipped {@code mob_sets} name entities that exist, and every
 * {@code mob_set} a processor list references actually ships.
 *
 * <h2>Why this test rather than validation in the processor</h2>
 * <p>{@code SpawnerMarkerProcessor} deliberately does not check that its set exists.
 * {@code MobSetDataRegistry} is filled from datapacks at reload time while a processor runs during
 * worldgen, so "not loaded yet" and "does not exist" are indistinguishable there &mdash; and a
 * dungeon is not worth aborting over a spawner. That makes the typo a <em>build</em> problem, which
 * is what this is. Same split as {@code ShippedBlockIdsTest}: GottschCore warns at runtime, the
 * consuming mod fails its own build over its own content.</p>
 *
 * <p>The mob ids are checked against {@code BuiltInRegistries.ENTITY_TYPE}, which under a bare
 * {@code Bootstrap} holds vanilla only. Dungeons2's own entities ({@code dungeons2:rat},
 * {@code dungeons2:giant_rat}) are not registered without a running game, so they are verified
 * against {@code DungeonsEntities}' declared ids instead &mdash; the same "an indirect check is the
 * only one available headlessly" compromise the blockstate-file check makes for dungeonblocks.</p>
 *
 * @author Mark Gottschling on Aug 14, 2026
 */
class ShippedMobSetsTest {

    private static final String MOB_SETS = "/data/dungeons2/mob_sets";
    private static final String PROCESSOR_LISTS = "/data/dungeons2/worldgen/processor_list";
    private static final String MOTIF_CONFIGS = "/data/dungeons2/dungeons2/motif_config";

    /**
     * Dungeons2's own entity ids. Not resolvable through the registry headlessly (Forge does not
     * run), so they are listed; {@code StructureSpawnOverridesTest} already pins the same pair from
     * the spawn-overrides side, and a third place naming them would be one too many.
     */
    /**
     * This mod's own entity ids, read from the LANG FILE rather than listed here.
     *
     * <p>{@code BuiltInRegistries} carries no modded entity headlessly, so a {@code dungeons2:} id
     * has to be checked against something else. A hand-maintained literal was fine at two mobs and
     * is a liability at twenty-five: every mob added would have to be remembered here, and
     * forgetting one fails the build with "this entity does not exist" pointing at a mob that does.
     * The lang file is the same indirect proof {@code StructureSpawnOverridesTest} uses, and it is
     * strictly better than a literal &mdash; a mob with no display name is a real defect, so the
     * check keeps its teeth rather than merely getting out of the way.</p>
     */
    private static boolean isOwnEntity(String id) {
        return id.startsWith("dungeons2:")
                && lang().has("entity.dungeons2." + id.substring("dungeons2:".length()));
    }

    private static JsonObject lang() {
        if (LANG_CACHE == null) {
            try (java.io.InputStream in = ShippedMobSetsTest.class.getResourceAsStream(LANG)) {
                LANG_CACHE = com.google.gson.JsonParser.parseReader(
                        new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject();
            } catch (Exception e) {
                throw new IllegalStateException("could not read " + LANG, e);
            }
        }
        return LANG_CACHE;
    }

    private static final String LANG = "/assets/dungeons2/lang/en_us.json";
    private static JsonObject LANG_CACHE;

    /** {@code minecraft:empty} is a real authoring idiom: a weighted "spawn nothing" slot. */
    private static final String EMPTY = "minecraft:empty";

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void everyShippedMobSetNamesEntitiesThatExist() {
        List<String> broken = new ArrayList<>();
        for (Path file : jsonFilesUnder(MOB_SETS)) {
            JsonObject set = parse(file).getAsJsonObject();
            for (String id : mobIds(set)) {
                if (EMPTY.equals(id) || isOwnEntity(id)) {
                    continue;
                }
                if (!BuiltInRegistries.ENTITY_TYPE.containsKey(new ResourceLocation(id))) {
                    broken.add(file.getFileName() + " -> " + id);
                }
            }
        }
        if (!broken.isEmpty()) {
            org.junit.jupiter.api.Assertions.fail(broken.size() + " mob set entry/entries name an"
                    + " entity that does not exist. The spawner would roll it and spawn nothing,"
                    + " logging nothing:\n  " + String.join("\n  ", broken));
        }
    }

    /** Every mob a set can release: its weighted mobs, or each group's leader and members. */
    static List<String> mobIds(JsonObject set) {
        List<String> ids = new ArrayList<>();
        if (set.has("mobs")) {
            set.getAsJsonArray("mobs").forEach(mob -> ids.add(mob.getAsJsonObject().get("id").getAsString()));
        }
        if (set.has("groups")) {
            for (JsonElement wrapped : set.getAsJsonArray("groups")) {
                JsonObject group = wrapped.getAsJsonObject();
                ids.add(group.get("leader").getAsString());
                if (group.has("members")) {
                    group.getAsJsonArray("members")
                            .forEach(mob -> ids.add(mob.getAsJsonObject().get("id").getAsString()));
                }
            }
        }
        return ids;
    }

    /** GottschCore drops a set that does not decode, and its spawners then release nothing. */
    @Test
    void everyShippedMobSetDecodes() {
        for (Path file : jsonFilesUnder(MOB_SETS)) {
            mod.gottsch.forge.gottschcore.mobset.MobSetData.CODEC
                    .parse(com.mojang.serialization.JsonOps.INSTANCE, parse(file))
                    .getOrThrow(false, error -> org.junit.jupiter.api.Assertions.fail(
                            file.getFileName() + ": " + error));
        }
    }

    /**
     * The mage a level releases: brown on 1, mostly red with some brown on 2-4, black on 5. The three
     * processor lists are those levels, so this is the whole of the by-level choice.
     */
    @Test
    void eachLevelAnswersTheMageRoleWithItsOwnMages() {
        assertMages("classic_mud_weathering", java.util.Map.of("dungeons2:brown_mage", 10));
        assertMages("classic_weathering",
                java.util.Map.of("dungeons2:red_mage", 7, "dungeons2:brown_mage", 3));
        assertMages("classic_deepslate_weathering", java.util.Map.of("dungeons2:black_mage", 10));
    }

    private static void assertMages(String list, java.util.Map<String, Integer> expected) {
        String set = null;
        for (Path file : jsonFilesUnder(PROCESSOR_LISTS)) {
            if (!file.getFileName().toString().equals(list + ".json")) {
                continue;
            }
            for (JsonElement wrapped : parse(file).getAsJsonObject().getAsJsonArray("processors")) {
                if (wrapped.getAsJsonObject().has("role_mob_sets")) {
                    set = wrapped.getAsJsonObject().getAsJsonObject("role_mob_sets").get("mage").getAsString();
                }
            }
        }
        java.util.Map<String, Integer> leaders = new java.util.HashMap<>();
        for (Path file : jsonFilesUnder(MOB_SETS)) {
            JsonObject json = parse(file).getAsJsonObject();
            if (json.get("id").getAsString().equals(set)) {
                json.getAsJsonArray("groups").forEach(group -> leaders.put(
                        group.getAsJsonObject().get("leader").getAsString(),
                        group.getAsJsonObject().get("weight").getAsInt()));
            }
        }
        org.junit.jupiter.api.Assertions.assertEquals(expected, leaders, list + " -> " + set);
    }

    /** A set's own {@code id} must match where it sits, or nothing can reference it by name. */
    @Test
    void everyShippedMobSetIdMatchesItsFileName() {
        for (Path file : jsonFilesUnder(MOB_SETS)) {
            String name = file.getFileName().toString().replace(".json", "");
            String declared = parse(file).getAsJsonObject().get("id").getAsString();
            org.junit.jupiter.api.Assertions.assertEquals("dungeons2:" + name, declared,
                    file.getFileName() + " declares id '" + declared + "'. MobSetDataRegistry keys"
                            + " on the declared id, not the path, so a mismatch makes the set"
                            + " unreachable by the name anyone would guess.");
        }
    }

    @Test
    void everyMobSetAProcessorListReferencesShips() {
        Set<String> shipped = new LinkedHashSet<>();
        for (Path file : jsonFilesUnder(MOB_SETS)) {
            shipped.add(parse(file).getAsJsonObject().get("id").getAsString());
        }

        List<String> dangling = new ArrayList<>();
        for (Path file : jsonFilesUnder(PROCESSOR_LISTS)) {
            for (JsonElement wrapped : parse(file).getAsJsonObject().getAsJsonArray("processors")) {
                JsonObject processor = wrapped.getAsJsonObject();
                if (processor.has("role_mob_sets")) {
                    processor.getAsJsonObject("role_mob_sets").entrySet().forEach(role -> {
                        if (!shipped.contains(role.getValue().getAsString())) {
                            dangling.add(file.getFileName() + " / role " + role.getKey() + " -> "
                                    + role.getValue().getAsString());
                        }
                    });
                }
                if (processor.has("mob_set_swaps")) {
                    processor.getAsJsonObject("mob_set_swaps").entrySet().forEach(swap -> {
                        String to = swap.getValue().getAsJsonObject().get("mob_set").getAsString();
                        // both sides: a misspelled key is a swap that never happens
                        for (String set : List.of(swap.getKey(), to)) {
                            if (!shipped.contains(set)) {
                                dangling.add(file.getFileName() + " / swap -> " + set);
                            }
                        }
                    });
                }
                if (!processor.has("mob_set")) {
                    continue;
                }
                String referenced = processor.get("mob_set").getAsString();
                if (!shipped.contains(referenced)) {
                    dangling.add(file.getFileName() + " -> " + referenced);
                }
            }
        }
        if (!dangling.isEmpty()) {
            org.junit.jupiter.api.Assertions.fail(dangling.size() + " processor(s) reference a mob"
                    + " set that does not ship. Every d2:spawner marker they convert would produce"
                    + " a spawner that spawns nothing:\n  " + String.join("\n  ", dangling)
                    + "\nShipped: " + shipped);
        }
    }

    /**
     * The same sweep from the other two sources of spawner content: a motif's
     * {@code mob_sets_by_floor_index} depth table, and any scheme's {@code spawners} slot that names
     * its own sets instead of deferring to the table.
     *
     * <p>Worth its own check rather than folding into the processor one, because the failure is
     * worse here. A processor's dangling set breaks the handful of authored templates carrying the
     * marker; a table's breaks <em>every procedural room on the floors that band covers</em>. Both
     * are invisible in game &mdash; a spawner drawing from a set that does not exist is an
     * invisible block that ticks and does nothing.</p>
     */
    @Test
    void everyMobSetASchemeOrDepthBandReferencesShips() {
        Set<String> shipped = new LinkedHashSet<>();
        for (Path file : jsonFilesUnder(MOB_SETS)) {
            shipped.add(parse(file).getAsJsonObject().get("id").getAsString());
        }

        List<String> dangling = new ArrayList<>();
        int sources = 0;
        for (Path file : jsonFilesUnder(MOTIF_CONFIGS)) {
            JsonObject fragment = parse(file).getAsJsonObject();
            String where = file.getFileName().toString();

            if (fragment.has("mob_sets_by_floor_index")) {
                for (JsonElement wrapped : fragment.getAsJsonArray("mob_sets_by_floor_index")) {
                    JsonObject band = wrapped.getAsJsonObject();
                    sources++;
                    checkSets(band, shipped, where + " / floor "
                            + band.get("min_floor_index").getAsString() + " band", dangling);
                }
            }
            for (JsonObject scheme : schemesOf(fragment)) {
                for (JsonObject spawners : slotForms(scheme, "spawners")) {
                    // A slot with no mobSets defers to the depth table above -- nothing to check,
                    // and that is the common case by design, not an omission.
                    if (spawners.has("mob_sets")) {
                        sources++;
                        checkSets(spawners, shipped,
                                where + " / " + scheme.get("name").getAsString(), dangling);
                    }
                }
            }
        }
        if (!dangling.isEmpty()) {
            org.junit.jupiter.api.Assertions.fail(dangling.size() + " spawner source(s) reference a"
                    + " mob set that does not ship. Every procedural room they fire in would get an"
                    + " invisible block that spawns nothing:\n  "
                    + String.join("\n  ", dangling) + "\nShipped: " + shipped);
        }
        org.junit.jupiter.api.Assertions.assertTrue(sources > 0,
                "no shipped motif declares a depth band or a scheme-level mob_sets list, so this"
                        + " check passed vacuously -- either procedural spawners were removed or a"
                        + " key was renamed");
    }

    /** A set listed twice in one band is a pack that was meant for another. */
    @Test
    void noDepthBandListsAMobSetTwice() {
        List<String> twice = new ArrayList<>();
        for (Path file : jsonFilesUnder(MOTIF_CONFIGS)) {
            JsonObject fragment = parse(file).getAsJsonObject();
            if (!fragment.has("mob_sets_by_floor_index")) {
                continue;
            }
            for (JsonElement wrapped : fragment.getAsJsonArray("mob_sets_by_floor_index")) {
                JsonObject band = wrapped.getAsJsonObject();
                Set<String> seen = new LinkedHashSet<>();
                for (JsonElement entry : band.getAsJsonArray("mob_sets")) {
                    String set = entry.getAsJsonObject().get("mob_set").getAsString();
                    if (!seen.add(set)) {
                        twice.add(file.getFileName() + " / floor " + band.get("min_floor_index") + ": " + set);
                    }
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(twice.isEmpty(), "listed twice in one band: " + twice);
    }

    /**
     * A shipped depth curve must not get <em>easier</em> as it descends.
     *
     * <p>A band's {@code bonus_mobs} is added to the drawn mob set's own {@code count}, so the
     * escalation the table controls is the bonus alone; an omitted bonus is 0. Which sets a deeper
     * band draws is a separate axis and is not judged here.</p>
     *
     * <p>Not a codec rule. A pack is entitled to author a curve that eases off &mdash; a mod whose
     * deep floors are meant to be sparse and tense is a legitimate thing to build. This pins what
     * <strong>this</strong> mod ships, which is a curve that escalates.</p>
     */
    @Test
    void theShippedDepthCurveNeverGetsEasierAsItDescends() {
        List<String> regressions = new ArrayList<>();
        int declaredBonuses = 0;

        for (Path file : jsonFilesUnder(MOTIF_CONFIGS)) {
            JsonObject fragment = parse(file).getAsJsonObject();
            if (!fragment.has("mob_sets_by_floor_index")) {
                continue;
            }
            String where = file.getFileName().toString();

            List<JsonObject> bands = new ArrayList<>();
            for (JsonElement wrapped : fragment.getAsJsonArray("mob_sets_by_floor_index")) {
                bands.add(wrapped.getAsJsonObject());
            }
            // File order is not authored order -- MobSetBand.forFloor reads the table by
            // minFloorIndex, so a curve has to be judged in that order too.
            bands.sort(java.util.Comparator.comparingInt(
                    band -> band.has("min_floor_index") ? band.get("min_floor_index").getAsInt() : 0));

            int previousBonus = Integer.MIN_VALUE;
            String previousWhere = null;
            for (JsonObject band : bands) {
                int start = band.has("min_floor_index") ? band.get("min_floor_index").getAsInt() : 0;
                if (band.has("bonus_mobs")) {
                    declaredBonuses++;
                }
                int bonus = band.has("bonus_mobs") ? band.get("bonus_mobs").getAsInt() : 0;
                String here = where + " / floor " + start + " band (+" + bonus + ")";

                if (previousWhere != null && bonus < previousBonus) {
                    regressions.add(here + " adds fewer mobs than the shallower " + previousWhere);
                }
                previousBonus = bonus;
                previousWhere = here;
            }
        }

        org.junit.jupiter.api.Assertions.assertTrue(regressions.isEmpty(),
                "a shipped depth band gets EASIER as it descends, which is the opposite of what the"
                        + " table is for:\n  " + String.join("\n  ", regressions));

        org.junit.jupiter.api.Assertions.assertTrue(declaredBonuses > 0,
                "no shipped band declares bonus_mobs, so this check passed vacuously -- either"
                        + " the per-band bonus was removed or the key was renamed");
    }

    /**
     * Every shipped scheme that places spawners must be answerable by its motif's depth table.
     *
     * <p>The two halves of the override are easy to get half-done: strip {@code mob_sets} off a
     * scheme to let it inherit, and forget to add the table. Nothing complains &mdash;
     * {@code SpawnerConfig} resolves to an empty list and the room places no spawners at all, which
     * looks exactly like a scheme that never had the slot.</p>
     */
    @Test
    void everySchemeThatDefersHasATableToDeferTo() {
        List<String> orphans = new ArrayList<>();
        for (Path file : jsonFilesUnder(MOTIF_CONFIGS)) {
            JsonObject fragment = parse(file).getAsJsonObject();
            // Same folder = same motif; a fragment may hold the schemes while a sibling holds the
            // table, which is the whole point of fragments, so the table is looked for across the
            // motif's directory rather than in this file alone.
            boolean tableInMotif = false;
            for (Path sibling : jsonFilesUnder(MOTIF_CONFIGS)) {
                if (sibling.getParent().equals(file.getParent())
                        && parse(sibling).getAsJsonObject().has("mob_sets_by_floor_index")) {
                    tableInMotif = true;
                    break;
                }
            }
            for (JsonObject scheme : schemesOf(fragment)) {
                for (JsonObject spawners : slotForms(scheme, "spawners")) {
                    if (!spawners.has("mob_sets") && !tableInMotif) {
                        orphans.add(file.getParent().getFileName() + " / "
                                + scheme.get("name").getAsString());
                    }
                }
            }
        }
        if (!orphans.isEmpty()) {
            org.junit.jupiter.api.Assertions.fail(orphans.size() + " scheme(s) declare spawners with"
                    + " no mob_sets and belong to a motif with no mob_sets_by_floor_index table, so they"
                    + " resolve to nothing and place no spawners:\n  "
                    + String.join("\n  ", orphans));
        }
    }

    /**
     * Every scheme in a fragment, from BOTH places one can live: the motif's own top-level list,
     * and a stratum band's own (see {@code Stratum#schemes}).
     *
     * <p>Only the first was swept until 2026-09-03, which made this check quietly partial: the mud
     * band's schemes are a band's, so its spawner slots were never examined by either test below.
     * The band's schemes are the ones a player meets on floor 0.</p>
     */
    private static List<JsonObject> schemesOf(JsonObject fragment) {
        List<JsonObject> schemes = new ArrayList<>();
        if (fragment.has("schemes")) {
            for (JsonElement wrapped : fragment.getAsJsonArray("schemes")) {
                schemes.add(wrapped.getAsJsonObject());
            }
        }
        if (fragment.has("strata_by_floor_index")) {
            for (JsonElement wrapped : fragment.getAsJsonArray("strata_by_floor_index")) {
                JsonObject band = wrapped.getAsJsonObject();
                if (band.has("schemes")) {
                    for (JsonElement scheme : band.getAsJsonArray("schemes")) {
                        schemes.add(scheme.getAsJsonObject());
                    }
                }
            }
        }
        return schemes;
    }

    /**
     * Every configuration a scheme slot holds: the one object, or each option of a weighted list.
     *
     * <p>A slot may be authored either way ({@code SlotOptions}), and reading it as an object when
     * it is a list is not a wrong answer but an {@code IllegalStateException} out of Gson &mdash; so
     * before this existed, authoring a {@code spawners} option list in a shipped file failed the
     * build from inside a test that was supposed to be checking mob sets. An option carrying
     * {@code "none": true} names nothing and is skipped: it is the absence of a spawner, not a
     * spawner with no sets.</p>
     */
    private static List<JsonObject> slotForms(JsonObject scheme, String slot) {
        if (!scheme.has(slot)) {
            return List.of();
        }
        JsonElement value = scheme.get(slot);
        if (value.isJsonObject()) {
            return List.of(value.getAsJsonObject());
        }
        List<JsonObject> forms = new ArrayList<>();
        for (JsonElement wrapped : value.getAsJsonArray()) {
            JsonObject option = wrapped.getAsJsonObject();
            if (!option.has("none")) {
                forms.add(option);
            }
        }
        return forms;
    }

    private static void checkSets(JsonObject holder, Set<String> shipped, String where,
                                  List<String> dangling) {
        for (JsonElement entry : holder.getAsJsonArray("mob_sets")) {
            String referenced = entry.getAsJsonObject().get("mob_set").getAsString();
            if (!shipped.contains(referenced)) {
                dangling.add(where + " -> " + referenced);
            }
        }
    }

    /** The checks above pass vacuously if nothing is being read. */
    @Test
    void theSweepFindsTheShippedContent() {
        org.junit.jupiter.api.Assertions.assertFalse(jsonFilesUnder(MOB_SETS).isEmpty(),
                "no shipped mob_sets were found at " + MOB_SETS);
    }

    // ---------- reading ----------

    private static JsonElement parse(Path file) {
        try (Reader reader = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not read " + file, unreadable);
        }
    }

    private static List<Path> jsonFilesUnder(String resourceDir) {
        URL url = ShippedMobSetsTest.class.getResource(resourceDir);
        if (url == null) {
            return org.junit.jupiter.api.Assertions.fail("no shipped content at " + resourceDir);
        }
        try (Stream<Path> paths = Files.walk(Paths.get(url.toURI()))) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (IOException | URISyntaxException unreadable) {
            return org.junit.jupiter.api.Assertions.fail("could not walk " + resourceDir + ": " + unreadable);
        }
    }
}
