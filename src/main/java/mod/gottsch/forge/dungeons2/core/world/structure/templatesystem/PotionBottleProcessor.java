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
import mod.gottsch.forge.gottschcore.world.gen.structure.templatesystem.LevelIndependentProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * {@code dungeons2:potion_bottles}: gives an authored template's potion bottle a random potion, the
 * cloud it lets out when it is broken. The {@code dungeons2:barrel_loot} of bottles.
 *
 * <p>Only a bottle with nothing of its own. One whose {@code Effects} names a {@code Potion} or
 * {@code CustomPotionEffects} is left as authored, so {@code minecraft:water} makes a bottle that stays
 * harmless. A potion id that does not exist would do nothing in the bottle, and counts as none.</p>
 *
 * <p>The potion comes from the bottle's exact position, so two on one table can differ.</p>
 *
 * <pre>{ "processor_type": "dungeons2:potion_bottles", "entities": [ "dungeonblocks:red_flask" ],
 *   "potions": [ { "potion": "minecraft:healing", "weight": 3 } ] }</pre>
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class PotionBottleProcessor extends StructureProcessor implements LevelIndependentProcessor {

    /** A potion's id and how often it is drawn. */
    public record Entry(ResourceLocation potion, int weight) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("potion").forGetter(Entry::potion),
                ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(Entry::weight)
        ).apply(instance, Entry::new));
    }

    private final List<ResourceLocation> entities;
    private final List<Entry> potions;
    private final Supplier<StructureProcessorType<?>> type;

    public PotionBottleProcessor(List<ResourceLocation> entities, List<Entry> potions, Supplier<StructureProcessorType<?>> type) {
        this.entities = entities;
        this.potions = potions;
        this.type = type;
    }

    public static Codec<PotionBottleProcessor> codec(Supplier<StructureProcessorType<?>> type) {
        return RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.listOf().fieldOf("entities").forGetter(p -> p.entities),
                ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("potions").forGetter(p -> p.potions)
        ).apply(instance, (entities, potions) -> new PotionBottleProcessor(entities, potions, type)));
    }

    @Override
    public StructureTemplate.StructureEntityInfo processEntity(LevelReader level, BlockPos seedPos,
            StructureTemplate.StructureEntityInfo original, StructureTemplate.StructureEntityInfo current,
            StructurePlaceSettings settings, StructureTemplate template) {
        CompoundTag filled = filled(current.nbt, current.pos);
        return filled == null ? current
                : new StructureTemplate.StructureEntityInfo(current.pos, current.blockPos, filled);
    }

    /** The bottle's NBT with a potion added, or null when it is not one of {@code entities}, or has one. */
    CompoundTag filled(CompoundTag nbt, Vec3 pos) {
        ResourceLocation id = ResourceLocation.tryParse(nbt.getString("id"));
        if (id == null || !entities.contains(id) || hasPotion(nbt.getCompound("Effects"))) {
            return null;
        }
        CompoundTag filled = nbt.copy();
        CompoundTag effects = filled.getCompound("Effects");
        effects.putString("Potion", draw(pos).toString());
        filled.put("Effects", effects);
        return filled;
    }

    private static boolean hasPotion(CompoundTag effects) {
        ResourceLocation potion = ResourceLocation.tryParse(effects.getString("Potion"));
        return !effects.getList("CustomPotionEffects", Tag.TAG_COMPOUND).isEmpty()
                || potion != null && BuiltInRegistries.POTION.containsKey(potion);
    }

    private ResourceLocation draw(Vec3 pos) {
        // to a sixteenth of a block: finer than two bottles can stand apart
        RandomSource random = SarcophagusMarkerProcessor.randomFor(BlockPos.containing(pos.scale(16.0D)));
        int roll = random.nextInt(potions.stream().mapToInt(Entry::weight).sum());
        for (Entry entry : potions) {
            roll -= entry.weight();
            if (roll < 0) {
                return entry.potion();
            }
        }
        throw new IllegalStateException("unreachable: the roll is below the total weight");
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return type.get();
    }
}
