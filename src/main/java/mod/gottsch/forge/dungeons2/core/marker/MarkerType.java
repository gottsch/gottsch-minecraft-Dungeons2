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

import mod.gottsch.forge.dungeonblocks.core.block.PennantBlock;
import mod.gottsch.forge.dungeons2.core.block.entity.BannerMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.ChestMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.PotMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.SarcophagusMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.block.entity.SpawnerMarkerBlockEntity;
import mod.gottsch.forge.dungeons2.core.marker.MarkerOption.Kind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The markers that have options, and the options each one has, in the order its screen shows them.
 *
 * <p>A new option on a marker's block entity needs a line here to appear on the screen;
 * {@code MarkerTypeTest} fails when one is missing.</p>
 *
 * @author Mark Gottschling on 01/02/2027
 */
public enum MarkerType {

    SPAWNER(
            new Page("mobs", List.of(
                    MarkerOption.text(SpawnerMarkerBlockEntity.MOB_SET_NAME, MarkerChoices.MOB_SETS),
                    MarkerOption.text(SpawnerMarkerBlockEntity.ROLE, MarkerChoices.ROLES),
                    MarkerOption.of(SpawnerMarkerBlockEntity.BOSS, Kind.FLAG, null),
                    MarkerOption.of(SpawnerMarkerBlockEntity.ESCORT, Kind.FLAG, null),
                    MarkerOption.of(SpawnerMarkerBlockEntity.RANGED_ESCORT, Kind.FLAG, null))),
            new Page("spawning", List.of(
                    MarkerOption.decimal(SpawnerMarkerBlockEntity.PROBABILITY, 0, 1, 1),
                    MarkerOption.decimal(SpawnerMarkerBlockEntity.PROXIMITY, 0, 128, 16),
                    MarkerOption.whole(SpawnerMarkerBlockEntity.MIN_MOBS, 0, 64, 1),
                    MarkerOption.whole(SpawnerMarkerBlockEntity.MAX_MOBS, 0, 64, 1),
                    MarkerOption.of(SpawnerMarkerBlockEntity.TYPE, Kind.CYCLE, MarkerChoices.SPAWNER_TYPES),
                    MarkerOption.of(SpawnerMarkerBlockEntity.IGNORE_LIGHT, Kind.TRISTATE, null))),
            new Page("strength", List.of(
                    MarkerOption.whole(SpawnerMarkerBlockEntity.FLOOR_INDEX, 0, 64, 0),
                    MarkerOption.text(SpawnerMarkerBlockEntity.MOTIF, MarkerChoices.MOTIFS)))),

    CHEST(new Page("chest", List.of(
            MarkerOption.text(ChestMarkerBlockEntity.LOOT_TABLE, MarkerChoices.LOOT_TABLES),
            MarkerOption.of(ChestMarkerBlockEntity.TREASURE, Kind.FLAG, null),
            MarkerOption.of(ChestMarkerBlockEntity.BOSS, Kind.FLAG, null)))),

    POT(
            new Page("general", List.of(
                    MarkerOption.decimal(PotMarkerBlockEntity.PROBABILITY, 0, 1, 1),
                    MarkerOption.whole(PotMarkerBlockEntity.MIN_COUNT, 0, 64, 1),
                    MarkerOption.whole(PotMarkerBlockEntity.MAX_COUNT, 0, 64, 1),
                    MarkerOption.text(PotMarkerBlockEntity.LOOT_TABLE, MarkerChoices.LOOT_TABLES),
                    MarkerOption.of(PotMarkerBlockEntity.EFFECTS, Kind.EFFECTS, MarkerChoices.EFFECTS))),
            new Page("pots", List.of(
                    MarkerOption.of(PotMarkerBlockEntity.VARIANTS, Kind.VARIANTS, MarkerChoices.POTS)))),

    SARCOPHAGUS(
            new Page("contents", List.of(
                    MarkerOption.text(SarcophagusMarkerBlockEntity.LOOT_TABLE, MarkerChoices.LOOT_TABLES),
                    MarkerOption.text(SarcophagusMarkerBlockEntity.GUARDIAN, MarkerChoices.MOBS),
                    MarkerOption.text(SarcophagusMarkerBlockEntity.GUARDIAN_MOB_SET, MarkerChoices.MOB_SETS))),
            new Page("chances", List.of(
                    MarkerOption.whole(SarcophagusMarkerBlockEntity.LOOT_WEIGHT, 0, 1000, 1),
                    MarkerOption.whole(SarcophagusMarkerBlockEntity.GUARDIAN_WEIGHT, 0, 1000, 1),
                    MarkerOption.whole(SarcophagusMarkerBlockEntity.EMPTY_WEIGHT, 0, 1000, 1))),
            new Page("strength", List.of(
                    MarkerOption.whole(SarcophagusMarkerBlockEntity.FLOOR_INDEX, 0, 64, 0),
                    MarkerOption.text(SarcophagusMarkerBlockEntity.MOTIF, MarkerChoices.MOTIFS)))),

    BANNER(new Page("banner", List.of(
            MarkerOption.decimal(BannerMarkerBlockEntity.PROBABILITY, 0, 1, 1),
            MarkerOption.of(BannerMarkerBlockEntity.VARIANTS, Kind.BLOCKS, MarkerChoices.BANNERS)))),

    PENNANT(new Page("pennant", List.of(
            MarkerOption.decimal(BannerMarkerBlockEntity.PROBABILITY, 0, 1, 1),
            MarkerOption.of(BannerMarkerBlockEntity.VARIANTS, Kind.BLOCKS, MarkerChoices.PENNANTS))));

    /**
     * Options that are shown together, under a tab when a marker has more than one page.
     *
     * @author Mark Gottschling on 01/02/2027
     */
    public record Page(String id, List<MarkerOption> options) {
    }

    private final List<Page> pages;
    private final List<MarkerOption> options;

    MarkerType(Page... pages) {
        this.pages = List.of(pages);
        this.options = this.pages.stream().flatMap(page -> page.options().stream()).toList();
    }

    public List<Page> pages() {
        return pages;
    }

    public List<MarkerOption> options() {
        return options;
    }

    /** The marker's part of a lang key, e.g. {@code spawner}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<MarkerType> of(BlockEntity blockEntity) {
        if (blockEntity instanceof SpawnerMarkerBlockEntity) {
            return Optional.of(SPAWNER);
        }
        if (blockEntity instanceof ChestMarkerBlockEntity) {
            return Optional.of(CHEST);
        }
        if (blockEntity instanceof PotMarkerBlockEntity) {
            return Optional.of(POT);
        }
        if (blockEntity instanceof SarcophagusMarkerBlockEntity) {
            return Optional.of(SARCOPHAGUS);
        }
        if (blockEntity instanceof BannerMarkerBlockEntity) {
            return Optional.of(blockEntity.getBlockState().getBlock() instanceof PennantBlock ? PENNANT : BANNER);
        }
        return Optional.empty();
    }

    /**
     * {@code sent} reduced to this marker's own options with values they can hold. It comes from a
     * client, so every value goes through the same check the screen makes.
     */
    public CompoundTag clean(CompoundTag sent) {
        CompoundTag out = new CompoundTag();
        for (MarkerOption option : options) {
            option.parse(option.format(sent)).ifPresent(value -> out.put(option.key(), value));
        }
        return out;
    }
}
