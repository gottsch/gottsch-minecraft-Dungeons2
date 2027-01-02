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
package mod.gottsch.forge.dungeons2.core.world.structure.templatesystem;

import mod.gottsch.forge.dungeons2.core.config.SpawnerConfig;
import mod.gottsch.forge.dungeons2.core.marker.SpawnerPool;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The marker setup screen says what a spawner marker will release. That answer is worked out on the
 * client, apart from the processor that really decides, so this holds the two together.
 *
 * @author Mark Gottschling on 01/02/2027
 */
class MarkerProcessorPreviewTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Optional<ResourceLocation> set(String name) {
        return Optional.of(new ResourceLocation("test", name));
    }

    private static SpawnerMarkerProcessor processor(boolean parts) {
        return new SpawnerMarkerProcessor(new ResourceLocation("test", "pool"),
                parts ? set("boss") : Optional.empty(), Optional.empty(),
                parts ? set("escort") : Optional.empty(), parts ? set("ranged") : Optional.empty(),
                SpawnerMarkerProcessor.DEFAULT_MARKER_BLOCK, 16, 1.0F, SpawnerConfig.Kind.PROXIMITY, false,
                parts ? Map.of("mage", new ResourceLocation("test", "mages")) : Map.of());
    }

    @Test
    void theScreenAgreesWithTheProcessor() throws Exception {
        for (boolean parts : new boolean[] {true, false}) {
            SpawnerMarkerProcessor processor = processor(parts);
            SpawnerPool pool = processor.describe(new ResourceLocation("test", "list"));
            for (int bits = 0; bits < 64; bits++) {
                CompoundTag marker = new CompoundTag();
                List<String> keys = List.of("boss:1b", "escort:1b", "ranged_escort:1b", "role:mage",
                        "mobSetName:'test:own'", "role:cook");
                StringBuilder snbt = new StringBuilder();
                for (int i = 0; i < keys.size(); i++) {
                    if ((bits & 1 << i) != 0) {
                        marker.merge(TagParser.parseTag("{" + keys.get(i) + "}"));
                        snbt.append(keys.get(i)).append(' ');
                    }
                }
                StructureTemplate.StructureBlockInfo info = new StructureTemplate.StructureBlockInfo(
                        BlockPos.ZERO, Blocks.STONE.defaultBlockState(), marker);
                assertEquals(processor.resolveMobSet(info, SpawnerMarkerProcessor.Overrides.of(info)).toString(),
                        pool.resolve(marker).mobSet(), "parts=" + parts + " " + snbt);
            }
        }
    }
}
