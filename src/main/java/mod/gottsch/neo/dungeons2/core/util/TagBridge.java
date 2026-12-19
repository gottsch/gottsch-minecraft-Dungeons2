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
package mod.gottsch.neo.dungeons2.core.util;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Reads a block entity's whole saved compound from a {@link ValueInput}, and writes one into a
 * {@link ValueOutput}. 26.1 hands block entities a {@code ValueInput}/{@code ValueOutput} instead of
 * a {@code CompoundTag}; the marker block entities read tags an author typed into a structure, so
 * they keep their tag code and go through this.
 *
 * <p>The layout on disk is unchanged: the keys sit at the top level of the block entity's tag, as
 * in 1.21.1.</p>
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class TagBridge {

    /** The whole map as a compound. Only safe on map-shaped input, which a block entity's is. */
    @SuppressWarnings("deprecation")
    private static final MapCodec<CompoundTag> WHOLE = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private TagBridge() {
    }

    /** A copy of everything saved for this block entity, or an empty tag. */
    @SuppressWarnings("deprecation")
    public static CompoundTag read(ValueInput input) {
        return input.read(WHOLE).orElseGet(CompoundTag::new);
    }

    /** Merges {@code tag}'s keys into the output. */
    @SuppressWarnings("deprecation")
    public static void write(ValueOutput output, CompoundTag tag) {
        if (!tag.isEmpty()) {
            output.store(WHOLE, tag);
        }
    }
}
