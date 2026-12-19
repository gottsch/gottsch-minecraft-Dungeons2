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
package mod.gottsch.neo.dungeons2.core.client.item;

import com.mojang.serialization.MapCodec;
import mod.gottsch.neo.dungeons2.core.map.DungeonMaps;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * {@code dungeons2:dungeon_map} in an {@code items/*.json} condition: true for a filled map that is a
 * Dungeon Map. The Dungeon Map is a vanilla {@code filled_map} told apart by its tag, so Dungeons2's
 * {@code minecraft:items/filled_map.json} uses this to swap in the brown sheet.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public record IsDungeonMap() implements ConditionalItemModelProperty {

    public static final MapCodec<IsDungeonMap> MAP_CODEC = MapCodec.unit(new IsDungeonMap());

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                       ItemDisplayContext context) {
        return DungeonMaps.stampOf(stack) != null;
    }

    @Override
    public MapCodec<IsDungeonMap> type() {
        return MAP_CODEC;
    }
}
