/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2023 Mark Gottschling (gottsch)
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
package mod.gottsch.forge.dungeons2.core.marker;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import mod.gottsch.forge.dungeons2.core.block.entity.BannerMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.ChestMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.PotMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.SarcophagusMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.SpawnerMarkerBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The marker setup screens' options: that every one a marker has is offered, and that opening and
 * saving a marker changes nothing the author did not touch.
 *
 * @author Mark Gottschling on 01/02/2027
 */
class MarkerTypeTest {

    private static final Map<MarkerType, Class<?>> ENTITIES = Map.of(
            MarkerType.SPAWNER, SpawnerMarkerBlockEntity.class,
            MarkerType.CHEST, ChestMarkerBlockEntity.class,
            MarkerType.POT, PotMarkerBlockEntity.class,
            MarkerType.SARCOPHAGUS, SarcophagusMarkerBlockEntity.class,
            MarkerType.BANNER, BannerMarkerBlockEntity.class,
            MarkerType.PENNANT, BannerMarkerBlockEntity.class);

    /** Keys inside variants and effects, not options of their own. */
    private static final Set<String> NESTED = Set.of("entity", "block", "weight", "effect", "amplifier", "duration");

    private static CompoundTag tag(String snbt) throws Exception {
        return TagParser.parseTag(snbt);
    }

    private static MarkerOption option(MarkerType type, String key) {
        return type.options().stream().filter(o -> o.key().equals(key)).findFirst().orElseThrow();
    }

    @Test
    void everyOptionAMarkerHasIsOnItsScreen() throws Exception {
        for (Map.Entry<MarkerType, Class<?>> entry : ENTITIES.entrySet()) {
            Set<String> declared = new TreeSet<>();
            for (Field field : entry.getValue().getDeclaredFields()) {
                if (Modifier.isPublic(field.getModifiers()) && Modifier.isStatic(field.getModifiers())
                        && field.getType() == String.class && !NESTED.contains(field.get(null))) {
                    declared.add((String) field.get(null));
                }
            }
            Set<String> offered = entry.getKey().options().stream().map(MarkerOption::key)
                    .collect(Collectors.toCollection(TreeSet::new));
            assertEquals(declared, offered, entry.getKey().id());
        }
    }

