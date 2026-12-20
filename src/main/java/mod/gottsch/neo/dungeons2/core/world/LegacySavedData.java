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
package mod.gottsch.neo.dungeons2.core.world;

import com.mojang.serialization.Codec;
import mod.gottsch.neo.dungeons2.Dungeons;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Finds a level's saved data from before a world was upgraded to 26.1.
 *
 * <p>26.1 keeps a mod's saved data in {@code <dimension folder>/data/<namespace>/<path>.dat}, and
 * does not move the old {@code data/<name>.dat} files. Without this, a 1.21.1 world's boss rooms
 * (break protection) and floor index (Dungeon Maps) would be lost. The old file is read once, the
 * first time there is no new one, and left where it is. Same approach as EverCrops'.</p>
 *
 * @author Mark Gottschling on 12/18/2026
 */
final class LegacySavedData {

    private LegacySavedData() {
    }

    /** The level's data of this type, imported from {@code oldName} if there is no new file yet. */
    static <T extends SavedData> T getOrImport(ServerLevel level, SavedDataType<T> type, String oldName, Codec<T> codec) {
        T data = level.getDataStorage().get(type);
        if (data != null) {
            return data;
        }
        data = read(level, oldName, codec);
        if (data == null) {
            return level.getDataStorage().computeIfAbsent(type);
        }
        level.getDataStorage().set(type, data);
        data.setDirty();
        return data;
    }

    private static <T> T read(ServerLevel level, String oldName, Codec<T> codec) {
        Path file = dataFolder(level).resolve(oldName + ".dat");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            T data = codec.parse(NbtOps.INSTANCE, tag.getCompoundOrEmpty("data")).getOrThrow();
            Dungeons.LOGGER.info("Imported {} from before the world was upgraded.", file);
            return data;
        } catch (Exception e) {
            Dungeons.LOGGER.error("Couldn't import {}; starting afresh.", file, e);
            return null;
        }
    }

    /** Where the level's saved data was before 26.1. */
    private static Path dataFolder(ServerLevel level) {
        Path world = level.getServer().getWorldPath(LevelResource.ROOT);
        ResourceKey<Level> dimension = level.dimension();
        if (dimension == Level.OVERWORLD) {
            return world.resolve("data");
        }
        if (dimension == Level.NETHER) {
            return world.resolve("DIM-1").resolve("data");
        }
        if (dimension == Level.END) {
            return world.resolve("DIM1").resolve("data");
        }
        return dimension.identifier().resolveAgainst(world.resolve("dimensions")).resolve("data");
    }
}
