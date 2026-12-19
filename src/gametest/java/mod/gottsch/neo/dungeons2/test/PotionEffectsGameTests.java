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
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.util.Collection;
import java.util.List;

/**
 * In-game check that a potion a room gave effects to releases them when it breaks: Dungeons2 writes
 * the effects, Dungeon Blocks' potion reads them. Run with {@code ./gradlew runGameTestServer}. Dev
 * runs only, never in the jar.
 *
 * @author Mark Gottschling on 12/19/2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class PotionEffectsGameTests {

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(PotionEffectsGameTests.class);
    }

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        return List.of(new TestFunction("dungeons2", "dungeons2.potion_releases_its_effects",
                "dungeons2:test/empty", Rotation.NONE, 100, 0, true, PotionEffectsGameTests::breakPotion));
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
        potion.hurt(level.damageSources().generic(), 1.0F);

        List<AreaEffectCloud> clouds = level.getEntitiesOfClass(AreaEffectCloud.class, area);
        check(h, clouds.size() == 1, "the potion broke without releasing its effects");
        CompoundTag saved = clouds.getFirst().saveWithoutId(new CompoundTag());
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
