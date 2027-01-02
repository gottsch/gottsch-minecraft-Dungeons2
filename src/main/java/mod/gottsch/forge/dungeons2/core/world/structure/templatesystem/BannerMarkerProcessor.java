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
package mod.gottsch.forge.dungeons2.core.world.structure.templatesystem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mod.gottsch.forge.dungeonblocks.core.block.AbstractBannerBlock;
import mod.gottsch.forge.dungeonblocks.core.block.DungeonBannerBlock;
import mod.gottsch.forge.dungeonblocks.core.block.PennantBlock;
import mod.gottsch.forge.dungeons2.Dungeons;
import mod.gottsch.forge.dungeons2.core.block.BannerMarkerBlock;
import mod.gottsch.forge.dungeons2.core.block.PennantMarkerBlock;
import mod.gottsch.forge.dungeons2.core.block.entity.BannerMarkerBlockEntity;
import mod.gottsch.forge.gottschcore.world.gen.structure.templatesystem.LevelIndependentProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * {@code dungeons2:banners}: hangs a banner where a template has a banner marker, and a pennant where
 * it has a pennant marker.
 *
 * <p>A room draws one design, from where it stands, and all its markers hang that design, so that a
 * hall does not fly four different flags. How worn each banner is, is drawn for that banner. A marker
 * that lists banners of its own draws from those instead, and is not tied to the room.</p>
 *
 * <p>The work is done in {@code finalizeProcessing} because the lower half of a banner has to know what
 * the upper half, which holds the options, became.</p>
 *
 * <pre>{ "processor_type": "dungeons2:banners", "designs": [ { "weight": 1,
 *   "banners": [ { "block": "dungeonblocks:orc_banner", "weight": 1 } ],
 *   "pennants": [ { "block": "dungeonblocks:orc_pennant", "weight": 1 } ] } ] }</pre>
 *
 * @author Mark Gottschling on 01/02/2027
 */
public class BannerMarkerProcessor extends StructureProcessor implements LevelIndependentProcessor {

    /**
     * A banner's id and how often it is drawn.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    public record Entry(ResourceLocation block, int weight) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("block").forGetter(Entry::block),
                ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(Entry::weight)
        ).apply(instance, Entry::new));
    }

    /**
     * What a room hangs: the same emblem as a banner, in its states of wear, and as a pennant.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    public record Design(int weight, List<Entry> banners, List<Entry> pennants) {
        static final Codec<Design> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(Design::weight),
                ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("banners").forGetter(Design::banners),
                ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("pennants").forGetter(Design::pennants)
        ).apply(instance, Design::new));
    }

    private final List<Design> designs;
    private final Supplier<StructureProcessorType<?>> type;

    public BannerMarkerProcessor(List<Design> designs, Supplier<StructureProcessorType<?>> type) {
        this.designs = designs;
        this.type = type;
    }

    public static Codec<BannerMarkerProcessor> codec(Supplier<StructureProcessorType<?>> type) {
        return RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.nonEmptyList(Design.CODEC.listOf()).fieldOf("designs").forGetter(p -> p.designs)
        ).apply(instance, designs -> new BannerMarkerProcessor(designs, type)));
    }

    @Override
    public List<StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level, BlockPos piecePos,
            BlockPos originalPos, List<StructureBlockInfo> blocks, List<StructureBlockInfo> processed,
            StructurePlaceSettings settings) {
        return hang(processed, piecePos, BuiltInRegistries.BLOCK::get);
    }

    private static boolean isMarker(BlockState state) {
        return state.getBlock() instanceof BannerMarkerBlock || state.getBlock() instanceof PennantMarkerBlock;
    }

    /** {@code processed} with every marker replaced. The states keep facing the template's way. */
    List<StructureBlockInfo> hang(List<StructureBlockInfo> processed, BlockPos piecePos,
                                  Function<ResourceLocation, Block> blocks) {
        if (processed.stream().noneMatch(info -> isMarker(info.state()))) {
            return processed;
        }
        Design design = draw(designs, Design::weight, SarcophagusMarkerProcessor.randomFor(piecePos));
        Map<BlockPos, Block> hung = new HashMap<>();
        for (StructureBlockInfo info : processed) {
            if (isMarker(info.state()) && !isLower(info.state())) {
                hung.put(info.pos(), choose(info, design, blocks));
            }
        }
        List<StructureBlockInfo> out = new ArrayList<>(processed.size());
        for (StructureBlockInfo info : processed) {
            if (isMarker(info.state())) {
                Block block = hung.getOrDefault(isLower(info.state()) ? info.pos().above() : info.pos(), Blocks.AIR);
                out.add(new StructureBlockInfo(info.pos(), block.withPropertiesOf(info.state()), null));
            } else {
                out.add(info);
            }
        }
        return out;
    }

    private static boolean isLower(BlockState state) {
        return state.hasProperty(DungeonBannerBlock.HALF)
                && state.getValue(DungeonBannerBlock.HALF) == DoubleBlockHalf.LOWER;
    }

    /** What hangs at a marker, or air, which leaves the wall bare. */
    private static Block choose(StructureBlockInfo marker, Design design, Function<ResourceLocation, Block> blocks) {
        CompoundTag options = marker.nbt() == null ? new CompoundTag() : marker.nbt();
        RandomSource random = SarcophagusMarkerProcessor.randomFor(marker.pos());
        if (options.contains(BannerMarkerBlockEntity.PROBABILITY, Tag.TAG_ANY_NUMERIC)
                && random.nextDouble() >= options.getDouble(BannerMarkerBlockEntity.PROBABILITY)) {
            return Blocks.AIR;
        }
        boolean isPennant = marker.state().getBlock() instanceof PennantMarkerBlock;
        List<Entry> own = own(options);
        ResourceLocation id = draw(!own.isEmpty() ? own : isPennant ? design.pennants() : design.banners(),
                Entry::weight, random).block();
        Block block = blocks.apply(id);
        if (block instanceof AbstractBannerBlock banner && banner.isPennant() == isPennant
                && !isMarker(block.defaultBlockState())) {
            return block;
        }
        Dungeons.LOGGER.warn("[D2-BANNER] the marker at {} names '{}', which is not a {}; hanging nothing",
                marker.pos().toShortString(), id, isPennant ? "pennant" : "banner");
        return Blocks.AIR;
    }

    /** The marker's own list. An entry that cannot be read is left out. */
    private static List<Entry> own(CompoundTag options) {
        ListTag list = options.getList(BannerMarkerBlockEntity.VARIANTS, Tag.TAG_COMPOUND);
        List<Entry> own = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString(BannerMarkerBlockEntity.BLOCK));
            int weight = entry.contains(BannerMarkerBlockEntity.WEIGHT, Tag.TAG_ANY_NUMERIC)
                    ? entry.getInt(BannerMarkerBlockEntity.WEIGHT) : 1;
            if (id != null && weight > 0) {
                own.add(new Entry(id, weight));
            }
        }
        return own;
    }

    private static <T> T draw(List<T> from, ToIntFunction<T> weight, RandomSource random) {
        int roll = random.nextInt(from.stream().mapToInt(weight).sum());
        for (T entry : from) {
            roll -= weight.applyAsInt(entry);
            if (roll < 0) {
                return entry;
            }
        }
        throw new IllegalStateException("unreachable: the roll is below the total weight");
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return type.get();
    }
}
