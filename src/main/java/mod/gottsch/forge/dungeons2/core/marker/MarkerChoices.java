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

import mod.gottsch.forge.dungeonblocks.core.block.DungeonBannerBlock;
import mod.gottsch.forge.dungeonblocks.core.block.PennantBlock;
import mod.gottsch.forge.dungeons2.core.block.BannerMarkerBlock;
import mod.gottsch.forge.dungeons2.core.block.PennantMarkerBlock;
import mod.gottsch.forge.dungeons2.core.enums.DungeonMotif;
import mod.gottsch.forge.dungeons2.core.world.structure.templatesystem.SpawnerMarkerProcessor;
import mod.gottsch.forge.gottschcore.mobset.MobSetDataRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The lists a marker's setup screen offers. Mob sets, loot tables and processor lists are datapack
 * data a client does not have, so the server collects them each time a screen opens and a
 * {@code /reload} shows up in the next one.
 *
 * @param lists        every list, by the name {@link MarkerOption#choices()} uses, each sorted
 * @param spawnerPools what each processor list answers a spawner marker with
 *
 * @author Mark Gottschling on 01/02/2027
 */
public record MarkerChoices(Map<String, List<String>> lists, List<SpawnerPool> spawnerPools) {

    public static final String MOB_SETS = "mob_sets";
    public static final String LOOT_TABLES = "loot_tables";
    public static final String ROLES = "roles";
    public static final String MOTIFS = "motifs";
    public static final String MOBS = "mobs";
    public static final String POTS = "pots";
    public static final String BANNERS = "banners";
    public static final String PENNANTS = "pennants";
    public static final String EFFECTS = "effects";
    public static final String SPAWNER_TYPES = "spawner_types";

    private static final String MOB_SET_FOLDER = "mob_sets";
    private static final String JSON = ".json";

    public static MarkerChoices collect(MinecraftServer server) {
        List<SpawnerPool> pools = new ArrayList<>();
        server.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    for (StructureProcessor processor : entry.getValue().list()) {
                        if (processor instanceof SpawnerMarkerProcessor spawner) {
                            pools.add(spawner.describe(entry.getKey().location()));
                            break;
                        }
                    }
                });

        Map<String, List<String>> lists = new TreeMap<>();
        // MobSetDataRegistry cannot list its keys, so the files name the candidates and the registry
        // decides which of them loaded.
        lists.put(MOB_SETS, sorted(server.getResourceManager()
                .listResources(MOB_SET_FOLDER, file -> file.getPath().endsWith(JSON)).keySet().stream()
                .map(MarkerChoices::mobSetId)
                .filter(id -> MobSetDataRegistry.get(id).isPresent())));
        lists.put(LOOT_TABLES, sorted(server.getLootData().getKeys(LootDataType.TABLE).stream()
                .filter(id -> !id.getPath().startsWith("blocks/"))));
        lists.put(ROLES, sorted(pools.stream()
                .flatMap(pool -> pool.tag().getCompound(SpawnerPool.ROLES).getAllKeys().stream())));
        lists.put(MOTIFS, sorted(Stream.of(DungeonMotif.values())
                .map(DungeonMotif::getValue).filter(value -> !value.equals("none"))));
        lists.put(MOBS, sorted(ForgeRegistries.ENTITY_TYPES.getEntries().stream()
                .filter(entry -> entry.getValue().getCategory() != MobCategory.MISC)
                .map(entry -> entry.getKey().location())));
        lists.put(POTS, sorted(ForgeRegistries.ENTITY_TYPES.getKeys().stream()
                .filter(id -> id.getNamespace().equals("dungeonblocks") && !id.getPath().endsWith("_shard"))));
        lists.put(BANNERS, blocks(block -> block instanceof DungeonBannerBlock && !(block instanceof BannerMarkerBlock)));
        lists.put(PENNANTS, blocks(block -> block instanceof PennantBlock && !(block instanceof PennantMarkerBlock)));
        lists.put(EFFECTS, sorted(ForgeRegistries.MOB_EFFECTS.getKeys().stream()));
        lists.put(SPAWNER_TYPES, List.of("proximity", "vanilla"));
        return new MarkerChoices(lists, pools);
    }

    private static ResourceLocation mobSetId(ResourceLocation file) {
        return file.withPath(path -> path.substring(MOB_SET_FOLDER.length() + 1, path.length() - JSON.length()));
    }

    private static List<String> blocks(Predicate<Block> wanted) {
        return sorted(ForgeRegistries.BLOCKS.getEntries().stream().filter(entry -> wanted.test(entry.getValue()))
                .map(entry -> entry.getKey().location()));
    }

    private static List<String> sorted(Stream<?> ids) {
        return List.copyOf(ids.map(Object::toString).collect(Collectors.toCollection(TreeSet::new)));
    }

    public Collection<String> list(String name) {
        return lists.getOrDefault(name, List.of());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeMap(lists, FriendlyByteBuf::writeUtf,
                (b, list) -> b.writeCollection(list, FriendlyByteBuf::writeUtf));
        buf.writeCollection(spawnerPools, (b, pool) -> b.writeNbt(pool.tag()));
    }

    public static MarkerChoices read(FriendlyByteBuf buf) {
        return new MarkerChoices(
                buf.readMap(FriendlyByteBuf::readUtf, b -> b.readList(FriendlyByteBuf::readUtf)),
                buf.readList(b -> new SpawnerPool(b.readNbt())));
    }
}
