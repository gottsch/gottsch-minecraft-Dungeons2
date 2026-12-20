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
import mod.gottsch.neo.dungeons2.core.data.EntityPlacement;
import mod.gottsch.neo.dungeons2.core.data.PotionEffectSpec;
import mod.gottsch.neo.dungeons2.core.world.structure.EntitySpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;

/**
 * In-game check that a potion a room gave effects to releases them when it breaks: Dungeons2 writes
 * the effects, Dungeon Blocks' potion reads them. Run with {@code ./gradlew runGameTestServer}. Dev
 * runs only, never in the jar.
 *
 * @author Mark Gottschling on 12/19/2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID)
public class PotionEffectsGameTests {
    private static final Identifier ID =
            Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "potion_releases_its_effects");

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(ID, PotionEffectsGameTests::breakPotion));
    }

    @SubscribeEvent
    public static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "potions"));
        event.registerTest(ID, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, ID),
                new TestData<>(environment, Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "test/empty"),
                        100, 0, true, Rotation.NONE, false, 1, 1, true, 4)));
    }

    private static void breakPotion(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(0, 2, 0));
        AABB area = new AABB(pos).inflate(2);

        EntityPlacement placement = new EntityPlacement(0, 0, 0, "dungeonblocks:big_red_potion");
        placement.setEffects(List.of(new PotionEffectSpec("minecraft:poison", 1, 200)));
        check(h, EntitySpawner.spawn(level, placement, pos.getX(), pos.getY(), pos.getZ()), "no potion was placed");

        List<Entity> potions = level.getEntitiesOfClass(Entity.class, area);
        check(h, potions.size() == 1, "expected one potion, found " + potions);
        Entity potion = potions.getFirst();
        potion.hurtServer(level, level.damageSources().generic(), 1.0F);

        List<AreaEffectCloud> clouds = level.getEntitiesOfClass(AreaEffectCloud.class, area);
        check(h, clouds.size() == 1, "the potion broke without releasing its effects");
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        clouds.getFirst().saveWithoutId(out);
        CompoundTag saved = out.buildResult();
        List<MobEffectInstance> effects = PotionContents.CODEC
                .parse(NbtOps.INSTANCE, saved.get("potion_contents")).getOrThrow().customEffects();
        check(h, effects.equals(List.of(new MobEffectInstance(MobEffects.POISON, 200, 1))),
                "the cloud carries " + effects);
        Dungeons.LOGGER.info("[gametest] the broken potion released {}", effects);
        clouds.getFirst().discard();
        h.succeed();
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }
}
