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
import mod.gottsch.forge.dungeonblocks.core.block.SquareTapestryBlock;
import mod.gottsch.forge.dungeonblocks.core.block.TapestryBlock;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A tapestry marker becomes one whole tapestry of its own size, whichever way the room is turned.
 *
 * @author Mark Gottschling on 12/29/2026
 */
class TapestryMarkerProcessorTest {

    private static final List<String> SHIPPED = List.of(
            "classic_weathering", "classic_mud_weathering", "classic_deepslate_weathering",
            "classic_entrance_weathering", "classic_mine_weathering", "classic_boss_weathering_small",
            "classic_boss_weathering_medium", "classic_boss_weathering_large");

    private static TapestryBlock wide;
    private static TapestryBlock square;

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ((MappedRegistry<Block>) BuiltInRegistries.BLOCK).unfreeze();
        wide = new TapestryBlock(BlockBehaviour.Properties.of());
        square = new SquareTapestryBlock(BlockBehaviour.Properties.of());
    }

    private static JsonElement json(String path) throws Exception {
        try (InputStream in = TapestryMarkerProcessorTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    /** The one processor {@code list} ships for {@code marker}. */
    private static JsonObject shipped(String list, String marker) throws Exception {
        JsonObject found = null;
        for (JsonElement element : json("/data/dungeons2/worldgen/processor_list/" + list + ".json")
                .getAsJsonObject().getAsJsonArray("processors")) {
            JsonObject processor = element.getAsJsonObject();
            if ("dungeons2:tapestries".equals(processor.get("processor_type").getAsString())
                    && marker.equals(processor.get("marker_block").getAsString())) {
                assertNull(found, list + " has two for " + marker);
                found = processor;
            }
        }
        assertNotNull(found, list + " leaves " + marker + " on the wall");
        return found;
    }

    /** The column count its blockstate file has, which is the tapestry's width. */
    private static int width(String block) throws Exception {
        ResourceLocation id = new ResourceLocation(block);
        Set<String> columns = new HashSet<>();
        for (String variant : json("/assets/" + id.getNamespace() + "/blockstates/" + id.getPath() + ".json")
                .getAsJsonObject().getAsJsonObject("variants").keySet()) {
            columns.add(variant.split(",")[0]);
        }
        return columns.size();
    }

    /** The wrong size would hang with its columns muddled, and fall. */
    @Test
    void everyListOffersOnlyTapestriesOfTheMarkersSize() throws Exception {
        for (String list : SHIPPED) {
            for (String marker : List.of("dungeons2:tapestry_marker", "dungeons2:square_tapestry_marker")) {
                int width = marker.contains("square") ? 3 : 4;
                assertEquals(width, width(marker));
                JsonObject processor = shipped(list, marker);
                Set<String> offered = new HashSet<>();
                for (JsonElement entry : processor.getAsJsonArray("tapestries")) {
                    String block = entry.getAsJsonObject().get("block").getAsString();
                    assertEquals(width, width(block), list + ": " + block + " in place of " + marker);
                    assertTrue(offered.add(block), list + " lists " + block + " twice");
                }
                TapestryMarkerProcessor decoded = TapestryMarkerProcessor.codec(() -> null)
                        .parse(JsonOps.INSTANCE, processor).getOrThrow(false, message -> { });
                Set<String> drawn = new HashSet<>();
                for (int x = 0; x < 2000; x++) {
                    drawn.add(decoded.draw(new BlockPos(x, 40, -7)).toString());
                }
                assertEquals(offered, drawn, list + " draws every tapestry it lists");
            }
        }
    }

    /** All the parts of one marker draw from one position, or the wall is a patchwork. */
    @Test
    void everyPartOfAMarkerSharesOneOriginHoweverTheRoomIsTurned() {
        BlockPos piece = new BlockPos(-145, 40, 263);
        BlockPos pivot = new BlockPos(3, 0, 5);
        for (TapestryBlock marker : List.of(wide, square)) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (Rotation rotation : Rotation.values()) {
                    StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setRotationPivot(pivot);
                    BlockPos first = new BlockPos(7, 2, 4);
                    Set<BlockPos> origins = new HashSet<>();
                    for (int c = 0; c < marker.width(); c++) {
                        for (int r = 0; r < TapestryBlock.HEIGHT; r++) {
                            BlockPos part = first.relative(facing.getCounterClockWise(), c).above(r);
                            BlockState state = marker.defaultBlockState().setValue(TapestryBlock.FACING, facing)
                                    .setValue(marker.columns(), c).setValue(TapestryBlock.ROW, r);
                            BlockPos world = StructureTemplate.calculateRelativePosition(settings, part).offset(piece);
                            origins.add(TapestryMarkerProcessor.origin(part,
                                    new StructureTemplate.StructureBlockInfo(world, state, null), settings));
                        }
                    }
                    assertEquals(Set.of(StructureTemplate.calculateRelativePosition(settings, first).offset(piece)),
                            origins, facing + " turned " + rotation);
                }
            }
        }
    }

    /** The swap keeps the part: a tapestry of the same size takes its facing, column and row. */
    @Test
    void aTapestryOfTheSameSizeKeepsEachPart() {
        for (TapestryBlock marker : List.of(wide, square)) {
            TapestryBlock tapestry = marker == wide ? new TapestryBlock(BlockBehaviour.Properties.of())
                    : new SquareTapestryBlock(BlockBehaviour.Properties.of());
            for (BlockState part : marker.getStateDefinition().getPossibleStates()) {
                assertEquals(part.getValues(), tapestry.withPropertiesOf(part).getValues());
            }
        }
    }
}
