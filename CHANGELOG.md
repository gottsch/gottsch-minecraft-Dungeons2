# Changelog for Dungeons2 (NeoForge 26.1.2)

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [3.0.2] (Minecraft 26.1.2) - 2026-12-21

The first release for Minecraft 26.1.2: a port of 3.0.2 from NeoForge 1.21.1 to NeoForge 26.1.2 (Java 25). The dungeons, monsters, traps, treasure and items are the same as on 1.21.1, and a 1.21.1 world opens with its dungeons and boss rooms as they were.

### Changed
- Datapacks that change the dungeon biomes or processor lists need 26.1's format: a biome's fog, sky and sound settings sit under `attributes`, `minecraft:chain` is now `minecraft:iron_chain`, and `//` comments are no longer allowed in those files.
- Resource packs: the worn Boots of Shock Absorption texture moved to `textures/entity/equipment/humanoid/shock_absorption.png`, and each item has a model definition in `assets/dungeons2/items/`.

### Fixed
- Potions given their own effects in a dungeon room now release them when they break. The effects were saved in an old format that Dungeon Blocks no longer reads, so the potion broke with nothing in it. Only newly generated rooms are affected.

### Requirements
- NeoForge 26.1.2.130+ for Minecraft 26.1.2, and Java 25.
- GottschCore 2.10.0+, Dungeon Blocks 3.2.0+ and Gottsch's Monster Manual 1.1.1+, all for 26.1.2.
- Gottsch Books is bundled inside the jar.
- Optional: Treasure2 5.2.2+ and Enemy Echelons API 1.1.0+.

## [3.0.2] (Minecraft 1.21.1) - 2026-12-19

### Fixed
- Potions given their own effects in a dungeon room now release them when they break. The effects were saved in an old format that Dungeon Blocks no longer reads, so the potion broke with nothing in it. Only newly generated rooms are affected.

## [3.0.1] (Minecraft 1.21.1) - 2026-12-18

A ground-up rewrite. Dungeons2 now builds sprawling, multi-floor dungeons deep underground, full of monsters, traps, treasure and secrets, with a boss at the bottom. Nothing carries over from the 1.12 version, so read this as a new mod. The features are described on the mod's page and in the wiki.

This is the first NeoForge 1.21.1 release. It matches 3.0.1 for Forge 1.20.1.

### Changed
- **Built on Minecraft's own structure system.** A dungeon's layout is planned up front, then placed chunk by chunk the way vanilla places villages and strongholds, rather than being built in one go.
- **Procedural and hand-built together.** Generated rooms and corridors are mixed with hand-built pieces.
- **Datapacks instead of config sheets.** The stylesheets and chestsheets are gone, and there is no config file for dungeon generation. Placement, materials, room styles, weathering, monsters and loot are all datapack JSON, and a mistake in a pack is reported when it loads.
- **Existing worlds:** dungeons only generate in chunks that haven't been generated yet.

### Fixed
- Patches of bedrock no longer appear in some dungeon rooms, hallways and sewer transitions.

### Added
- The dungeon's own monsters and bosses, plus secret rooms, traps, mimics, sealed tombs, counter-items, Dungeon Maps, a Dungeon Compass, lore books and advancements.
- Optional support for Treasure2 (boss chests) and Enemy Echelons API (monsters that get tougher with depth).

### Requirements
- NeoForge 21.1.117+ for Minecraft 1.21.1.
- GottschCore 2.10.0+, Dungeon Blocks 3.2.0+ and Gottsch's Monster Manual 1.1.1+.
- Gottsch Books is bundled inside the jar.
- Optional: Treasure2 5.2.2+ and Enemy Echelons API 1.1.0+.
