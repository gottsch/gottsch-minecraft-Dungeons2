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
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import mod.gottsch.neo.dungeons2.Dungeons;
import mod.gottsch.neo.dungeons2.core.integration.TreasureIntegration;
import mod.gottsch.neoforge.treasure2.core.cache.TreasureChestCache;
import mod.gottsch.neoforge.treasure2.core.cache.data.TreasureChestCacheData;
import mod.gottsch.neoforge.treasure2.core.rarity.TreasureRarities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import java.util.Set;

/**
 * In-game check that each classic boss room asks Treasure2 for a real chest. The boss room's
 * {@code treasure: true} chest marker goes through {@link TreasureIntegration}, which unit tests
 * can't reach: they run without Treasure2. Run with {@code ./gradlew runGameTestServer}. Dev runs
 * only, never in the jar.
 *
 * <p>Each test places the boss room's pool element, with its processors, well away from the test
 * area, then checks that a Treasure2 chest stands in the room, that Treasure2 cached it with a
 * dimension (so {@code finalizeChest} ran), and that its rarity is one the tier's processor list
 * allows.</p>
 *
 * @author Mark Gottschling on 12/15/2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID)
public class TreasureBossRoomGameTests {

    private record Tier(String name, int x, Set<String> rarities) {}

    // the rarities each tier's classic_boss_weathering_<tier> processor list allows
    private static final List<Tier> TIERS = List.of(
            new Tier("small", 4000, Set.of("treasure2:rare", "treasure2:epic")),
            new Tier("medium", 4400, Set.of("treasure2:epic", "treasure2:legendary")),
            new Tier("large", 4800, Set.of("treasure2:legendary", "treasure2:mythical")));

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> tests().forEach((name, test) -> registry.register(
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, name), test)));
    }

    @SubscribeEvent
    public static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "treasure2"));
        tests().keySet().forEach(name -> {
            Identifier id = Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, name);
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "test/empty"),
                            400, 0, true, Rotation.NONE, false, 1, 1, true, 4)));
        });
    }

    /** Test name (its path under dungeons2:) to test, one per boss tier. */
    private static Map<String, Consumer<GameTestHelper>> tests() {
        Map<String, Consumer<GameTestHelper>> tests = new LinkedHashMap<>();
        for (Tier tier : TIERS) {
            tests.put("treasure2_boss_chest_" + tier.name(), helper -> {
                bossRoom(helper, tier);
                helper.succeed();
            });
        }
        return tests;
    }

    private static void bossRoom(GameTestHelper h, Tier tier) {
        check(h, TreasureIntegration.isLoaded(), "Treasure2 is not loaded in the game test server");
        ServerLevel level = h.getLevel();

        ResourceKey<StructureTemplatePool> key = ResourceKey.create(Registries.TEMPLATE_POOL,
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "end_rooms/classic/" + tier.name() + "/normal"));
        StructureTemplatePool pool = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL)
                .getOrThrow(key).value();
        RandomSource random = RandomSource.create(tier.x());
        StructurePoolElement element = pool.getShuffledTemplates(random).get(0);

        StructureTemplateManager templates = level.getStructureManager();
        BlockPos pos = new BlockPos(tier.x(), -40, 4000);
        BoundingBox box = element.getBoundingBox(templates, pos, Rotation.NONE);
        boolean placed = element.place(templates, level, level.structureManager(),
                level.getChunkSource().getGenerator(), pos, pos, Rotation.NONE, box, random,
                LiquidSettings.APPLY_WATERLOGGING, false);
        check(h, placed, tier.name() + " boss room was not placed");

        List<BlockPos> chests = new ArrayList<>();
        BlockPos.betweenClosedStream(box).forEach(p -> {
            if (TreasureIntegration.isTreasureChest(level.getBlockState(p))) {
                chests.add(p.immutable());
            }
        });
        check(h, !chests.isEmpty(), tier.name() + " boss room has no Treasure2 chest in " + box);

        for (BlockPos chest : chests) {
            String[] cached = Treasure2Cache.lookup(chest, level);
            check(h, cached != null, "Treasure2 did not cache the chest at " + chest.toShortString());
            check(h, cached[0] != null,
                    "the chest at " + chest.toShortString() + " has no dimension, so finalizeChest did not run");
            String rarity = cached[1];
            check(h, tier.rarities().contains(rarity), tier.name() + " boss chest at "
                    + chest.toShortString() + " is " + rarity + ", expected one of " + tier.rarities());
            Dungeons.LOGGER.info("[gametest] {} boss room: Treasure2 chest {} at {}, rarity {}",
                    tier.name(), level.getBlockState(chest).getBlock(), chest.toShortString(), rarity);
        }
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            throw h.assertionException(Component.literal(message));
        }
    }

    /**
     * Every Treasure2 type the test touches lives here. The unit tests load this source set as
     * part of the mod without Treasure2, and NeoForge reads each event subscriber's methods
     * (lambdas included) when it registers it, so a Treasure2 type in the outer class's methods
     * stops the mod from loading there. A nested class is only loaded when it is first called.
     */
    private static final class Treasure2Cache {
        /** Returns {dimension, rarity key} for the cached chest at the pos, or null. */
        static String[] lookup(BlockPos chest, ServerLevel level) {
            TreasureChestCacheData data = TreasureChestCache.getCache().stream()
                    .filter(d -> d.getCoords().toPos().equals(chest))
                    .findFirst().orElse(null);
            if (data == null) {
                return null;
            }
            String rarity = TreasureRarities.getKey(data.getRarity(), level.registryAccess())
                    .map(Identifier::toString).orElse("none");
            Identifier dimension = data.getDimensionName();
            return new String[] {dimension == null ? null : dimension.toString(), rarity};
        }
    }
}
