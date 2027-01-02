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
package mod.gottsch.forge.dungeons2.core.world.structure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A left/right large brick has a {@code facing}: it is half of one long brick, and the direction is
 * what makes the halves meet. {@code minecraft:rule} writes a fixed state, so a mossy half it places
 * always faces north. Only {@code dungeons2:aging} and {@code dungeons2:surface_aging} carry the
 * direction across.
 *
 * <p>These bricks sat in {@code minecraft:rule} from 2026-08-05 to 2026-12-29 on the belief that they
 * were plain cubes, and nothing failed. Every list on disk is swept here.</p>
 *
 * @author Mark Gottschling on 12/29/2026
 */
class LargeBrickDirectionTest {

    private static final Path LISTS =
            Path.of("src/main/resources/data/dungeons2/worldgen/processor_list");

    private static final Pattern LARGE_HALF = Pattern.compile(".*:(\\w+_)?(left|right)_large_\\w*brick");

    @Test
    void noRuleLeavesALargeBrickFacingNorth() throws Exception {
        List<String> lost = new ArrayList<>();
        int lists = 0;
        try (Stream<Path> files = Files.list(LISTS)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                lists++;
                List<JsonObject> ruleProcessors = ruleProcessors(file);
                for (int i = 0; i < ruleProcessors.size(); i++) {
                    for (var element : ruleProcessors.get(i).getAsJsonArray("rules")) {
                        JsonObject rule = element.getAsJsonObject();
                        JsonObject state = rule.getAsJsonObject("output_state");
                        String output = state.get("Name").getAsString();
                        if (LARGE_HALF.matcher(output).matches()
                                && !alwaysReplaced(output, probability(rule), ruleProcessors, i + 1)) {
                            lost.add(file.getFileName() + " -> " + output);
                        }
                    }
                }
            }
        }
        assertFalse(lists == 0, "no processor lists found under " + LISTS);
        assertTrue(lost.isEmpty(), "minecraft:rule drops the brick's facing, so its halves stop"
                + " meeting on any wall that does not face north. Use dungeons2:aging or"
                + " dungeons2:surface_aging: " + lost);
    }

    /**
     * Whether the next rule processor to take {@code block} takes every one of them, so it never
     * reaches the world. Each {@code minecraft:rule} seeds its random from the position alone, so the
     * roll that placed the block (under {@code p}) comes up again, and a chance of at least {@code p}
     * always hits. The entrance list relies on this: its mossy bricks all go on to mossy cobblestone.
     */
    private static boolean alwaysReplaced(String block, double p, List<JsonObject> processors, int from) {
        for (JsonObject processor : processors.subList(from, processors.size())) {
            for (var element : processor.getAsJsonArray("rules")) {
                JsonObject rule = element.getAsJsonObject();
                JsonObject input = rule.getAsJsonObject("input_predicate");
                if (input.has("block") && block.equals(input.get("block").getAsString())) {
                    return probability(rule) >= p;
                }
            }
        }
        return false;
    }

    private static double probability(JsonObject rule) {
        JsonObject input = rule.getAsJsonObject("input_predicate");
        return input.has("probability") ? input.get("probability").getAsDouble() : 1.0;
    }

    private static List<JsonObject> ruleProcessors(Path file) throws Exception {
        List<JsonObject> out = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(file)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("processors")) {
                JsonObject processor = element.getAsJsonObject();
                if ("minecraft:rule".equals(processor.get("processor_type").getAsString())) {
                    out.add(processor);
                }
            }
        }
        return out;
    }
}
