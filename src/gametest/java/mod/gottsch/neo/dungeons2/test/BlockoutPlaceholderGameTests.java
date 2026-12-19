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

import java.util.function.Consumer;
import java.util.Map;
import java.util.LinkedHashMap;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import mod.gottsch.neo.dungeons2.Dungeons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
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
@EventBusSubscriber(modid = Dungeons.MOD_ID)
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
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> tests().forEach((name, test) -> registry.register(
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, name), test)));
    }

    @SubscribeEvent
    public static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "blockout"));
        tests().keySet().forEach(name -> {
            Identifier id = Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, name);
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "test/empty"),
                            400, 0, true, Rotation.NONE, false, 1, 1, true, 4)));
        });
    }

    /** Test name (its path under dungeons2:) to test, one per template. */
    private static Map<String, Consumer<GameTestHelper>> tests() {
        Map<String, Consumer<GameTestHelper>> tests = new LinkedHashMap<>();
        for (int i = 0; i < TEMPLATES.size(); i++) {
            String template = TEMPLATES.get(i);
            int x = 6000 + i * 64;
            tests.put("no_bedrock_" + template.replace('/', '_'), helper -> {
                place(helper, template, x);
                helper.succeed();
            });
        }
        return tests;
    }

    private static void place(GameTestHelper h, String template, int x) {
        ServerLevel level = h.getLevel();
        String id = Dungeons.MOD_ID + ":" + template;
        StructurePoolElement element = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL)
                .stream()
                .flatMap(pool -> pool.getShuffledTemplates(RandomSource.create(0)).stream())
                // SinglePoolElement keeps its template id private; its toString names it.
                .filter(e -> e.toString().contains("[" + id + "]"))
                .findFirst().orElse(null);
        if (element == null) {
            throw h.assertionException(Component.literal("no pool places " + id));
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
            throw h.assertionException(Component.literal(id + " was not placed"));
        }

        long bedrock = BlockPos.betweenClosedStream(box)
                .filter(p -> level.getBlockState(p).is(Blocks.BEDROCK)).count();
        if (bedrock > 0) {
            throw h.assertionException(Component.literal(id + " placed " + bedrock + " bedrock in " + box));
        }
        Dungeons.LOGGER.info("[gametest] {} placed with no bedrock ({})", id, box);
    }
}
