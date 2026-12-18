<!-- dte:C6,B15,B17,B18,B19 -->
<!-- covers: mods/bubbas_totems_artifacts/* -->
# Bubba's Totems & Artifacts (spec)

A separate mod for **artifacts**: found items that do things potions and enchantments don't. Grave Talisman and all totems live here (owner). Mod id `bubbas_totems_artifacts`, code in `mods/bubbas_totems_artifacts/`, Java package `io.github.bubba8587.bubbas_totems_artifacts`. Version 0.1.0, built, unreleased. Player pages: `player-docs/Projects/Bubba's Totems & Artifacts/` (one page per artifact, plus Totem Statue, Relic Maps, Relic Vaults).

What stays in Reworked Mobs (`specs/undead/README.md`): sleepers, the hearing/disturbance meter, light calming sleepers, bells being loud to sleepers, loot displays, combat, the monster cap, and the `api.Sleepers` hook (see [independence](independence.md)).

Previews (client test screenshots, still current): `docs/previews/totems/`
- `textures-16x-32x.png`, `hotbar-16x-and-32x.png`: the Warding, Keeping, Gathering, Fortification, Growth and Seeking icons at 16x and 32x.
- `gathering-pulling.png`: a held Gathering totem pulling items.
- `seeking-ahead-turned-turned32x.png`: the Seeking needle facing its found structure, turned 90 degrees, and at 32x.

## Design rules for totems (owner)

- Many totems work both **held** (personal, small) and **in a beacon** (area). Most also work as a **statue** (a small area).
- Any rhythm (e.g. a held pulse) shows with vanilla's item cooldown sweep (B19 noHiddenCooldowns); vanilla mechanics first (B17); mobs and players treated the same (B18).
- **No overlap with Infused Gems:** a totem never does what a gem effect already does (e.g. no Totem of Silence: the Silence gem exists). Check `specs/effect-gems/README.md` before proposing a totem.
- Found, never crafted (totems; the Chisel is a tool, crafted).
- Fortification stops explosion block damage only, never through the mobGriefing rule (that would also stop villager farming).

## Parts

- [Shared mechanics and where totems are found](shared-mechanics.md): items, held, numbers, areas, beacon payloads; the loot table of every totem.
- [Grave Talisman](grave-talisman.md): glows near undead, brighter the closer.
- [Totem of Warding](warding.md): held pulse scares monsters; in a beacon, a ward no monster spawns in or enters.
- [Totem of Keeping](keeping.md): a Totem of Undying for the player's items.
- [Totem of Gathering](gathering.md): pulls dropped items; in a beacon or statue, a floating ring a hopper collects.
- [Totem of Fortification](fortification.md): explosions break no blocks near it.
- [Totem of Growth](growth.md): extra random ticks for plants, and plants dropped seeds.
- [Totem of Seeking](seeking.md): a compass to random structures and biomes; its statue fills maps.
- [Totem of Herding](herding.md): livestock follow; a pasture without fences; bound to a mount, it whistles it to you.
- [Totem of Clear Skies](clear-skies.md): ends a storm for a lightning strike, on you or on its statue; no weather in its area.
- [Totem of the North Wind](north-wind.md): a gust for gliders.
- [Totem of the Beginning](beginning.md): the ground ripples back toward how it generated.
- [Totem of the End](end.md): endermen treat the holder as kin; aimed teleport.
- [Totem of Sifting](statues.md#totem-of-sifting-owner-2026-12-18-a-pretty-statue-for-now): decorative, dormant until the Sift; its statue stands pre-placed in The Beginning.
- [Totem statue](statues.md): the one shared statue block, each statue's area effect, totem art, the Totem of Undying statue.
- [Relic maps and relic vaults](relics.md): shreds, combined maps, cartographer trades, seeded vaults, crypt vaults, the rune panel that opens a vault.
- [Echoes and the Unending charge](echoes.md): the Totem of Unending's cost and reward: ghostly copies of the carrier that vanish when stared at and come back behind them; a bar that pays for placed blocks; the Echo Sword and Echo Upgrade smithing template.
- [Echo Armor](echo-armor.md): diamond armor upgraded with the Echo Upgrade template and an echo shard; echoes a share of hits back as true damage and pushes the wearer clear.
- [The Chisel](chisel.md): carves vanilla's enchanting runes on any full block face; shaded in the block's texture, glowing white when powered or solved.
- [The Beginning dimension](the-beginning.md): serene floating nexus dimension, 14-rune white gates, double-back dimension linking, Finality sanctuary, Totem of Unending, and Gem-Armored Apparitions.
- [Links to other mods, moved pieces, tooling](independence.md): what this mod takes from the Bubba's mods it requires.
- [Milestone test objectives](tests.md).

## Open

Owner decisions still pending (built as described in the parts until decided):

- **Mob holders:** should mobs holding a Totem of Warding pulse, and may woken undead pick one up? (built as yes, agent's choice)
- **Names:** the Grave Talisman's name; the Totem of Growth's name (owner wanted a verb-like word).
- **Builder's calls to review:** Keeping counts anywhere in the inventory and keeps XP levels; the totem loot tables and chances; Gathering's beacon ring; Growth's strength; the Beginning's ripple choices (what counts as built, protection radius) and the End's landing choices and End city 5 %; the RARE rarity of both; trapped monsters in a ward fight rather than cower.
- **Herding** counts every animal except tamed pets, so bees, axolotls and the like too (builder).
- **North Wind statue:** gusts gliders within 5 blocks (builder's choice), or decorative only?
- **Gathering ring look:** functional but plain (items orbit at the beacon's top). Slower, or a second ring for XP? Statue ring size (radius 1.0, 1.1 up) to playtest.
- **Art:** person-made statue designs and mod icon (B14); the Gathering texture reads like gingerbread; the Herding and Clear Skies items and statues are builder art (`docs/art-todo.md`).
- **Numbers to playtest:** every value in `TotemsTuning` and `WardingTuning`.
- **Shred runes:** should shreds show some of their map's runes, and how? (none until decided; owner, 2026-12-06)
- **Relic vaults:** should some crypt vaults carry a name too (two places per name)? The whole shred becomes a map only once it's in a player's inventory: OK, or unfold on right-click? Tune 35 % of noble crypts with a vault and 30 % totem chance per grand vault (about 0.6 totems plus the pedestal's prize per grand vault).

## Milestone test objectives

In [tests.md](tests.md): how to run the suites, the core suite (one test per mechanic), the milestone classes, the client parts and the objectives without a test yet.
