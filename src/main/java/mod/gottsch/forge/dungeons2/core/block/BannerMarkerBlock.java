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
package mod.gottsch.forge.dungeons2.core.block;

import mod.gottsch.forge.dungeonblocks.core.block.DungeonBannerBlock;
import mod.gottsch.forge.dungeons2.core.block.entity.BannerMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.marker.MarkerEditing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The banner authoring marker: one of Dungeon Blocks' two-block banners in a blank cloth, so it is hung
 * as those are and covers what the finished one will. {@code dungeons2:banners} turns it into one. Its
 * options are kept by the upper half.
 *
 * @author Mark Gottschling on 01/02/2027
 */
public class BannerMarkerBlock extends DungeonBannerBlock {

    public BannerMarkerBlock(Properties properties) {
        super(properties);
    }

    /** A real one is drawn by a renderer, which would look for Dungeon Blocks' own block entity. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Opens the marker's setup screen, where a real one would start or stop waving. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return MarkerEditing.use(level, state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos : pos.above(), player);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? new BannerMarkerBlockEntity(pos, state) : null;
    }
}
