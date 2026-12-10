<!-- dte:A3 -->
# Test world: layout (x, z; floor y -60)

Part of the [test world spec](README.md).

- **Hub** (0, 7): polished andesite plaza with dirt paths to every station.
  - Signs at z 3 (x -7..7, every other block): Gem Grounds (-7; [gem grounds](gem-grounds.md)), Extra Recipes (-5), Graveyard (-3), Test World info (-1), Loot Display (1), Combat Arena (3), Glider Tower (5), Infused Gems (7).
  - Signs at z 5: Cairns click sign (-7), New Wing click sign (-5; [New Wing](new-wing.md)), Creepers (-3), Showcase (5), Spider Lair (3, click: tp to (189.5, -60, 0.5) at the lair's west edge, with a Back to Hub sign at (189, 2)), Fresh copy? (7, how to reset).
  - Gem Grounds and Wardrobe signs at (-2/2, 11), facing south.
- **Graveyard** x -44..-14, z -44..-14, mossy cobblestone wall with a gap at x -20..-18.
  - Skeleton row z -18 and zombie row z -24, on coarse dirt: each sitting then lying, facing N, E, S, W (8 per row), with full gear / weapon only / nothing / weapon plus one armor piece.
  - A chest of sleeper items (both poses), a Silk Touch pick, wool, TNT.
  - A white wool pen (x -42..-36, z -36..-30, 3 high) with three sleepers.
  - A mossy stone brick crypt (x -32..-18, z -44..-34) packed with 24 sleepers.
- **Loot on display** x -6..6, z -31..-14.
  - Rows: wall (z -30, on a stone brick wall), stuck (-27), ground (-24), buried (-21), each with an iron sword, bow, trident and golden apple.
  - A shovel chest; an unarmed zombie sleeper at (6, -24) two blocks from an iron axe on the ground.
- **Combat arena** x 14..40, z -44..-14, oak fence, gate at (27, -14).
  - Chest at (24, -12): weapons (Smite V diamond and netherite swords and iron axe, plain sword, bows including Power V, crossbow, shield, arrows, spectral arrows).
  - Chest at (30, -12): iron, diamond and netherite armor, golden apples, steak.
  - 10 sleepers inside: 7 geared at z -40, 3 unarmed at z -30.
- **Extra Recipes** x -30..-14, z -4..12, oak floor.
  - Chest + crafting table, chest + blast furnace, chest + smoker (every recipe's ingredients, and coal).
  - Synthetic Diamond Ore column (-26, 2) next to natural ore (-26, 5); an ore chest (plain, Silk Touch and Fortune III picks; both ores as items).
  - Bamboo Paper and plain paper in item frames on a wall at (-26, 8 / 10), and in a chest.
- **Infused Gems** x 30..46, z 2..14, calcite floor, path from the arena path at (29..38, -1..1).
  - Signs at z 5 (readable from the north) over a row at z 6: chests at x 31 (base gems, effect items), 32/33/34 (21 potions each: normal, splash, lingering), 35 (blaze powder, gunpowder, dragon's breath...); brewing stand 36; lapis/XP chest 40; smithing table 43; grindstone 44; armor chest 45; weapons chest 46.
  - Enchanting table (40, 10) inside a 3-high bookshelf room x 38..42, z 8..12, with a 2-high doorway at (40, 8).
  - Fenced target pen x 30..37, z 9..14 (gate at 33, 9) with a NoAI zombie, skeleton, husk, pig, cow and villager.
  - Shortcut chests: x 37 (a netherite set with 3 Speed gems per piece, a sword and a bow with 2 Poison gems each) and x 38 (finished gems of the working effects, a bonus-effect gem, a drawback gem, a drawback-only gem, and three Infused Gems).
  - More sets in chests at x 45, z 9..13 (signs at x 44): a diamond Tank set, an iron Diver set, a netherite Healer set, a Run test (full netherite Jump Boost set vs helmet and boots only vs leather), and Weapons (every weapon kind with harmful gems, a sword with beneficial gems, a weak tier 1 sword). Drawback gear at (46, 9).
- **Glider tower** x 20..24, z 4..8: hollow stone brick, entrance at (20, 6), ladder inside, oak platform at y -1 (60 blocks up) with a chest of two Gliders, two elytras and rockets (flight 1 and 2).
- **Creeper grove** x 52..82, z -14..16 (own forceload `48 -16 82 16`).
  - Path along z -1..0 from the gems path (x 39..55); gravel viewing strip x 52..55, z -3..3.
  - Trees (3-log trunks, 3x3 crown): oak (63, -6), oak (67, 4), birch (62, 8), spruce (71, -2). Cobblestone wall x 66..69, z -11, 3 high. Boulders (59..60, 1..2) and andesite (72..73, 9). Open ground east of x 76.
  - Creepers `tw_creeper`, persistent, at (64.5, -7.5) and (80.5, 11.5).
  - Info signs face south at z -3 (x 52..55). Click signs face north at z 3: x 52 Reset grove, 53 Throwables, 54 Survival, 55 Creative, 56 Tidy up.
  - **Reset grove** clones a backup copy built at y 198..206 back over y -63..-55 (craters included), and kills and re-summons both creepers. (The builder pack is disabled in the finished world, so signs can't call functions.)
  - Watcher spawning is off here like all spawning (`spawn_mobs false`).
- **Cairns and endermen** x -232..-182, z -10..56 (own forceload `-236 -12 -180 56`).
  - Far west on purpose: endermen judge everything within ~16 blocks of where they stand against the superflat target (air above grass), and they wander and teleport, so every other station is kept 80+ blocks away (near one, they'd strip its paths and gravel). No fence: they teleport over fences.
  - Reached by the hub click sign at (-7, -60, 5): tp to (-206.5, -60, 26.5) facing north. A Back to hub sign at (-201, -60, 22).
  - Finished cairns: `cairn here` seeds 11, 22, 33 at (-222/-207/-192, -60, 42), signs at z 32 facing north.
  - Unfinished cairn: seed 44 at (-218, -60, 6), cut down to its footing and first trunk blocks (`fill -226 -58 -2 -210 -30 14 air`). Builders from `cairn builders` run at (-215.5, -60, 16.5): one per missing block, max 12, each carrying it.
  - Repair corner: dirt pillar (-196, 0) 4 high; cobblestone heap (-192..-191, -2..-1); a 3x3 pit two deep at (-201..-199, 9..11); farmland x -194..-190, z 10..14, kept wet by water at (-192, 12). Caretakers (tag `tw_enderman`) at (-197.5, 5.5) and (-189.5, 4.5).
  - Vigil: five endermen (tag `tw_vigil`) placed around the finished seed 22 cairn take up its ring. Vigil sign at (-199, -60, 32).
  - Signs at z 22 facing south: Endermen, Builders, Caretakers (info); Reset yard (clones the backup at y 198..205 over y -63..-56 for x -232..-182, z -10..22, clears y -55..-30 there, and kills every enderman and item in the yard; the vigil ring is outside it and stays); Endermen (builders plus two caretakers); Survival; Creative; Back to hub.
  - The four `cairn here` sites are saved with the world; verify checks one is still known after a reload.
- **Showcase** x -48..47, z 96..259 (own forceload `-48 96 47 259`, also in verify; `showcase.mcfunction`), far south past the boss arena; hub sign at (5, -60, 5). Built with the mods' own commands.
  - **Flat strip z 96..106:** an "Every totem" chest at (7, -60, 100) with every totem, the Grave Talisman, the Chisel and a Relic Map Shred, plus seeds, saplings and sugar cane for Growth; a sheep and cow pen x -16..-6 for Herding (out of the Poison trap's area); a lava pool over magma for World Tweaks, x 14..22; a sulfur geyser (potent sulfur under two water at (34, -63, 100)); the stone generators x 40..45, z 96..106, a row each with its sign at x 39 (deepslate z 97, crying obsidian z 99: a Soulfire Lava source in the slot over soul sand, walled in at y -59 with a one-block pit at (43, -59, 99) where poured lava runs onto it, and a chest of lava buckets at x 40; basalt 101, blackstone 103, netherrack 105).
  - **Stone plateau** x -46..46, z 108..256, ground y -52, reached by stairs at x -2..2, z 100..107. Superflat ground is only 3 blocks over bedrock, too shallow for crypts (6 deep) and camp rooms (5 deep); on the plateau every crypt is whole (its lowest block is at y -59).
  - **Row A, a yard per crypt wealth** (gates at z 112): small kept pauper at x -32, medium overgrown family at x 0, large kept noble at x 30 (to z 155). Seeds are random, so the layouts differ per build.
  - **Row B, yard states without crypts** (gates at z 172): lone nearly gone at x -36, small collapsed at x -16, medium sunken at x 8, small overgrown at x 34.
  - **Row C, a camp of every kind** (centres at z 212, seeds 20261122..26): medium skeleton at x -34, then small zombie at -14, husk at 4, stray at 22 and bogged at 39. Rosters appear when a player comes near.
  - **Row D, spiders:** a dark stone cave x 19..35, z 239..253 (door on the north side) with a nest built by `/bubbas_reworked_mobs spider nest` (ceiling drop 13), and a sign at (-33, 236) pointing to the spider lair east of the New Wing (giants come only from lairs).
  - Signs at each example, on its north side.

## Paths

- Hub south x -1..1 to avenue A (z 16..17); avenue B z 33..34 (x -47..46); avenue C z 50..51; lanes x -27..-26 and 27..28 from z 18 to 49.
