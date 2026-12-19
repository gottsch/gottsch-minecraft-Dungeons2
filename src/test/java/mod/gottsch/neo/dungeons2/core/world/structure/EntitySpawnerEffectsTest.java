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
package mod.gottsch.neo.dungeons2.core.world.structure;

import mod.gottsch.neo.dungeons2.core.data.EntityPlacement;
import mod.gottsch.neo.dungeons2.core.data.PotionEffectSpec;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.PotionContents;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Effects authored on a room's potion are written where Dungeon Blocks' {@code PotionEntity} reads
 * them: a vanilla {@code potion_contents} inside {@code Effects}.
 *
 * @author Mark Gottschling on 12/19/2026
 */
class EntitySpawnerEffectsTest {

    static {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static CompoundTag tag(PotionEffectSpec... effects) {
        EntityPlacement placement = new EntityPlacement(0, 0, 0, "dungeonblocks:big_red_potion");
        placement.setEffects(List.of(effects));
        return EntitySpawner.effectsTag(placement);
    }

    /** as {@code PotionEntity.getContents} does */
    private static PotionContents read(CompoundTag effects) {
        return PotionContents.CODEC.parse(NbtOps.INSTANCE, effects.get("potion_contents")).getOrThrow();
    }

    @Test
    void authoredEffectsReadBackAsPotionContents() {
        List<MobEffectInstance> read = read(tag(new PotionEffectSpec("minecraft:poison", 1, 200),
                new PotionEffectSpec("minecraft:regeneration", 400))).customEffects();
        assertEquals(List.of(new MobEffectInstance(MobEffects.POISON, 200, 1),
                new MobEffectInstance(MobEffects.REGENERATION, 400, 0)), read);
    }

    @Test
    void anUnknownEffectIsSkippedAndTheRestKept() {
        List<MobEffectInstance> read = read(tag(new PotionEffectSpec("nosuchmod:nothing", 100),
                new PotionEffectSpec("minecraft:poison", 200))).customEffects();
        assertEquals(List.of(new MobEffectInstance(MobEffects.POISON, 200, 0)), read);
    }

    @Test
    void noUsableEffectsWritesNothing() {
        assertNull(tag());
        assertNull(tag(new PotionEffectSpec("nosuchmod:nothing", 100)));
    }
}
