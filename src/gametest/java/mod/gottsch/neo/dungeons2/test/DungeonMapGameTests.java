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
package mod.gottsch.neo.dungeons2.test;

import mod.gottsch.neo.dungeons2.Dungeons;
import mod.gottsch.neo.dungeons2.core.item.DungeonsItems;
import mod.gottsch.neo.dungeons2.core.map.DungeonMaps;
import mod.gottsch.neo.dungeons2.core.map.FloorMapStamp;
import mod.gottsch.neo.dungeons2.core.world.DungeonFloorIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * In-game check that a Blank Dungeon Map used on a dungeon floor turns into that floor's Dungeon
 * Map in the player's hand. Run with {@code ./gradlew runGameTestServer}. Dev runs only.
 *
 * @author Mark Gottschling on 12/21/2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID)
public class DungeonMapGameTests {
    private static final Identifier ID =
            Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "blank_map_becomes_a_dungeon_map");

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(ID, DungeonMapGameTests::useBlankMap));
    }

    @SubscribeEvent
    public static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "maps"));
        event.registerTest(ID, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID),
                new TestData<>(environment, Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "test/empty"),
                        100, 0, true, Rotation.NONE, false, 1, 1, true, 4)));
    }

    private static void useBlankMap(GameTestHelper h) {
        useBlankMaps(h, 1);
        useBlankMaps(h, 3);
        h.succeed();
    }

    /** Uses one of {@code count} blanks: the map goes in the hand, the other blanks stay. */
    private static void useBlankMaps(GameTestHelper h, int count) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(1, 2, 1));
        DungeonFloorIndex.get(level).add(new FloorMapStamp(0, pos.getY(), pos.getX() - 20, pos.getZ() - 20,
                pos.getX() + 20, pos.getZ() + 20, null, new int[]{pos.getX(), pos.getZ()}));

        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack blank = new ItemStack(DungeonsItems.BLANK_DUNGEON_MAP.get(), count);
        player.setItemInHand(InteractionHand.MAIN_HAND, blank);

        InteractionResult result = player.gameMode.useItem(player, level, blank, InteractionHand.MAIN_HAND);
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        int maps = 0;
        int blanks = 0;
        for (ItemStack stack : player.getInventory()) {
            if (DungeonMaps.stampOf(stack) != null) maps++;
            if (stack.is(DungeonsItems.BLANK_DUNGEON_MAP.get())) blanks += stack.getCount();
        }
        Dungeons.LOGGER.info("[gametest] blank map: instabuild={} result={} held={} {} dungeon maps in inventory={} blanks left={}",
                player.getAbilities().instabuild, result, held, held.getComponents(), maps, blanks);
        if (DungeonMaps.stampOf(held) == null) {
            h.fail("the hand holds " + held + " instead of a Dungeon Map");
        }
        if (maps != 1) {
            h.fail("expected one Dungeon Map in the inventory, found " + maps);
        }
        if (blanks != count - 1) {
            h.fail("expected " + (count - 1) + " blanks left, found " + blanks);
        }
        player.discard();
    }
}
