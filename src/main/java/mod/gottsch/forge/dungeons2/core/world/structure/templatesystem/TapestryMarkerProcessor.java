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
package mod.gottsch.forge.dungeons2.core.world.structure.templatesystem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mod.gottsch.forge.dungeonblocks.core.block.TapestryBlock;
import mod.gottsch.forge.gottschcore.world.gen.structure.templatesystem.LevelIndependentProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;
import java.util.function.Supplier;

/**
 * {@code dungeons2:tapestries}: turns a tapestry marker into one of a weighted list of tapestries.
 *
 * <p>A marker is itself a {@link TapestryBlock}, so it is hung, sized and held up as the real ones are.
 * Each of its parts is swapped on its own, and they agree on the tapestry because each draws from the
 * position of the same bottom-left part. One entry per marker size; every tapestry listed must be that
 * size.</p>
 *
 * <pre>{ "processor_type": "dungeons2:tapestries", "marker_block": "dungeons2:tapestry_marker",
 *   "tapestries": [ { "block": "dungeonblocks:hunt_tapestry", "weight": 3 } ] }</pre>
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class TapestryMarkerProcessor extends StructureProcessor implements LevelIndependentProcessor {

    /** A tapestry's id and how often it is drawn. */
    public record Entry(ResourceLocation block, int weight) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("block").forGetter(Entry::block),
                ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(Entry::weight)
        ).apply(instance, Entry::new));
    }

    private final ResourceLocation marker;
    private final List<Entry> tapestries;
    private final Supplier<StructureProcessorType<?>> type;

    public TapestryMarkerProcessor(ResourceLocation marker, List<Entry> tapestries, Supplier<StructureProcessorType<?>> type) {
        this.marker = marker;
        this.tapestries = tapestries;
        this.type = type;
    }

    public static Codec<TapestryMarkerProcessor> codec(Supplier<StructureProcessorType<?>> type) {
        return RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("marker_block").forGetter(p -> p.marker),
                ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("tapestries").forGetter(p -> p.tapestries)
        ).apply(instance, (marker, tapestries) -> new TapestryMarkerProcessor(marker, tapestries, type)));
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos piecePos,
            BlockPos relativePos, StructureTemplate.StructureBlockInfo original,
            StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        if (!marker.equals(BuiltInRegistries.BLOCK.getKey(current.state().getBlock()))) {
            return current;
        }
        BlockPos origin = origin(original.pos(), current, settings);
        Block tapestry = BuiltInRegistries.BLOCK.get(draw(origin));
        // an unknown id reads as air, which leaves the wall bare rather than a marker on it
        BlockState state = tapestry instanceof TapestryBlock
                ? tapestry.withPropertiesOf(current.state()) : Blocks.AIR.defaultBlockState();
        return new StructureTemplate.StructureBlockInfo(current.pos(), state, null);
    }

    /**
     * The world position of the marker's bottom-left part. Worked out in the template, because the
     * state is still turned the template's way here (vanilla rotates it after the processors) while
     * {@code current}'s position is already the world's.
     */
    static BlockPos origin(BlockPos templatePos, StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        BlockState state = current.state();
        TapestryBlock marker = (TapestryBlock) state.getBlock();
        Direction right = state.getValue(TapestryBlock.FACING).getCounterClockWise();
        BlockPos first = templatePos.relative(right, -state.getValue(marker.columns())).below(state.getValue(TapestryBlock.ROW));
        return current.pos()
                .offset(StructureTemplate.calculateRelativePosition(settings, first))
                .subtract(StructureTemplate.calculateRelativePosition(settings, templatePos));
    }

    ResourceLocation draw(BlockPos origin) {
        RandomSource random = SarcophagusMarkerProcessor.randomFor(origin);
        int roll = random.nextInt(tapestries.stream().mapToInt(Entry::weight).sum());
        for (Entry entry : tapestries) {
            roll -= entry.weight();
            if (roll < 0) {
                return entry.block();
            }
        }
        throw new IllegalStateException("unreachable: the roll is below the total weight");
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return type.get();
    }
}
