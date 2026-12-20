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

import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.Holder;
import mod.gottsch.neo.gmm.core.entity.monster.mimic.Mimic;
import mod.gottsch.neo.dungeons2.Dungeons;
import mod.gottsch.neo.dungeons2.core.data.EntityPlacement;
import mod.gottsch.neo.dungeons2.core.data.PotionEffectSpec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.List;

/**
 * Turns an {@link EntityPlacement} into a live entity. One implementation shared by the structure
 * piece ({@code DungeonPiece#placeEntities}, during worldgen) and the {@code /spawndungeon} debug
 * command (against a live {@code ServerLevel}), because the loot round trip below is subtle enough
 * that two copies would drift.
 *
 * <p><strong>This does no deduplication.</strong> Whether an entity should be spawned at all is the
 * caller's problem, and it is a real one during worldgen: a piece's {@code postProcess} runs once
 * per overlapping chunk, so the piece clips to the chunk box first. The command has no such
 * concern, running exactly once.</p>
 *
 * @author Mark Gottschling on Jul 31, 2026
 */
public final class EntitySpawner {

    private EntitySpawner() {}

    /**
     * Creates, positions and adds one entity. Returns {@code false} without throwing when the id
     * does not resolve or the type refuses to construct &mdash; a bad entity id is a datapack
     * problem, and losing a decorative prop is not worth aborting a dungeon over, the same
     * degrade-don't-abort convention an unresolved block id gets.
     *
     * <p>Loot is applied by a save/mutate/load round trip rather than by casting to a concrete
     * entity class. {@code saveWithoutId} produces a tag that already carries the {@code Pos} /
     * {@code Motion} / {@code Rotation} entries {@code Entity#load} requires, so adding
     * {@code LootTable} and {@code LootTableSeed} and loading it back sets those fields without
     * disturbing anything else. That keeps this generic over any entity honouring the vanilla loot
     * keys, and keeps Dungeons2 from compiling against {@code dungeonblocks}' {@code PotEntity}
     * &mdash; that mod is a content dependency, not an API one.</p>
     */
    public static boolean spawn(ServerLevelAccessor level, EntityPlacement placement,
                                int worldX, int worldY, int worldZ) {
        EntityType<?> type = EntityType.byString(placement.getEntityId()).orElse(null);
        if (type == null) {
            Dungeons.LOGGER.warn("Unknown entity id in placement: {}", placement.getEntityId());
            return false;
        }
        Entity entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (entity == null) {
            Dungeons.LOGGER.warn("Entity type {} would not construct", placement.getEntityId());
            return false;
        }
        entity.snapTo(worldX + placement.getXOffset(), worldY, worldZ + placement.getZOffset(),
                placement.getYRot(), 0.0F);

        // A Mob has to be FINALIZED or it arrives half-built, and for a long time nothing here
        // noticed because the only entity this placed was a pot -- which is not a Mob and has
        // nothing to finalize.
        //
        // What was being skipped: vanilla's own difficulty-based setup, GMM's entire mob_config
        // attribute override system (maxHealth, knockbackResistance, the lot), its companion
        // spawning, and -- the one that showed -- each plant monster's own setNoAi(true), which
        // GMM applies in finalizeSpawn. So D2's fungi were running AI that Dungeon Denizens' are
        // not, purely because they arrived through a different door. GottschCore's
        // SpawnUtil.spawnAndAddMob has always finalized, so the spawner path was already correct
        // and only this one was not.
        //
        // Before the loot round trip below, deliberately: that saves and reloads the whole entity
        // tag, so anything finalizeSpawn set (NoAI included) has to be in place first or it is
        // written back out from a stale snapshot.
        //
        // getCurrentDifficultyAt reads the chunk at this position, which is legal here because
        // DungeonPiece#placeEntities has already clipped the placement to the chunk box -- the
        // position is inside the region being generated. See that method's note on the clip.
        if (entity instanceof Mob mob) {
            BlockPos pos = BlockPos.containing(mob.getX(), mob.getY(), mob.getZ());
            try {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos),
                        EntitySpawnReason.STRUCTURE, null);
            } catch (Exception e) {
                // Degrade rather than abort, the same convention an unresolved id gets: a mob with
                // default attributes is a worse dungeon, an exception here is a dead chunk.
                Dungeons.LOGGER.warn("finalizeSpawn failed for {} at {}: {}",
                        placement.getEntityId(), pos.toShortString(), e.getMessage());
            }
        }

        String lootTable = placement.getLootTable();

        // A MIMIC takes its table by hand, and has to. The round trip below writes the
        // vanilla "LootTable" key, which is the CONTAINER convention -- a Mob reads
        // "DeathLootTable" instead, so a mimic loaded from that tag would arrive with the chest's
        // reward silently dropped. gmm's Mimic exposes setLootTable for precisely this swap, and
        // casting to it is fair where casting to dungeonblocks' PotEntity is not: gmm is an API
        // dependency of this mod, not a content one.
        if (entity instanceof Mimic mimic && lootTable != null && !lootTable.isBlank()) {
            mimic.setLootTable(Identifier.parse(lootTable));
            return level.addFreshEntity(entity);
        }

        CompoundTag effects = effectsTag(placement);
        boolean wantsLoot = lootTable != null && !lootTable.isBlank();
        if (wantsLoot || effects != null) {
            // ONE round trip for both. Two would be wrong rather than merely wasteful: each starts
            // from saveWithoutId, so the second would be built from the entity as the first left it
            // -- correct today, and quietly dependent on load() having written everything back.
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            entity.saveWithoutId(out);
            CompoundTag tag = out.buildResult();
            if (wantsLoot) {
                tag.putString("LootTable", Identifier.parse(lootTable).toString());
                tag.putLong("LootTableSeed", placement.getLootTableSeed());
            }
            if (effects != null) {
                tag.put(EFFECTS_KEY, effects);
            }
            entity.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        }
        return level.addFreshEntity(entity);
    }

    /**
     * The key {@code dungeonblocks}' {@code PotionEntity} reads its effects from, and the one field it
     * reads inside: a {@code potion_contents}, as a vanilla potion ITEM carries. (Up to 1.20.4 it was
     * {@code CustomPotionEffects}; written that way, the effects are ignored without a word.)
     */
    private static final String EFFECTS_KEY = "Effects";
    private static final String POTION_CONTENTS_KEY = "potion_contents";

    /**
     * Builds the {@code Effects} compound, or null when this placement authored none.
     *
     * <h2>Serialised by vanilla, not by hand</h2>
     * <p>The effects go into a real {@link PotionContents}, written by its own codec: the codec
     * {@code PotionEntity} reads them back with. The format has changed between versions, and a
     * hand-written tag that is wrong fails silently, because an unreadable effect is dropped rather
     * than throwing.</p>
     *
     * <p>An effect id that does not resolve is skipped with a warning rather than aborting: losing
     * one effect off a prop is not worth failing a chunk over, the same degrade-don't-abort rule
     * the unresolved entity id above follows.</p>
     */
    static CompoundTag effectsTag(EntityPlacement placement) {
        List<PotionEffectSpec> specs = placement.getEffects();
        if (specs == null || specs.isEmpty()) {
            return null;
        }
        PotionContents contents = PotionContents.EMPTY;
        for (PotionEffectSpec spec : specs) {
            Identifier id = Identifier.tryParse(spec.effect());
            Holder<MobEffect> effect = id == null ? null
                    : BuiltInRegistries.MOB_EFFECT.get(id).orElse(null);
            if (effect == null) {
                Dungeons.LOGGER.warn("Unknown mob effect '{}' on {} -- skipped", spec.effect(),
                        placement.getEntityId());
                continue;
            }
            contents = contents.withEffectAdded(
                    new MobEffectInstance(effect, spec.duration(), spec.amplifier()));
        }
        if (!contents.hasEffects()) {
            return null;
        }
        CompoundTag effects = new CompoundTag();
        effects.put(POTION_CONTENTS_KEY,
                PotionContents.CODEC.encodeStart(NbtOps.INSTANCE, contents).getOrThrow());
        return effects;
    }
}
