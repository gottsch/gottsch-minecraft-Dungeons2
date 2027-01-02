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
package mod.gottsch.forge.dungeons2.core.marker;

import mod.gottsch.forge.dungeons2.core.network.DungeonsNetwork;
import mod.gottsch.forge.dungeons2.core.network.OpenMarkerMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;

/**
 * The server's half of a marker's setup screen: who may open it, and what saving does.
 *
 * <p>Creative operators only, as for a command block. Everyone else's click passes through as if the
 * marker had no screen.</p>
 *
 * @author Mark Gottschling on 01/02/2027
 */
public final class MarkerEditing {

    private static final double REACH = 10.0D;

    private MarkerEditing() {
    }

    /** A marker block's {@code use}. */
    public static InteractionResult use(Level level, BlockPos pos, Player player) {
        if (!player.canUseGameMasterBlocks()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.getServer() != null) {
            BlockEntity marker = level.getBlockEntity(pos);
            MarkerType.of(marker).ifPresent(type -> DungeonsNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new OpenMarkerMessage(pos, type, marker.saveWithoutMetadata(),
                            MarkerChoices.collect(serverPlayer.getServer()))));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Applies what a screen sent, if this player could have opened it. */
    public static void save(ServerPlayer player, BlockPos pos, CompoundTag options) {
        if (player.canUseGameMasterBlocks() && player.level().isLoaded(pos)
                && player.distanceToSqr(pos.getCenter()) <= REACH * REACH) {
            apply(player.level(), pos, options);
        }
    }

    /**
     * Replaces the marker's options with {@code options}. A fresh block entity rather than a
     * {@code load} on the old one: {@code load} only reads the keys that are there, so an option the
     * author cleared would stay set.
     *
     * @return whether there was a marker to change
     */
    public static boolean apply(Level level, BlockPos pos, CompoundTag options) {
        MarkerType type = MarkerType.of(level.getBlockEntity(pos)).orElse(null);
        BlockState state = level.getBlockState(pos);
        if (type == null || !(state.getBlock() instanceof EntityBlock block)) {
            return false;
        }
        BlockEntity fresh = block.newBlockEntity(pos, state);
        if (fresh == null) {
            return false;
        }
        fresh.load(type.clean(options));
        level.setBlockEntity(fresh);
        fresh.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        return true;
    }
}
