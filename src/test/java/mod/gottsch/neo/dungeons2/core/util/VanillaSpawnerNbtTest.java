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
package mod.gottsch.neo.dungeons2.core.util;

import mod.gottsch.neo.gottschcore.mobset.MobSetData;
import mod.gottsch.neo.gottschcore.mobset.WeightedMob;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.SpawnData;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The mob-set &rarr; vanilla {@code minecraft:spawner} conversion.
 *
 * <p>Every assertion here is about text that has to survive a parser, so they all round-trip
 * through {@code TagParser} rather than comparing strings: a builder that emits plausible-looking
 * SNBT which does not parse would produce a spawner with vanilla's own defaults &mdash; a pig cage
 * in a dungeon &mdash; and string equality would not notice.</p>
 */
class VanillaSpawnerNbtTest {

    private static final Identifier SET = Identifier.fromNamespaceAndPath("dungeons2", "classic_vermin");

    private static MobSetData set(WeightedMob... mobs) {
        return new MobSetData(SET, "classic", 2, 4, List.of(mobs), false);
    }

    private static WeightedMob mob(String id, int weight) {
        return new WeightedMob(Identifier.parse(id), weight);
    }

    @Test
    void spawnDataParsesToTheEntityVanillaReads() throws Exception {
        CompoundTag tag = TagParser.parseCompoundFully(VanillaSpawnerNbt.spawnData("dungeons2:rat"));
        assertEquals("dungeons2:rat",
                tag.getCompoundOrEmpty("entity").getStringOr("id", ""),
                "vanilla reads the mob at SpawnData.entity.id -- any other shape shows a pig");
    }

    /**
     * The trap this whole channel exists for. {@code SpawnPotentials} is a <strong>list</strong>,
     * and {@code TagParser.parseTag} only accepts a compound, so the value has to be wrapped to be
     * parsed at all. If this ever became a compound, both routes would still "work" right up until
     * vanilla ignored it.
     */
    @Test
    void spawnPotentialsIsAListAndNeedsTheWrapToParse() {
        String snbt = VanillaSpawnerNbt.spawnPotentials(List.of(mob("dungeons2:rat", 10)));

        assertThrows(Exception.class, () -> TagParser.parseCompoundFully(snbt),
                "a bare list must NOT parse as a compound -- if it does, the wrap is pointless"
                        + " and the reason for DungeonPiece#parseNbtValue has been lost");

        Tag wrapped = assertDoesNotThrowValue(snbt);
        assertInstanceOf(ListTag.class, wrapped, "SpawnPotentials must stay a list");
    }

    private static Tag assertDoesNotThrowValue(String snbt) {
        try {
            return TagParser.parseCompoundFully("{v:" + snbt + "}").get("v");
        } catch (Exception e) {
            throw new AssertionError("the wrap-and-unwrap trick failed to parse: " + snbt, e);
        }
    }

    @Test
    void everyMobInTheSetReachesThePotentialsWithItsWeight() {
        String snbt = VanillaSpawnerNbt.spawnPotentials(
                List.of(mob("dungeons2:rat", 10), mob("dungeons2:giant_rat", 3)));
        ListTag potentials = (ListTag) assertDoesNotThrowValue(snbt);

        assertEquals(2, potentials.size(), "the whole set maps across, not just the drawn mob");
        CompoundTag first = potentials.getCompoundOrEmpty(0);
        assertEquals(10, first.getIntOr("weight", 0));
        assertEquals("dungeons2:rat",
                first.getCompoundOrEmpty("data").getCompoundOrEmpty("entity").getStringOr("id", ""));
        assertEquals(3, potentials.getCompoundOrEmpty(1).getIntOr("weight", 0));
    }

    /**
     * Zero-weighted mobs are dropped rather than passed through: vanilla accepts them into its
     * weighted list and then never draws them, so a wholly zero-weighted set would build a cage
     * that looks configured and spawns nothing.
     */
    @Test
    void zeroAndNegativeWeightsAreDropped() {
        assertEquals(1, VanillaSpawnerNbt.usableMobs(
                set(mob("dungeons2:rat", 10), mob("dungeons2:giant_rat", 0))).size());
        assertTrue(VanillaSpawnerNbt.usableMobs(
                        set(mob("dungeons2:rat", 0), mob("dungeons2:giant_rat", -1))).isEmpty(),
                "an entirely un-drawable set must read as unusable, so the caller places nothing");
    }

    @Test
    void anEmptyOrNullSetIsUnusableRatherThanThrowing() {
        assertTrue(VanillaSpawnerNbt.usableMobs(null).isEmpty());
        assertTrue(VanillaSpawnerNbt.usableMobs(set()).isEmpty());
    }