    @Test
    void everyOptionHasALabelAndATooltip() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/dungeons2/lang/en_us.json"))).getAsJsonObject();
        for (MarkerType type : MarkerType.values()) {
            for (MarkerType.Page page : type.pages()) {
                assertTrue(type.pages().size() == 1 || lang.has("gui.dungeons2.marker.page." + page.id()), page.id());
            }
            for (MarkerOption option : type.options()) {
                String key = "gui.dungeons2.marker." + type.id() + "." + option.key();
                assertTrue(lang.has(key), key);
                assertTrue(lang.has(key + ".tooltip"), key + ".tooltip");
            }
        }
    }

    @Test
    void anUntouchedMarkerStatesNothing() {
        for (MarkerType type : MarkerType.values()) {
            assertTrue(type.clean(new CompoundTag()).isEmpty(), type.id());
        }
    }

    /** Every marker in every shipped room, through the screen's text and back. */
    @Test
    void everyShippedMarkerSurvivesTheScreen() throws Exception {
        int seen = 0;
        List<Path> templates;
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/data/dungeons2/structures"))) {
            templates = files.filter(f -> f.toString().endsWith(".nbt")).toList();
        }
        for (Path file : templates) {
            CompoundTag root = NbtIo.readCompressed(file.toFile());
            for (var block : root.getList("blocks", 10)) {
                CompoundTag nbt = ((CompoundTag) block).getCompound("nbt");
                for (MarkerType type : MarkerType.values()) {
                    if (!nbt.getString("id").equals("dungeons2:" + type.id() + "_marker")) {
                        continue;
                    }
                    seen++;
                    CompoundTag clean = type.clean(nbt);
                    for (MarkerOption option : type.options()) {
                        assertEquals(nbt.contains(option.key()), clean.contains(option.key()),
                                file + " " + option.key());
                        assertEquals(option.format(nbt), option.format(clean), file + " " + option.key());
                    }
                }
            }
        }
        assertTrue(seen > 100, "only " + seen + " markers found");
    }

    @Test
    void offAndUnstatedStayDifferent() throws Exception {
        assertEquals(tag("{ignoreLight:0b}"), MarkerType.SPAWNER.clean(tag("{ignoreLight:0b}")));
        assertEquals("", option(MarkerType.SPAWNER, "ignoreLight").format(new CompoundTag()));
        assertFalse(MarkerType.SPAWNER.clean(tag("{boss:0b}")).contains("boss"));
    }

    @Test
    void aFloatReadsAsTyped() throws Exception {
        assertEquals("0.15", option(MarkerType.SPAWNER, "probability").format(tag("{probability:0.15f}")));
        assertEquals("20", option(MarkerType.SPAWNER, "proximity").format(tag("{proximity:20.0d}")));
    }

    @Test
    void theButtonsStepANumberWithinItsLimits() {
        MarkerOption chance = option(MarkerType.SPAWNER, "probability");
        assertEquals("1", chance.stepped("", 1));
        assertEquals("0.95", chance.stepped("1", -1));
        assertEquals("0.15", chance.stepped("0.2", -1));
        assertEquals("0", chance.stepped("0.05", -10));
        MarkerOption distance = option(MarkerType.SPAWNER, "proximity");
        assertEquals("16", distance.stepped("", -1));
        assertEquals("20", distance.stepped("10", 10));
        assertEquals("128", distance.stepped("125", 10));
    }

    @Test
    void listsReadAndWrite() throws Exception {
        MarkerOption pots = option(MarkerType.POT, "variants");
        String text = "dungeonblocks:stone_pot x3, dungeonblocks:pot";
        CompoundTag tag = new CompoundTag();
        tag.put("variants", pots.parse(text).orElseThrow());
        assertEquals(tag("{variants:[{entity:'dungeonblocks:stone_pot',weight:3},{entity:'dungeonblocks:pot',weight:1}]}"), tag);
        assertEquals(text, pots.format(tag));
        assertEquals(List.of("dungeonblocks:stone_pot", "dungeonblocks:pot"), pots.ids(text));

        MarkerOption banners = option(MarkerType.BANNER, "variants");
        tag.put("variants", banners.parse("dungeonblocks:orc_banner x2").orElseThrow());
        assertEquals(tag("{variants:[{block:'dungeonblocks:orc_banner',weight:2}]}"), tag);
        assertEquals("dungeonblocks:orc_banner x2", banners.format(tag));

        MarkerOption effects = option(MarkerType.POT, "effects");
        tag.put("effects", effects.parse("minecraft:poison 1 100, minecraft:speed").orElseThrow());
        assertEquals("minecraft:poison 1 100, minecraft:speed 0 200", effects.format(tag));
    }

    @Test
    void aWeightedListIsEditedLineByLine() {
        String text = "dungeonblocks:stone_pot x3, dungeonblocks:pot";
        List<WeightedId> pots = WeightedId.read(text);
        assertEquals(text, WeightedId.write(pots));
        assertEquals("75%", pots.get(0).share(pots));
        assertEquals(1, pots.get(1).stepped(-1).weight());
        pots.set(1, pots.get(1).stepped(1));
        pots.remove(0);
        assertEquals("dungeonblocks:pot x2", WeightedId.write(pots));
        pots.clear();
        assertEquals("", WeightedId.write(pots));
        assertTrue(WeightedId.read("").isEmpty());
    }

    @Test
    void whatCannotBeHeldIsRefused() throws Exception {
        for (String bad : List.of("1.5", "-0.1", "NaN", "half")) {
            assertFalse(option(MarkerType.SPAWNER, "probability").isValid(bad), bad);
        }
        for (String bad : List.of("2.5", "-1", "65")) {
            assertFalse(option(MarkerType.SPAWNER, "minMobs").isValid(bad), bad);
        }
        for (String bad : List.of("dungeonblocks:pot 3", "dungeonblocks:pot x0", "Not An Id", ",")) {
            assertFalse(option(MarkerType.POT, "variants").isValid(bad), bad);
        }
        assertFalse(option(MarkerType.SPAWNER, "mobSetName").isValid("Classic Undead"));
        assertTrue(MarkerType.SPAWNER.clean(tag("{minMobs:900,Items:[],proximity:'x'}")).isEmpty());
    }
}
