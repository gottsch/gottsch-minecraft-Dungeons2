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
package mod.gottsch.neo.dungeons2.core.world.structure;

import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import java.util.Optional;
import com.mojang.serialization.MapCodec;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mod.gottsch.neo.dungeons2.core.setup.Registration;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * {@code dungeons2:dry_single_pool_element}: a vanilla single pool element that ignores the water
 * already in the ground it is placed into.
 *
 * <p>Vanilla's {@link SinglePoolElement} places with {@code keepLiquids} on, so
 * {@code StructureTemplate.placeInWorld} reads the world's fluid at every cell and waterlogs any
 * stair, slab, trapdoor, wall or bar that lands where an aquifer or cave had water &mdash; and a second
 * pass waterlogs those beside a water source. A prefab dug through wet rock came out with water in
 * half its trim. No processor can stop it: it happens after processing. With {@code keepLiquids}
 * off, a block is waterlogged only if the template saved it so, and authored water is placed as
 * any other block. (1.20.5 added {@code liquid_settings} for this; the element forces {@code IGNORE_WATERLOGGING} so the JSON can stay vanilla 1.20.1's shape.)
 *
 * <p>The JSON is vanilla's single element exactly ({@code location}, {@code processors},
 * {@code projection}), so {@code PoolElementIds}, {@code template_limits} and
 * {@code template_biomes} read it unchanged. Only newly generated chunks are affected.
 *
 * @author Mark Gottschling on 10/26/2026
 */
public class DrySinglePoolElement extends SinglePoolElement {

    private static final String OLD_CHAIN = "minecraft:chain";
    private static final String CHAIN = "minecraft:iron_chain";

    /**
     * Vanilla's processor list codec, reading {@code minecraft:chain} as {@code minecraft:iron_chain}.
     *
     * <p>A dungeon saves its whole processor list inside the chunk it starts in, so a 1.21.1 dungeon
     * whose outer chunks aren't generated yet finishes on 26.1 from that copy. Minecraft's own world
     * upgrade doesn't know these rules hold block ids, and an unknown id is read as air.</p>
     */
    static final Codec<Holder<StructureProcessorList>> PROCESSORS_CODEC = Codec.of(
            StructureProcessorType.LIST_CODEC,
            new Decoder<>() {
                @Override
                public <T> DataResult<Pair<Holder<StructureProcessorList>, T>> decode(DynamicOps<T> ops, T input) {
                    return StructureProcessorType.LIST_CODEC.decode(ops, renameChain(ops, input));
                }
            });

    private static <T> T renameChain(DynamicOps<T> ops, T input) {
        Optional<String> text = ops.getStringValue(input).result();
        if (text.isPresent()) {
            return OLD_CHAIN.equals(text.get()) ? ops.createString(CHAIN) : input;
        }
        var map = ops.getMapValues(input).result();
        if (map.isPresent()) {
            return ops.createMap(map.get().map(entry -> entry.mapSecond(value -> renameChain(ops, value))));
        }
        return ops.getStream(input).result()
                .map(list -> ops.createList(list.map(value -> renameChain(ops, value))))
                .orElse(input);
    }

    public static final MapCodec<DrySinglePoolElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            templateCodec(),
            PROCESSORS_CODEC.fieldOf("processors").forGetter((DrySinglePoolElement element) -> element.processors),
            projectionCodec()
    ).apply(instance, DrySinglePoolElement::new));

    protected DrySinglePoolElement(Either<Identifier, StructureTemplate> template,
                                   Holder<StructureProcessorList> processors,
                                   StructureTemplatePool.Projection projection) {
        super(template, processors, projection, Optional.of(LiquidSettings.IGNORE_WATERLOGGING));
    }

    @Override
    protected StructurePlaceSettings getSettings(Rotation rotation, BoundingBox box,
                                                 LiquidSettings liquidSettings, boolean keepJigsaws) {
        // whatever the structure asks for, this element never takes on the world's water
        return super.getSettings(rotation, box, LiquidSettings.IGNORE_WATERLOGGING, keepJigsaws);
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return Registration.DRY_SINGLE_POOL_ELEMENT.get();
    }

    @Override
    public String toString() {
        return "Dry" + super.toString();
    }
}
