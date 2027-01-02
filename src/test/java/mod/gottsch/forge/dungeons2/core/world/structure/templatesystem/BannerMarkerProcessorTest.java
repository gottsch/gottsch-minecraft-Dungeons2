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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import mod.gottsch.forge.dungeonblocks.core.block.DungeonBannerBlock;
import mod.gottsch.forge.dungeonblocks.core.block.PennantBlock;
import mod.gottsch.forge.dungeons2.core.block.BannerMarkerBlock;
import mod.gottsch.forge.dungeons2.core.block.PennantMarkerBlock;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A room's banner and pennant markers become one design, whole, and a marker's own options win.
 *
 * @author Mark Gottschling on 01/02/2027
 */
class BannerMarkerProcessorTest {

    private static final List<String> SHIPPED = List.of(
            "classic_weathering", "classic_mud_weathering", "classic_deepslate_weathering",
            "classic_entrance_weathering", "classic_mine_weathering", "classic_boss_weathering_small",
            "classic_boss_weathering_medium", "classic_boss_weathering_large");

    private static BannerMarkerBlock banner;
    private static PennantMarkerBlock pennant;
    /** Stand-ins for Dungeon Blocks' own, made as they are asked for. */
    private static final Map<ResourceLocation, Block> MADE = new HashMap<>();

