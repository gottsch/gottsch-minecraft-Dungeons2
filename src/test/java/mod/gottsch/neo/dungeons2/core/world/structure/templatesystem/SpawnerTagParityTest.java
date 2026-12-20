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
package mod.gottsch.neo.dungeons2.core.world.structure.templatesystem;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import mod.gottsch.neo.dungeons2.core.config.MobRange;
import mod.gottsch.neo.dungeons2.core.config.SpawnerConfig;
import mod.gottsch.neo.dungeons2.core.data.BlockEntityData;
import mod.gottsch.neo.dungeons2.core.generator.dungeon.room.RoomSpawnerGenerator;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two ways a Dungeons2 spawner reaches the world must configure it identically.
 *
 * <h2>Why two ways at all</h2>
 * <p>{@link SpawnerMarkerProcessor} converts a marker block an author placed in a template; the
 * {@code spawners} room-scheme slot ({@code RoomSpawnerGenerator}) emits one into a procedurally
 * built room. They cannot share the code that builds the block-entity data: the processor hands
 * vanilla a real {@link CompoundTag} with typed puts, while the procedural side travels as
 * {@code BlockEntityData}'s stringified key/values and is parsed back by
 * {@code DungeonPiece.applyBlockEntity}. Two encodings of one shape.</p>
 *
 * <p>Which makes drift between them cheap and invisible: rename a field on one side and the spawners
 * from <em>that</em> source silently stop reading their mob set, while the others keep working.
 * There is no in-game symptom to notice, because a spawner that does nothing looks like a room that
 * never had one. This is the check that would notice.</p>
 *
 * @author Mark Gottschling on Aug 17, 2026
 */
class SpawnerTagParityTest {

    private static final String MOB_SET = "dungeons2:classic_vermin";
    private static final int FLOOR_INDEX = 2;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** The processor's tag, for a marker configured exactly as the scheme slot below is. */
    private static CompoundTag authoredTag() {
        return new SpawnerMarkerProcessor(Identifier.parse(MOB_SET),
                SpawnerMarkerProcessor.DEFAULT_MARKER_BLOCK, 8.0D).spawnerTag();
    }

    private static BlockEntityData proceduralData() {
        SpawnerConfig config = new SpawnerConfig(1, 1, 1, 3, 8.0D,
                List.of(new SpawnerConfig.MobSetEntry(MOB_SET, 1)));
        return RoomSpawnerGenerator.spawnerData(config, MOB_SET, FLOOR_INDEX, "classic");
    }

    @Test
    void bothSidesNameTheSameBlockEntityType() {
        assertEquals(authoredTag().getStringOr("id", ""), proceduralData().getType());
    }

    @Test
    void bothSidesWriteTheSameFields() {
        CompoundTag authored = authoredTag();
        Set<String> authoredFields = new java.util.TreeSet<>(authored.keySet());
        authoredFields.remove("id"); // carried by BlockEntityData's type, not its data map

        Set<String> proceduralFields = new java.util.TreeSet<>(proceduralData().getData().keySet());
        // floorIndex and motif are the deliberate asymmetry -- see theAuthoredPathCannotKnowItsFloor.
        proceduralFields.remove("floorIndex");
        proceduralFields.remove("motif");

        assertEquals(authoredFields, proceduralFields,
                "the two spawner sources have drifted apart on which fields they set");
    }

    @Test
    void bothSidesWriteTheSameValues() {
        CompoundTag authored = authoredTag();
        Map<String, String> procedural = proceduralData().getData();
        assertEquals(authored.getStringOr("mobSetName", ""), procedural.get("mobSetName"));
        assertEquals(authored.getIntOr("minMobs", 0), Integer.parseInt(procedural.get("minMobs")));
        assertEquals(authored.getIntOr("maxMobs", 0), Integer.parseInt(procedural.get("maxMobs")));
        assertEquals(authored.getDoubleOr("proximity", 0D),
                Double.parseDouble(procedural.get("proximity")));
    }

