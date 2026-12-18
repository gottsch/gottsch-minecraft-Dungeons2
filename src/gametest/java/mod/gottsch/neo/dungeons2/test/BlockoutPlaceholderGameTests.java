/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * Dungeons2 is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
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
package mod.gottsch.neo.dungeons2.test;

import mod.gottsch.neo.dungeons2.Dungeons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * In-game check that bedrock left in a template as block-out is skipped when the room is placed.
 * Every pool's processor list starts with a {@code minecraft:block_ignore} of bedrock; this places
 * each pooled template that still holds bedrock through its own pool element, processors and all,
 * and fails if any bedrock lands in the world. Run with {@code ./gradlew runGameTestServer}.
 *
 * @author Mark Gottschling on 12/17/2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class BlockoutPlaceholderGameTests {

    // the pooled templates that still held bedrock on Dec 17 2026
    private static final List<String> TEMPLATES = List.of(
            "rooms/classic/11x11_junction_2",
            "rooms/classic/13x13_sewer_1",
            "rooms/classic/7x13_sewer_1",
            "rooms/classic/deepslate/13x15_1",
            "rooms/classic/deepslate/13x17_alter_1",
            "rooms/classic/mud/5x5_junction_1",
            "rooms/classic/mud/5x5_junction_2",
            "rooms/classic/mud/5x5_junction_3",
            "rooms/classic/mud/5x5_junction_4",
            "rooms/classic/mud/7x9_sewer_1",
            "rooms/classic/mud/hallway/5x11_hallway_1",
            "rooms/classic/mud/hallway/5x11_hallway_2",
            "rooms/classic/mud/hallway/5x17_hallway_1",
            "rooms/classic/mud/hallway/7x15_timber_hallway_1",
            "rooms/classic/mud/hallway/7x17_hallway_1",
            "transitions/classic/sewer_bottom_1",
            "transitions/classic/sewer_top_1");

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(BlockoutPlaceholderGameTests.class);
    }

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        for (int i = 0; i < TEMPLATES.size(); i++) {
            String template = TEMPLATES.get(i);
            int x = 6000 + i * 64;
            tests.add(new TestFunction("dungeons2", "dungeons2.no_bedrock_" + template.replace('/', '_'),
                    "dungeons2:test/empty", Rotation.NONE, 400, 0, true, helper -> {
                        place(helper, template, x);
                        helper.succeed();
                    }));
        }
        return tests;
    }

    private static void place(GameTestHelper h, String template, int x) {
        ServerLevel level = h.getLevel();
        String id = Dungeons.MOD_ID + ":" + template;
        StructurePoolElement element = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                .stream()
                .flatMap(pool -> pool.getShuffledTemplates(RandomSource.create(0)).stream())
                // SinglePoolElement keeps its template id private; its toString names it.
                .filter(e -> e.toString().contains("[" + id + "]"))
                .findFirst().orElse(null);
        if (element == null) {
            h.fail("no pool places " + id);
            return;
        }

        StructureTemplateManager templates = level.getStructureManager();
        BlockPos pos = new BlockPos(x, -40, 6000);
        BoundingBox box = element.getBoundingBox(templates, pos, Rotation.NONE);
        // the game-test world is kept between runs, so clear what an earlier run left here
        BlockPos.betweenClosedStream(box).forEach(p ->
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
        boolean placed = element.place(templates, level, level.structureManager(),
                level.getChunkSource().getGenerator(), pos, pos, Rotation.NONE, box,
                RandomSource.create(x), LiquidSettings.APPLY_WATERLOGGING, false);
        if (!placed) {
            h.fail(id + " was not placed");
            return;
        }

        long bedrock = BlockPos.betweenClosedStream(box)
                .filter(p -> level.getBlockState(p).is(Blocks.BEDROCK)).count();
        if (bedrock > 0) {
            h.fail(id + " placed " + bedrock + " bedrock in " + box);
            return;
        }
        Dungeons.LOGGER.info("[gametest] {} placed with no bedrock ({})", id, box);
    }
}
