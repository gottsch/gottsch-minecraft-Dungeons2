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
package mod.gottsch.forge.dungeons2.core.block.entity;

import mod.gottsch.forge.dungeonblocks.core.block.PennantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a {@code dungeons2:banner_marker} or {@code dungeons2:pennant_marker} carries. As on the other
 * markers, anything not stated is left to the processor list. It does nothing in the world.
 *
 * @author Mark Gottschling on 01/02/2027
 */
public class BannerMarkerBlockEntity extends BlockEntity {

    /** How often anything hangs here at all, 0 to 1. Not stated, always. */
    public static final String PROBABILITY = "probability";
    /** The banners this marker draws from, each {@code {block, weight}}. Not stated, the room's design. */
    public static final String VARIANTS = "variants";
    public static final String BLOCK = "block";
    public static final String WEIGHT = "weight";

    private Double probability;
    private ListTag variants;

    public BannerMarkerBlockEntity(BlockPos pos, BlockState state) {
        super(state.getBlock() instanceof PennantBlock ? DungeonsBlockEntities.PENNANT_MARKER.get()
                : DungeonsBlockEntities.BANNER_MARKER.get(), pos, state);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(PROBABILITY, Tag.TAG_ANY_NUMERIC)) {
            probability = tag.getDouble(PROBABILITY);
        }
        if (tag.contains(VARIANTS, Tag.TAG_LIST)) {
            variants = tag.getList(VARIANTS, Tag.TAG_COMPOUND).copy();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (probability != null) {
            tag.putDouble(PROBABILITY, probability);
        }
        if (variants != null && !variants.isEmpty()) {
            tag.put(VARIANTS, variants.copy());
        }
    }
}
