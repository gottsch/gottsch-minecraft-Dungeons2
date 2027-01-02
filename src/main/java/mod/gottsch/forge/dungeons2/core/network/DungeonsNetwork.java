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

import mod.gottsch.forge.dungeons2.Dungeons;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The mod's network channel. It carries only the marker setup screens.
 *
 * @author Mark Gottschling on 01/02/2027
 */
public final class DungeonsNetwork {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Dungeons.MOD_ID, "main"),
            () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    private DungeonsNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(OpenMarkerMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenMarkerMessage::encode).decoder(OpenMarkerMessage::decode)
                .consumerMainThread(OpenMarkerMessage::handle).add();
        CHANNEL.messageBuilder(SaveMarkerMessage.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SaveMarkerMessage::encode).decoder(SaveMarkerMessage::decode)
                .consumerMainThread(SaveMarkerMessage::handle).add();
    }
}