    /** The scalars ride the existing flat channel, so they must all be plain integers. */
    @Test
    void tuningIsAllIntegersAndClampsSpawnCount() {
        var tuning = VanillaSpawnerNbt.tuning(3);
        tuning.forEach((key, value) -> assertDoesNotThrowInt(key, value));
        assertEquals("3", tuning.get(VanillaSpawnerNbt.SPAWN_COUNT));

        assertEquals("1", VanillaSpawnerNbt.tuning(0).get(VanillaSpawnerNbt.SPAWN_COUNT),
                "a SpawnCount of 0 is a cage that ticks forever and produces nothing");
        assertEquals("1", VanillaSpawnerNbt.tuning(-5).get(VanillaSpawnerNbt.SPAWN_COUNT));
    }

    private static void assertDoesNotThrowInt(String key, String value) {
        try {
            Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new AssertionError("tuning value '" + key + "' is not an int: " + value, e);
        }
    }

    /**
     * Checked against vanilla's own {@code SpawnData.CODEC}, not against the key name: the rule only
     * works if vanilla decodes a {@code CustomSpawnRules} out of it, and its ranges must cover 0..15.
     */
    @Test
    void ignoreLightDecodesToVanillaCustomRulesCoveringEveryLightLevel() throws Exception {
        SpawnData lit = SpawnData.CODEC.parse(NbtOps.INSTANCE,
                TagParser.parseCompoundFully(VanillaSpawnerNbt.spawnData("dungeons2:rat", true)))
                .result().orElseThrow();
        SpawnData.CustomSpawnRules rules = lit.getCustomSpawnRules().orElseThrow();
        for (int light = 0; light <= 15; light++) {
            assertTrue(rules.blockLightLimit().isValueInRange(light), "block light " + light);
            assertTrue(rules.skyLightLimit().isValueInRange(light), "sky light " + light);
        }
        assertEquals(1, lit.getEntityToSpawn().size(),
                "the entity tag must stay `id` alone, or vanilla skips finalizeSpawn");
    }

    @Test
    void withoutIgnoreLightThereAreNoCustomRules() throws Exception {
        SpawnData plain = SpawnData.CODEC.parse(NbtOps.INSTANCE,
                TagParser.parseCompoundFully(VanillaSpawnerNbt.spawnData("dungeons2:rat")))
                .result().orElseThrow();
        assertTrue(plain.getCustomSpawnRules().isEmpty(),
                "absent rules is what sends vanilla to the mob's own spawn predicate");
    }

    /** Every potential, not just the shown mob -- otherwise the cage ignores light exactly once. */
    @Test
    void ignoreLightReachesEveryPotential() {
        ListTag potentials = (ListTag) assertDoesNotThrowValue(VanillaSpawnerNbt.spawnPotentials(
                List.of(mob("dungeons2:rat", 10), mob("dungeons2:giant_rat", 3)), true));
        for (int i = 0; i < potentials.size(); i++) {
            CompoundTag data = potentials.getCompoundOrEmpty(i).getCompoundOrEmpty("data");
            assertTrue(data.contains("custom_spawn_rules"), "potential " + i);
            assertEquals(1, data.getCompoundOrEmpty("entity").size());
        }
    }

    /** The whole tag, assembled the way both routes assemble it, has to be readable by vanilla. */
    @Test
    void theAssembledTagCarriesEverythingVanillaNeeds() throws Exception {
        List<WeightedMob> mobs =
                VanillaSpawnerNbt.usableMobs(set(mob("dungeons2:rat", 10), mob("dungeons2:giant_rat", 3)));

        CompoundTag tag = new CompoundTag();
        tag.put(VanillaSpawnerNbt.SPAWN_DATA,
                TagParser.parseCompoundFully(VanillaSpawnerNbt.spawnData("dungeons2:rat")));
        tag.put(VanillaSpawnerNbt.SPAWN_POTENTIALS,
                assertDoesNotThrowValue(VanillaSpawnerNbt.spawnPotentials(mobs)));
        VanillaSpawnerNbt.tuning(2).forEach((k, v) -> tag.putInt(k, Integer.parseInt(v)));

        assertNotNull(tag.getCompoundOrEmpty(VanillaSpawnerNbt.SPAWN_DATA));
        assertEquals(2, tag.getListOrEmpty(VanillaSpawnerNbt.SPAWN_POTENTIALS).size());
        assertEquals(2, tag.getIntOr(VanillaSpawnerNbt.SPAWN_COUNT, 0));
        assertEquals(VanillaSpawnerNbt.DEFAULT_REQUIRED_PLAYER_RANGE,
                tag.getIntOr(VanillaSpawnerNbt.REQUIRED_PLAYER_RANGE, 0));
    }
}
