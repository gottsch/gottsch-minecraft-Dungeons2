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
package mod.gottsch.forge.dungeons2.core.network;

import mod.gottsch.forge.dungeons2.core.client.gui.MarkerScreen;
import mod.gottsch.forge.dungeons2.core.marker.MarkerChoices;
import mod.gottsch.forge.dungeons2.core.marker.MarkerType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: open the setup screen for the marker at {@code pos}.
 *
 * @author Mark Gottschling on 01/02/2027
 */
public record OpenMarkerMessage(BlockPos pos, MarkerType type, CompoundTag options, MarkerChoices choices) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(type);
        buf.writeNbt(options);
        choices.write(buf);
    }

    public static OpenMarkerMessage decode(FriendlyByteBuf buf) {
        return new OpenMarkerMessage(buf.readBlockPos(), buf.readEnum(MarkerType.class), buf.readNbt(),
                MarkerChoices.read(buf));
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        // The nested lambda keeps a dedicated server from ever loading the screen class.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MarkerScreen.open(this));
    }
}