    /**
     * <strong>The one field the two paths cannot agree on, and it is not a defect.</strong> A
     * structure processor runs while vanilla places a jigsaw pool element; nothing in that call
     * chain knows which floor of which dungeon the element belongs to, because the dungeon's own
     * planner is not involved in placing it. So an authored template's spawner carries no floor
     * index and reads {@code DungeonSpawnerBlockEntity.UNKNOWN_FLOOR}.
     *
     * <p><strong>Consequence for Enemy Echelons scaling:</strong> an authored spawner scales with
     * depth only when its marker STATES {@code floorIndex} and {@code motif} (2026-09-24, see
     * {@code SpawnerMarkerProcessorTest}). That is a fixed number chosen by the author, not the floor
     * the room lands on. A marker that states nothing still produces no floor, which is what this
     * test pins. The procedural side carries {@code motif} beside {@code floorIndex} and is excluded
     * for the same reason.</p>
     */
    @Test
    void theAuthoredPathCannotKnowItsFloor() {
        assertEquals(FLOOR_INDEX, Integer.parseInt(proceduralData().getData().get("floorIndex")));
        assertEquals("classic", proceduralData().getData().get("motif"));
        org.junit.jupiter.api.Assertions.assertFalse(authoredTag().contains("floorIndex"),
                "the marker processor grew a floorIndex -- if that is deliberate, this test and the"
                        + " field-parity one above both need revisiting");
    }

    /**
     * The processor's defaults and the scheme slot's defaults are declared in two files. An author
     * who sets neither should get the same spawner either way.
     *
     * <p><strong>Proximity is no longer among them.</strong> 2026-09-03: both sides now require the
     * key, so there is no pair of defaults left to disagree. What replaces the old assertion is
     * {@link #neitherSideWillInventAProximity} below &mdash; the property that actually matters is
     * that neither route can produce a spawner whose trigger distance nobody wrote down.</p>
     */
    @Test
    void theTuningDefaultsAgree() {
        // The processor's defaults live in its codec, so they have to be reached through a decode
        // of the minimal authoring form -- naming a set, plus the one key that is now required.
        JsonObject minimal = new JsonObject();
        minimal.addProperty("mob_set", MOB_SET);
        minimal.addProperty("proximity", 12.0D);
        CompoundTag authored = SpawnerMarkerProcessor.codec(() -> null)
                .codec().parse(JsonOps.INSTANCE, minimal)
                .getOrThrow(error -> {
                    throw new AssertionError("the processor's own minimal form no longer decodes: "
                            + error);
                })
                .spawnerTag();

        // mobRange(), not minMobs(): the record component answers "what did the author write"
        // and is deliberately EMPTY here, because a slot stating no count defers to the set.
        SpawnerConfig defaults = new SpawnerConfig(MOB_SET, 12.0D);
        MobRange range = defaults.mobRange(Identifier.parse(MOB_SET));
        assertEquals(authored.getIntOr("minMobs", 0), range.min());
        assertEquals(authored.getIntOr("maxMobs", 0), range.max());
    }

    /**
     * Neither route may fall back to a built-in trigger distance.
     *
     * <p>This is the parity that took over from the old defaults-agree assertion, and it is worth
     * asserting on both sides at once: the failure it guards against is one route quietly regrowing
     * a default while the other keeps requiring the key, which is exactly how the two encodings
     * drifted before.</p>
     */
    @Test
    void neitherSideWillInventAProximity() {
        JsonObject noProximity = new JsonObject();
        noProximity.addProperty("mob_set", MOB_SET);
        assertTrue(SpawnerMarkerProcessor.codec(() -> null)
                        .codec().parse(JsonOps.INSTANCE, noProximity).error().isPresent(),
                "the marker processor grew a proximity default again");

        assertTrue(SpawnerConfig.CODEC
                        .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"min_count\":1}"))
                        .error().isPresent(),
                "the scheme slot grew a proximity default again");
    }
}
