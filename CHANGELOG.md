# Changelog for Gottsch's Dungeons (formerly Dungeons2) for Forge 1.20.1

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [3.2.0] - Unreleased

### Added
- **Setup screens for room markers.** In creative, right-click a spawner, chest, pot, sarcophagus, banner or pennant marker to set its options.
- **Banner and pennant markers.** They become random banners and pennants, all of one design in each room.

### Requirements
- GottschCore 2.12.0+.

## [3.1.0] - 2027-01-02

### Added
- **Libraries**, each the lair of a mage: a Brown Mage on the first level, a Red or Brown Mage on the middle levels, and a Black Mage on the deepest. Red and Black Mages sometimes have a pet Hellhound. A level has one library at most.
- Library cabinets, desks, side tables and book coffers hold loot of their own: paper, books and ink, and now and then an enchanted book, a potion or a Dungeon Map. A display case holds a random curio.
- New monsters throughout the dungeon: Kobolds, Giant Cockroaches, Giant Centipedes, Giant Beetles, Fire Beetles, Bombardier Beetles, Stirges and the Carrion Crawler.
- The Shadow, rare and alone from the third level down. It can't be seen in deep darkness and flees bright light. Gold hurts it most.
- Spawn eggs of the new monsters show the monster's face.
- Now and then a Brown Mage roams the dungeon, outside its library.
- Monster spawners on the first three levels can release packs of Kobolds, a pack sometimes takes the place of the Orcs or vermin in a hand-built room on any level, and vermin spawners can release the new bugs alongside the rats.
- Tapestry markers for room builders, 4x3 and 3x3. Each becomes a random tapestry of its size, from a list in the weathering file.

### Changed
- **Dungeons2 is now called Gottsch's Dungeons.** Only the name is new: the mod ID is still `dungeons2`, so your worlds, configs and datapacks carry on as before.
- Potion bottles standing around the dungeon now all hold a potion, good or bad. Many used to be empty.
- The rocks Orcs throw are now tumbling 3D stones.
- New spells for the eye tyrants and the Daemon. The color of the motes around them shows which is coming:
  - **Beholder:** adds Enervation, a beam that drains you and heals it. Cover or a melee hit breaks it. It no longer casts Harm.
  - **Death Tyrant:** adds Harm, and Finger of Death, which goes straight through armor. Raise a shield or take cover.
  - **Spectator:** now casts mostly Harm, and sometimes Paralysis.
  - **Daemon:** throws a Fireball when you are too far off for its fire spouts.
- Paralysis, Harm, Disintegrate, Disarm and Withering Gaze are now 3D bolts instead of flat pictures.

### Fixed
- Two hidden monster spawners that never released anything now do: Orcs in the first level's barracks, and an Orc Shaman at the altar on the fifth.
- Lichen, mold and webs no longer grow over the front of barrels, where they had to be broken before the barrel would open.
- Large stone and mud bricks keep their direction when they turn mossy, so the two halves of a mossy brick meet on every wall, not just the ones facing north.

### Requirements
- GottschCore 2.11.0+, Dungeon Blocks 3.3.0+ and Gottsch's Monster Manual 1.2.0+.

## [3.0.1] - 2026-12-17

### Fixed
- Patches of bedrock no longer appear in some dungeon rooms, hallways and sewer transitions. Bedrock left in 17 room templates now leaves the surrounding terrain in place instead.

## [3.0.0] - 2026-11-01

A ground-up rewrite. Dungeons2 now builds sprawling, multi-floor dungeons deep underground, full of monsters, traps, treasure and secrets, with a boss at the bottom. Nothing carries over from the 1.12 version, so read this as a new mod. The features are described on the mod's page and in the wiki.

### Changed
- **Built on Minecraft's own structure system.** A dungeon's layout is planned up front, then placed chunk by chunk the way vanilla places villages and strongholds, rather than being built in one go.
- **Procedural and hand-built together.** Generated rooms and corridors are mixed with hand-built pieces.
- **Datapacks instead of config sheets.** The stylesheets and chestsheets are gone, and there is no config file for dungeon generation. Placement, materials, room styles, weathering, monsters and loot are all datapack JSON, and a mistake in a pack is reported when it loads.
- **Existing worlds:** dungeons only generate in chunks that haven't been generated yet.

### Added
- The dungeon's own monsters and bosses, plus secret rooms, traps, mimics, sealed tombs, counter-items, Dungeon Maps, a Dungeon Compass, lore books and advancements.
- Optional support for Treasure2 (boss chests) and Enemy Echelons API (monsters that get tougher with depth).

### Requirements
- Forge 1.20.1.
- GottschCore 2.9.0+, Dungeon Blocks 3.1.0+ and Gottsch's Monster Manual 1.1.0+.
- Gottsch Books is bundled inside the jar.
- Optional: Treasure2 4.1.0+ and Enemy Echelons API 1.1.0+.
