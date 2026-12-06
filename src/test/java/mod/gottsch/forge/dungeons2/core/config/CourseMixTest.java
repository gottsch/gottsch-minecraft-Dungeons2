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
import mod.gottsch.forge.dungeons2.core.config.WallPatternEntry.CourseEntry;
import mod.gottsch.forge.dungeons2.core.config.WallPatternEntry.CourseMix;
import mod.gottsch.forge.dungeons2.core.generator.dungeon.room.wall.CoursesWallPatternProvider;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A course's {@code mix}: blocks broken into a band at an absolute per-cell chance, added so the
 * Catacombs bone courses read as walled-in bones rather than a printed frieze.
 *
 * @author Mark Gottschling on 11/04/2026
 */
class CourseMixTest {

    private static final Gson GSON = new Gson();

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static <A> DataResult<A> parse(Codec<A> codec, String json) {
        return codec.parse(JsonOps.INSTANCE, GSON.fromJson(json, JsonElement.class));
    }

    @Test
    void anAbsentMixIsEmpty() {
        CourseEntry course = parse(CourseEntry.CODEC, "{\"block\": \"minecraft:bone_block\"}")
                .result().orElseThrow();
        assertTrue(course.mix().isEmpty());
    }

    @Test
    void aMixDecodes() {
        CourseEntry course = parse(CourseEntry.CODEC, "{\"block\": \"minecraft:bone_block\", \"mix\": ["
                + "{\"block\": \"minecraft:tuff\", \"probability\": 0.15},"
                + "{\"block\": \"minecraft:andesite\", \"probability\": 0.15}]}")
                .result().orElseThrow();
        assertEquals(List.of(new CourseMix("minecraft:tuff", 0.15), new CourseMix("minecraft:andesite", 0.15)),
                course.mix());
    }

    /** The chances are absolute, so past 1 some of the list could never be reached: a typo. */
    @Test
    void aMixAddingUpPastOneIsRejected() {
        assertTrue(parse(CourseEntry.CODEC, "{\"block\": \"minecraft:bone_block\", \"mix\": ["
                + "{\"block\": \"minecraft:tuff\", \"probability\": 0.6},"
                + "{\"block\": \"minecraft:andesite\", \"probability\": 0.6}]}").error().isPresent());
    }

    /** Closed like every other record here: a misspelt key is an error, not a silent default. */
    @Test
    void aMixEntryWithAStrayKeyIsRejected() {
        assertTrue(parse(CourseEntry.CODEC, "{\"block\": \"minecraft:bone_block\", \"mix\": ["
                + "{\"block\": \"minecraft:tuff\", \"chance\": 0.2}]}").error().isPresent());
    }

    @Test
    void aRoleInTheMixIsResolved() {
        CourseEntry course = new CourseEntry("minecraft:bone_block", java.util.Optional.empty(),
                java.util.Optional.empty(), WallPatternEntry.CourseAnchor.BOTTOM, 0, 0,
                WallPatternEntry.CourseOrient.NONE, java.util.Map.of(), WallPatternEntry.CourseAlternate.RANDOM,
                SizeGate.UNBOUNDED, List.of(new CourseMix("$rock", 0.2)));
        assertEquals("minecraft:tuff",
                course.withRoles(role -> role.equals("rock") ? "minecraft:tuff" : role).mix().get(0).block());
    }

    /** An empty mix draws nothing, so courses authored before it existed generate as they did. */
    @Test
    void anEmptyMixConsumesNoRandomness() {
        RandomSource used = RandomSource.create(42L);
        RandomSource untouched = RandomSource.create(42L);
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();

        assertEquals(bone, CoursesWallPatternProvider.broken(bone, List.of(), used));
        assertEquals(untouched.nextLong(), used.nextLong());
    }

    /** Each entry gets its own share and the course keeps the rest. */
    @Test
    void eachEntryGetsItsOwnShare() {
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        BlockState tuff = Blocks.TUFF.defaultBlockState();
        BlockState andesite = Blocks.ANDESITE.defaultBlockState();
        List<CoursesWallPatternProvider.Mix> mix = List.of(
                new CoursesWallPatternProvider.Mix(tuff, 0.15),
                new CoursesWallPatternProvider.Mix(andesite, 0.15));

        RandomSource random = RandomSource.create(7L);
        int n = 20_000;
        int tuffs = 0;
        int andesites = 0;
        for (int i = 0; i < n; i++) {
            BlockState state = CoursesWallPatternProvider.broken(bone, mix, random);
            if (state == tuff) {
                tuffs++;
            } else if (state == andesite) {
                andesites++;
            }
        }
        assertEquals(0.15, tuffs / (double) n, 0.02);
        assertEquals(0.15, andesites / (double) n, 0.02);
    }
}