    @BeforeAll
    @SuppressWarnings("unchecked")
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ((MappedRegistry<Block>) BuiltInRegistries.BLOCK).unfreeze();
        banner = new BannerMarkerBlock(BlockBehaviour.Properties.of());
        pennant = new PennantMarkerBlock(BlockBehaviour.Properties.of());
    }

    private static Block block(ResourceLocation id) {
        return MADE.computeIfAbsent(id, key -> key.getPath().endsWith("_pennant")
                ? new PennantBlock(BlockBehaviour.Properties.of())
                : key.getPath().endsWith("_banner") ? new DungeonBannerBlock(BlockBehaviour.Properties.of())
                : Blocks.AIR);
    }

    private static String name(StructureBlockInfo info) {
        return MADE.entrySet().stream().filter(e -> info.state().is(e.getValue())).findFirst()
                .map(e -> e.getKey().getPath()).orElse("air");
    }

    private static JsonElement json(String path) throws Exception {
        try (InputStream in = BannerMarkerProcessorTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    private static JsonObject shipped(String list) throws Exception {
        JsonObject found = null;
        for (JsonElement element : json("/data/dungeons2/worldgen/processor_list/" + list + ".json")
                .getAsJsonObject().getAsJsonArray("processors")) {
            if ("dungeons2:banners".equals(element.getAsJsonObject().get("processor_type").getAsString())) {
                assertNull(found, list + " has two");
                found = element.getAsJsonObject();
            }
        }
        assertNotNull(found, list + " leaves its banner markers on the wall");
        return found;
    }

    private static BannerMarkerProcessor processor() throws Exception {
        return BannerMarkerProcessor.codec(() -> null).parse(JsonOps.INSTANCE, shipped("classic_weathering"))
                .getOrThrow(false, message -> { });
    }

    /** A banner marker at {@code pos}, which is its upper half, and a pennant marker beside it. */
    private static List<StructureBlockInfo> wall(BlockPos pos, CompoundTag options) {
        BlockState upper = banner.defaultBlockState().setValue(DungeonBannerBlock.FACING, Direction.EAST);
        return List.of(
                new StructureBlockInfo(pos.below(), upper.setValue(DungeonBannerBlock.HALF, DoubleBlockHalf.LOWER), null),
                new StructureBlockInfo(pos, upper, options),
                new StructureBlockInfo(pos.south(2), pennant.defaultBlockState(), null),
                new StructureBlockInfo(pos.south(4), Blocks.STONE.defaultBlockState(), null));
    }

    @Test
    void everyListNamesRealBannersAndPennants() throws Exception {
        for (String list : SHIPPED) {
            JsonObject processor = shipped(list);
            BannerMarkerProcessor.codec(() -> null).parse(JsonOps.INSTANCE, processor)
                    .getOrThrow(false, message -> { });
            for (JsonElement design : processor.getAsJsonArray("designs")) {
                for (String kind : List.of("banners", "pennants")) {
                    for (JsonElement entry : design.getAsJsonObject().getAsJsonArray(kind)) {
                        ResourceLocation id = new ResourceLocation(entry.getAsJsonObject().get("block").getAsString());
                        json("/assets/" + id.getNamespace() + "/blockstates/" + id.getPath() + ".json");
                        assertTrue(id.getPath().endsWith(kind.equals("banners") ? "_banner" : "_pennant"),
                                list + ": " + id + " in " + kind);
                    }
                }
            }
        }
    }

    @Test
    void aBannerKeepsBothHalvesAndItsFacing() throws Exception {
        BannerMarkerProcessor processor = processor();
        for (int x = 0; x < 200; x++) {
            List<StructureBlockInfo> out = processor.hang(wall(new BlockPos(x, 40, -7), null),
                    new BlockPos(x, 30, -20), BannerMarkerProcessorTest::block);
            assertSame(out.get(0).state().getBlock(), out.get(1).state().getBlock());
            assertEquals(DoubleBlockHalf.LOWER, out.get(0).state().getValue(DungeonBannerBlock.HALF));
            assertEquals(DoubleBlockHalf.UPPER, out.get(1).state().getValue(DungeonBannerBlock.HALF));
            assertEquals(Direction.EAST, out.get(0).state().getValue(DungeonBannerBlock.FACING));
            assertTrue(name(out.get(2)).endsWith("_pennant"));
            assertTrue(out.get(3).state().is(Blocks.STONE));
        }
    }

    @Test
    void aRoomHangsOneDesignAndRoomsDiffer() throws Exception {
        BannerMarkerProcessor processor = processor();
        Set<String> designs = new HashSet<>();
        for (int room = 0; room < 300; room++) {
            BlockPos piece = new BlockPos(room * 16, 30, 5);
            Set<String> inRoom = new HashSet<>();
            for (int i = 0; i < 8; i++) {
                List<StructureBlockInfo> out = processor.hang(wall(piece.offset(i, 3, 0), null), piece,
                        BannerMarkerProcessorTest::block);
                inRoom.add(name(out.get(2)).replace("_pennant", ""));
                inRoom.add(name(out.get(1)).replaceAll("^(tattered|bloodstained|grimy)_banner$", "dungeon_banner")
                        .replaceAll("^(tattered|bloodstained)_|_banner$", ""));
            }
            assertEquals(1, inRoom.size(), "room " + room + " hangs " + inRoom);
            designs.addAll(inRoom);
        }
        assertEquals(Set.of("orc", "undead", "plague", "cult", "dungeon"), designs);
    }

    @Test
    void aMarkersOwnOptionsWin() throws Exception {
        BannerMarkerProcessor processor = processor();
        CompoundTag own = TagParser.parseTag("{variants:[{block:'dungeonblocks:dwarven_banner',weight:1}]}");
        CompoundTag never = TagParser.parseTag("{probability:0.0d}");
        CompoundTag wrong = TagParser.parseTag("{variants:[{block:'dungeonblocks:orc_pennant'}]}");
        for (int x = 0; x < 50; x++) {
            BlockPos pos = new BlockPos(x, 40, 3);
            assertEquals("dwarven_banner", name(processor.hang(wall(pos, own), pos, BannerMarkerProcessorTest::block).get(0)));
            List<StructureBlockInfo> bare = processor.hang(wall(pos, never), pos, BannerMarkerProcessorTest::block);
            assertTrue(bare.get(0).state().isAir() && bare.get(1).state().isAir());
            assertNotEquals("air", name(bare.get(2)));
            assertTrue(processor.hang(wall(pos, wrong), pos, BannerMarkerProcessorTest::block).get(1).state().isAir());
        }
    }
}
