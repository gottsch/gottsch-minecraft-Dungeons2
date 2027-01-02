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
package mod.gottsch.forge.dungeons2.core.world.structure.templatesystem;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A template's potion bottle gets a random potion unless its author gave it one.
 *
 * @author Mark Gottschling on 12/28/2026
 */
class PotionBottleProcessorTest {

    private static final List<String> SHIPPED = List.of(
            "classic_weathering", "classic_mud_weathering", "classic_deepslate_weathering",
            "classic_entrance_weathering", "classic_mine_weathering", "classic_boss_weathering_small",
            "classic_boss_weathering_medium", "classic_boss_weathering_large");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** The processor as {@code list} ships it. */
    private static PotionBottleProcessor shipped(String list) throws Exception {
        PotionBottleProcessor found = null;
        try (InputStream in = PotionBottleProcessorTest.class.getResourceAsStream(
                "/data/dungeons2/worldgen/processor_list/" + list + ".json")) {
            for (JsonElement element : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("processors")) {
                JsonObject processor = element.getAsJsonObject();
                if ("dungeons2:potion_bottles".equals(processor.get("processor_type").getAsString())) {
                    assertNull(found, list + " has two");
                    found = PotionBottleProcessor.codec(() -> null).parse(JsonOps.INSTANCE, processor)
                            .getOrThrow(false, message -> { });
                }
            }
        }
        assertNotNull(found, list + " leaves its bottles empty");
        return found;
    }

    private static CompoundTag bottle(CompoundTag effects) {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", "dungeonblocks:blue_flask");
        nbt.putInt("Tumbled", 1);
        if (effects != null) {
            nbt.put("Effects", effects);
        }
        return nbt;
    }

    private static CompoundTag potion(String id) {
        CompoundTag effects = new CompoundTag();
        effects.putString("Potion", id);
        return effects;
    }

    @Test
    void anEmptyBottleGetsAPotionThatDoesSomething() throws Exception {
        for (String list : SHIPPED) {
            PotionBottleProcessor processor = shipped(list);
            Set<String> drawn = new HashSet<>();
            for (int x = 0; x < 500; x++) {
                CompoundTag filled = processor.filled(bottle(null), new Vec3(x + 0.5D, 40.0D, -7.5D));
                assertEquals(1, filled.getInt("Tumbled"), "the rest of the bottle is kept");
                String id = filled.getCompound("Effects").getString("Potion");
                assertTrue(BuiltInRegistries.POTION.containsKey(new ResourceLocation(id)), list + ": no potion " + id);
                assertFalse(PotionUtils.getAllEffects(filled.getCompound("Effects")).isEmpty(), id);
                drawn.add(id);
            }
            assertEquals(11, drawn.size(), list + " draws every potion it lists: " + drawn);
        }
    }

    @Test
    void theSameBottleAlwaysGetsTheSamePotionAndNeighborsDiffer() throws Exception {
        PotionBottleProcessor processor = shipped("classic_weathering");
        int differ = 0;
        for (int x = 0; x < 100; x++) {
            Vec3 left = new Vec3(x + 0.25D, 40.0D, 3.5D);
            CompoundTag first = processor.filled(bottle(null), left);
            assertEquals(first, processor.filled(bottle(null), left));
            differ += first.equals(processor.filled(bottle(null), left.add(0.5D, 0.0D, 0.0D))) ? 0 : 1;
        }
        assertTrue(differ > 50, "two bottles on one block mostly differ: " + differ);
    }

    @Test
    void anAuthoredBottleIsLeftAsAuthored() throws Exception {
        PotionBottleProcessor processor = shipped("classic_weathering");
        assertNull(processor.filled(bottle(potion("minecraft:strength")), Vec3.ZERO));
        assertNull(processor.filled(bottle(potion("minecraft:water")), Vec3.ZERO), "harmless on purpose");
        CompoundTag custom = new CompoundTag();
        ListTag effects = new ListTag();
        CompoundTag effect = new CompoundTag();
        effect.putInt("Id", 1);
        effects.add(effect);
        custom.put("CustomPotionEffects", effects);
        assertNull(processor.filled(bottle(custom), Vec3.ZERO));
    }

    /** "speed" is the effect, not the potion: such a bottle would let out nothing. */
    @Test
    void aPotionThatDoesNotExistCountsAsNone() throws Exception {
        assertNotNull(shipped("classic_weathering").filled(bottle(potion("minecraft:speed")), Vec3.ZERO));
    }

    @Test
    void otherEntitiesAreLeftAlone() throws Exception {
        CompoundTag tome = new CompoundTag();
        tome.putString("id", "dungeonblocks:tome");
        assertNull(shipped("classic_weathering").filled(tome, Vec3.ZERO));
    }
}
