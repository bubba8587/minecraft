<!-- dte:A3 -->
# Status board

Every feature of every project, and where it stands. Last checked against the code on `develop`: 2026-12-08.

| Mark | Means |
|---|---|
| **built** | in `develop` now, playable |
| **in progress** | an agent is building it (branch named) |
| **designed** | decided by the owner, nobody building it yet |
| **parked** | waiting; see `BACKLOG.md` |
| **dropped** | decided against; kept here so nobody builds it |

**Keeping it current:**
- Whoever merges a branch moves its lines to **built** in the same commit.
- Whoever starts a feature marks it **in progress** with the branch name.
- A newly decided feature gets a **designed** line.
- Before marking a line **built**, check it in the mod's source; the specs are not proof.
- Each line is one short phrase and a link to the spec section.
- Owner decisions still open are in each spec's "Open" section, not here.

Nothing is released yet: every mod is 0.1.0 in `develop` (the Extra Recipes datapack 1.1.0). Our mods require each other (B22 oneModSet), so they release in waves ([releasing.md](releasing.md#release-waves)).

## Bubba's Reworked Mobs

**Undead** ([spec](undead/README.md))
- built: sleeping undead as blocks, noise meter, stirring, chain waking ([§](undead/hearing-and-waking.md))
- built: face-down sleepers for every kind ([§](undead/robbing-and-mining.md#face-down-sleepers))
- built: waking in tight spots ([§](undead/hearing-and-waking.md#waking-in-tight-spots))
- built: husk sleepers burst from sand, stray sleepers crack out of ice ([§](undead/variants.md))
- built: bogged lurk in water instead of sleeping ([§](undead/variants.md))
- built: Frostbite sleepers frozen in clear ice in Ice Caves; woken, their hits freeze ([§](undead/variants.md#frostbites))
- built: robbing sleepers ([§](undead/robbing-and-mining.md))
- built: mining and placing sleepers with Silk Touch ([§](undead/robbing-and-mining.md#mining-and-placing-sleepers))
- built: loot on display, buried loot, undead grab loot ([§](undead/loot-displays.md))
- built: woken undead: armor-shred streaks, Smite kills (any undead but bosses), arrow rules, zombie shamble, drifting into groups ([§](undead/tuning.md))
- built: light and bells calm or wake sleepers ([§](undead/calming-and-api.md))
- built: natural monster spawns cut to 15 % ([§](undead/natural-spawning.md))
- built: back to sleep at dawn ([§](undead/dawn.md))
- built: fire as a weak ward ([§](undead/fire-ward.md))
- built: drowned sleepers in shipwrecks ([§](undead/shipwrecks.md))
- built: sneak + middle click lays the held item on the ground anywhere ([§](undead/loot-displays.md#placing-displays))
- designed: hybrid sleeper bodies and real 16x/32x body art, before release ([§](undead/sleeper-blocks.md))
- parked: the bury-break system, more sleeper kinds ([§](undead/README.md#scope-and-variants))

**Graveyards** ([spec](graveyards.md))
- built: gravestone block ([§](graveyards.md#gravestones))
- built: crypt yards, 4 sizes, 5 states of decay ([§](graveyards.md#crypt-yards-surface))
- built: the resting dead ([§](graveyards.md#the-resting-dead))
- built: pauper, family and noble crypts ([§](graveyards.md#crypts-underground))
- built: noble crypt burial goods ([§](graveyards.md#noble-crypt-loot))
- built: desert and snowy yards ([§](graveyards.md#desert-and-snowy-yards))
- built: will-o'-wisps ([§](graveyards.md#will-o-wisps))
- built: noble dead in gemmed armor (Infused Gems) ([§](graveyards.md#noble-dead-in-gemmed-armor))
- built: a Warding statue (Totems & Artifacts) among each crypt wing's sleepers, with a clear aisle past it ([§](graveyards.md#warding-statues-in-crypts))
- built: `graveyard place` and `graveyard build` commands, recorded as real crypt yards ([§](graveyards.md#command))
- dropped: standalone hillside crypts (owner, 2026-12-04) ([§](graveyards.md#crypts-underground))

**Monster camps** ([spec](monster-camps/README.md))
- built: camps with rosters, leaders, banner keys, daily reset ([§](monster-camps/camp-basics.md))
- built: camp minds with a way out: a mob walking home fights back when hit, gives up on a walled-off home and retries; lone patrol members patrol again later; the seated Boss Piglin stands and fights when hit ([§](monster-camps/minds.md))
- built: camp shade and underground room ([§](monster-camps/shade.md))
- built: a lit fire quiets a camp ([§](monster-camps/banners-and-resets.md#lighting-a-fire-quiets-a-camp-owner))
- built: camp patrols ([§](monster-camps/patrols.md))
- built: stables ([§](monster-camps/stables.md))
- built: chest tiers ([§](monster-camps/chest-tiers.md))
- built: camps as mini dungeons: floors under the camp, guards posted per floor ([§](monster-camps/dungeons.md))
- built: pillager outposts as camps: no endless spawning, a captain and 6 pillagers, the watchtower banners as the key ([§](monster-camps/banners-and-resets.md#pillager-outposts-are-camps-of-pillagers-owner))
- built: explorer maps from cartographers to graveyards, camps and Fabricators (the Fabricator map marks the Fabricator itself) ([§](monster-camps/placement-and-maps.md#maps-owner))
- built: Frostbite camps: half the camps in cold biomes, ice masonry floors, cyan banners ([§](monster-camps/camp-basics.md))
- built: Nether outposts, the piglin kind: crimson forest and Nether wastes, gilded gate, hoglin pen, portal room ([§](monster-camps/nether-outposts.md))
- built: trader posts; the wandering trader and its three specialist visitors arrive at nearby posts with their llamas penned ([§](monster-camps/trader-posts.md)); the visitors come from Bubba's Wander through the `TraderPostArrivals` hook
- dropped: overworld piglin outposts (owner: vanilla zombification) ([§](monster-camps/nether-outposts.md))

**Spiders** ([spec](spiders/README.md))
- built: cave nests, dropping and latching spiders ([§](spiders/nests.md))
- built: giant spiders ([§](spiders/giants.md))
- built: giant spider lairs: giants come only from them (no natural spawning); vanilla giant trees under a dome of cobweb, woken, refilled and cleared like camps ([§](spiders/lairs.md))
- built: spun webs ([§](spiders/webs.md))
- built: cocoons ([§](spiders/cocoons.md))
- built: spider minds with a way out: giants walk steadily (no more spinning on the spot), rest in their web by day, give up a walled-off perch instead of climbing through blocks; nest spiders hiss before they drop; creative players are let go ([§](spiders/giants.md))
- built: giants prowl off the perch and haul to their own webs ([§](spiders/giants.md#prowling-and-own-webs-backlog-playtest-fixes-5-and-6-built-2026-11-24))
- built: walls and ceilings (Stormie's Spiders, required) ([§](spiders/README.md#walls-and-ceilings-owner-2026-11-22))

**Creepers** ([spec](creepers/README.md))
- built: watcher creepers at night (a new one wherever no other watcher is within 48 blocks), startle meter, peekaboo ([§](creepers/senses-and-fuse.md))
- built: creeper minds with a way out: straight back-off steps in the open instead of zig-zags, a flinch before fleeing, pillar creepers dig on the far side and drop a frozen build after 3 s; the audit's bugs fixed (a melee hit during the hiss counts, the hiss target stays fixed, jumps don't count as fast, one count per arrow, blasts don't chain, spawner creepers stay vanilla, path length only while watching) ([§](creepers/minds.md))
- built: pillar creepers stack their own cover on open ground ([§](creepers/pillars.md))
- built: biome skins ([§](creepers/biome-skins.md))
- built: cave creepers ([§](creepers/caves.md))
- built: charged and spawner creepers stay vanilla ([§](creepers/design.md#charged-creepers))
- built: `show_meters` game rule for the creeper and drowned meters (off by default) ([§](creepers/senses-and-fuse.md))

**Drowned** ([spec](drowned/README.md))
- built: shore lurkers that sink when stared at ([§](drowned/README.md#the-lurker))
- built: grab by the ankle, drag to deep water, grip meter, extra holders ([§](drowned/grip-and-poses.md#the-grip))
- built: no thrown tridents; tridents in buried treasure ([§](drowned/README.md#setup))
- built: drowned and bogged minds with a way out: give up unreachable spots, a lunge wind-up and time cap, a back-off after letting go or being hit, holds end when the player goes creative ([§](drowned/mind.md#player-actions))
- built: drowned hunt players in boats: pound the hull until it breaks, then grab the rider ([§](drowned/mind.md#the-mind))
- designed: a "drowned shore" test world station (idea) ([§](drowned/tests.md#test-world-station-idea-designed-not-built))

**Endermen** ([spec](endermen/README.md))
- built: caretaker endermen repair terrain and fill holes ([§](endermen/design.md#two-jobs))
- built: enderman minds with a way out: a block with nowhere to go ends with a teleport away, walled-off spots are given up and skipped, never a block inside a player; trades called off when the enderman is hit ([§](endermen/minds.md))
- built: cairns: sites, spawning, builders, vigil, glow ([§](endermen/how-its-built.md))
- built: seven cairn forms ([§](endermen/cairns.md#cairn-forms-built-2026-11-22-agent-2-owner-sure-add-as-much-variety-as-you-like))
- built: cairn offering and the ripple (for Totems) ([§](endermen/ripple-and-pulse.md))
- built: endermen trading at cairns (trade pad, random answers) ([§](endermen/trading.md))

**Ancient Fabricators** ([spec](mob-factory/README.md))
- built: a Fabricator beside every ancient city: look, teleporter, hidden spawner, Warden, debuffs, loot ([§](mob-factory/running.md))
- built: secrets and the lower city ([§](mob-factory/secrets.md))
- built: Fabricators as real structures with their own placement grid in deep dark biomes, linking to nearby ancient cities when within reach; `/locate`, explorer maps and Seeking point straight at them ([§](mob-factory/real-structures.md))
- built: the office jukebox loops disc 13 through vanilla's jukebox playlist (an empty chest on top) ([§](mob-factory/design.md))
- parked: why challenge a Fabricator, totem of spawning ([§](mob-factory/README.md#parked))

**Wither Captain** ([spec](wither-captain.md))
- built: Wither Captain: boss bar, summoning phase with pose, aura and particles, rare in fortresses ([§](wither-captain.md#the-wither-captain))
- built: Soulfire Blazes and charges, summoned and rare in soul sand valleys ([§](wither-captain.md#soulfire-blazes))
- built: Captain's Helm with worn horns and soul fire immunity ([§](wither-captain.md#captains-helm))
- built: Nether Star Shards, four craft a nether star ([§](wither-captain.md#nether-star-shard))

**Boss Piglin** ([spec](boss-piglin.md))
- built: the Boss Piglin on a Nether outpost's throne: sits, flees, slaps when cornered, escapes through the portal ([§](boss-piglin.md#behaviour))
- built: the zombified Boss Piglin, what he becomes outside the Nether ([§](boss-piglin.md#zombified-boss-piglin-owner-2026-11-25--2026-11-29-built-2026-11-29))

**Soulfire** ([spec](soulfire.md))
- built: soul blaze materials ([§](soulfire.md#soul-blaze-materials-owner))
- built: Soulfire burning ([§](soulfire.md#soulfire-burning-owner))
- built: Soulguard ([§](soulfire.md#soulguard-owner))
- built: Soulflame and Soulfire Aspect, soul sand valley skeletons with Soulflame bows ([§](soulfire.md#soulflame-and-soulfire-aspect-owner-2026-12-03))
- built: Eye of the Soul and Phasing ([§](soulfire.md#eye-of-the-soul-phasing-owner-2026-11-25))

**Slimes & Slime Geodes** ([spec](slimes.md))
- built: half-open Slime Geodes (underground and aboveground in Swamps) with mud/honey/slime layers and Budding Slime blocks ([§](slimes.md))
- built: first-visit initial Slime spawns, weighted Small Slime budding cap, and geode clearing when all Budding Slime blocks are broken ([§](slimes.md))
- built: Slime damage immunities (plain weapons/fists bounce off; vulnerable to water, Splash Water Bottles, fire, magic, and enchanted/gemmed weapons) ([§](slimes.md))
- built: Slime same-size merging up to size 8 Largest Slime, and Largest Slime non-boss mob absorption (+10% scale up to +100%, +8 max HP) ([§](slimes.md))

## Bubba's Totems & Artifacts ([spec](totems-artifacts/README.md))
- built: Grave Talisman, glows near undead, in crypt chests ([§](totems-artifacts/grave-talisman.md))
- built: Totem of Warding, held and in a beacon; a monster inside a ward walks out the nearest open side ([§](totems-artifacts/warding.md))
- built: linked Warding statues: 12 to 40 blocks apart they form walls, and a closed loop wards its inside ([§](totems-artifacts/warding.md#statue-links-owner-2026-12-06))
- built: Totem of Keeping ([§](totems-artifacts/keeping.md))
- built: Totem of Gathering: held; in a beacon, a floating ring of items and XP for a side hopper ([§](totems-artifacts/gathering.md))
- built: Totem of Fortification ([§](totems-artifacts/fortification.md))
- built: Totem of Growth, also plants dropped seeds ([§](totems-artifacts/growth.md))
- built: Totem of Seeking ([§](totems-artifacts/seeking.md))
- built: Totem of Herding ([§](totems-artifacts/herding.md))
- built: Totem of Clear Skies ([§](totems-artifacts/clear-skies.md))
- built: Totem of the North Wind: a rocket boost while gliding; in a beacon or as a statue, for gliders in the area ([§](totems-artifacts/north-wind.md))
- built: Totem of the Beginning: a reusable pulse with a cooldown and per-block odds; beacons and statues pulse the ground directly every 60 s ([§](totems-artifacts/beginning.md))
- built: Totem of the End ([§](totems-artifacts/end.md))
- built: a statue for every totem, standing on a floor, giving its totem's effect in a small radius; pick block gives its totem ([§](totems-artifacts/statues.md))
- built: relic map shreds, combined into relic maps that lead to seeded relic vaults; vaults behind some noble crypts ([§](totems-artifacts/relics.md))
- built: the Chisel: carves vanilla's enchanting runes into block faces (shaded in the block's own texture), glowing white when powered or solved; a picked rune (or None, which clears a face) shows on its slot and middle-click copies a face's rune ([§](totems-artifacts/chisel.md))
- built: rune panels open named relic vaults (vanilla vault blocks); the map shows the code, some cells start carved, and enchanting glyphs fly from a solved panel into its vaults; checked end to end (craft the map, chisel the code, the vault pays out) ([§](totems-artifacts/relics.md#the-rune-panel))
- built: relic vaults are a prize, not a treasure room: a few chests, a pedestal weapon or statue, a gem (Infused Gems) ([§](totems-artifacts/relics.md))
- parked: Grave Talisman as a rare sleeper drop ([§](totems-artifacts/grave-talisman.md))

## Bubba's Infused Gems ([spec](effect-gems/README.md))
- built: brew, enchant, socket and grind gems; 40 effects worn and on weapons ([§](effect-gems/stations.md))
- built: gems beyond potions: Wind Burst, Weaving, Oozing, Silence, Ender, Breeze ([§](effect-gems/beyond-potions.md))
- built: gem inversion at the brewing stand ([§](effect-gems/stations.md#gem-inversion-owner))
- built: Turtle Master shell up only while sneaking ([§](effect-gems/balance.md#owners-answers-to-the-balance-models-questions-2026-11-14))
- built: Absorption refill shown as a cooldown sweep ([§](effect-gems/worn-effects.md#worn-effects))
- built: loot gems and gemmed mob gear ([§](effect-gems/loot.md))
- built: gems in Reworked Beacons ([§](effect-gems/beacons.md))
- built: `/gems` and `/gems kit` ([§](effect-gems/command.md))
- built: the Freezing gem, brewed from the Freezing potion: worn, a chill that slows but never freezes solid; on a weapon, vanilla Freezing ([§](effect-gems/stations.md#brewing))
- parked: per-weapon tuning; Silence and Breeze on weapons ([§](effect-gems/README.md#open))

## Bubba's Reworked Beacons ([spec](reworked-beacons.md))
- built: one item slot; payload API for other mods ([§](reworked-beacons.md#payload-api-the-hook-other-mods-use))
- built: pyramid caps Base Power; every living thing in range ([§](reworked-beacons.md#the-beacon-owner-decisions))
- built: standalone unconsumed items for the six vanilla powers ([§](reworked-beacons.md#standalone-reworked-beacons-without-infused-gems-owner-2026-11-16))
- built: upside-down beacons and underground pairs ([§](reworked-beacons.md#range))
- built: compatibility checked against beacon mods (`beyondbasicbeacons` in `breaks`; Underground Beacons and Extended Beacon Range pass milestone tests) ([§](compat.md))

## Bubba's Reworked Mining ([spec](reworked-mining.md))
- built: the plateau curve: diamond at vanilla speed, netherite faster, everything below iron on one slower plateau per block kind, deepslate hit hardest ([§](reworked-mining.md#the-curve-owner-2026-11-29))
- built: drops follow vanilla's harvest rules; a "won't drop" tink and particle cue ([§](reworked-mining.md#wont-drop-reads-clearly-owner-2026-11-29-built-2026-11-29))
- built: stronger Efficiency (every level beats vanilla) and Unbreaking ([§](reworked-mining.md#the-curve-owner-2026-11-29))
- built: rare finds from stone and deepslate ([§](reworked-mining.md#rare-finds-in-plain-stone-owner-2026-11-22))
- built: True Unbreaking, a rare loot book ([§](reworked-mining.md#true-unbreaking-owner-2026-11-22))
- built: quartz tools and armor for the Nether ([§](reworked-mining.md#quartz-tools-and-armor-owner-2026-11-22))

## Bubba's Extra Recipes ([datapack spec](extra-recipes.md), [mod spec](extra-recipes-mod.md))
- built: datapack 1.1.0 with 16 recipes ([§](extra-recipes.md))
- built: renewable gunpowder from calcite, coal or charcoal, and sulfur spikes ([§](extra-recipes.md#gunpowder))
- built: companion mod bundling the datapack and 16x/32x packs ([§](extra-recipes-mod.md#bundled-packs))
- built: the Glider ([§](extra-recipes-mod.md#glider))
- built: Quartz Shards from blasting andesite, diorite, granite, and netherrack ([§](extra-recipes-mod.md#quartz-shard))
- built: Synthetic Diamond Ore ([§](extra-recipes-mod.md#synthetic-diamond-ore))
- parked: person-made Glider art and mod icon ([§](extra-recipes-mod.md#open))

## Bubba's World Tweaks ([spec](world-tweaks/README.md))
- built: lava bubbles over magma ([§](world-tweaks/lava.md#lava-bubbles))
- built: lava geysers with black smoke, erupting and visible from the air ([§](world-tweaks/lava.md#lava-geysers))
- built: lift and speed from lava and sulfur geysers ([§](world-tweaks/lava.md#lift-and-boost))
- built: stone generators: deepslate on bedrock, end stone in the End, blackstone and netherrack from blue ice ([§](world-tweaks/generators.md))
- built: Soulfire Lava: Nether-only cyan pools in Soul Sand Valleys, Soulfire burning & arrow ignition, 40,000-tick fuel, dripstone conversion of full lava cauldrons, soul bubbles over soul sand, Blaze → Soulfire Blaze conversion, and Crying Obsidian / Obsidian / Magma generators ([§](world-tweaks/soulfire-lava.md))
- built: lava fishing in lava and Soulfire Lava, with six lava fish (recoloured vanilla fish and a drawn Bonefish) and their own catch tables ([§](world-tweaks/lava-fishing.md))
- built: bubble art redrawn from vanilla lava, soot plume, slow and sparse bubbles ([§](world-tweaks/lava.md#art))
- built: Parasitic: rare (table, books, random loot), mends with health, never with True Unbreaking ([§](world-tweaks/parasitic.md))
- built: deep-sea fortresses ([§](world-tweaks/deepsea-fortresses.md))
- built: Amethyst Golem: records note blocks, sings them back on its jukebox, whole-song tuning, dances to discs, wind chime when empty, four name-tag variants ([§](world-tweaks/amethyst-golem.md))
- built: Scuttler Golem (sculk ant): carries whole barrels underground between rune-addressed 2x2 sculk patches and ceiling-marked floor spots (up to 8 barrels within 5 blocks, ceiling height 2–5, with sculk/ceiling rune glow states) ([§](world-tweaks/scuttler-golem.md))
- built: Stoker Golem (chiseled polished blackstone): works furnaces, smokers, and blast furnaces from nearby chests ([§](world-tweaks/stoker-golem.md))
- built: Tether Golem (Lodestone cave-diver): hovers in Shulker-bullet cardinal steps, trails a tidy End Rod return line, requires clear-top Lodestones (red-orange trail when blocked), shuttles leashed cargo between up to 4 remembered Lodestones (players swing free on the lead; legs can be re-recorded), a mind on `Phases`, with its own sounds ([§](world-tweaks/tether-golem.md))
- built: Rope & Swinging Vines: Loom-woven (1 Wool → 2 Rope, 1 Vine → 1 Swinging Vine), up to 64 blocks, grabbed not climbed as ladders, steady Tripwire Hook signal, sagging spans, rigid pendulum swinging at the rope's true length, and natural canopy vines with snap odds, common in jungles ([§](world-tweaks/ropes-and-vines.md))
- built: The Glimmer: golden-yellow light-settling Allay (sneak + Glowstone Dust) with 5-state mind, open-space scorer, 3-stage light ramp (5 → 10 → 15), one spot per Glimmer, and no fear ([§](world-tweaks/glimmer.md))
- built: two extra inventory rows on every screen, creative included ([§](world-tweaks/inventory-rows.md))
- parked: The Gust, a wind-spirit idea (owner, 2026-12-04: later, hard to balance; `BACKLOG.md`)

## Bubba's Wander ([spec](wanderings/README.md))
- built: Wanderite item and Block of Wanderite ([§](wanderings/wanderite.md#wanderite), [§](wanderings/wanderite.md#block-of-wanderite))
- built: sites recorded on their chunk, checked on any block change or a player standing in a ring, paying one Wanderite once with a chime tune ([§](wanderings/sites.md#sites))
- built: lone block (mossy cobblestone, sandstone, packed ice), dig pattern, cold campfire (hilltops, cave mouths, cave rooms), mushroom ring, stepping stones and complete the pattern above ground and in caves; flower ring, standing stones, trilithon, twin boulders, lily pad dive, flower pots on a bench and rune monoliths above ground; offering pedestals above ground and in caves; hanging bells chained under big cavern roofs and deep overhangs; rune patterns in caves; one land try per 400 chunks, one water try per 196 and one cave try per 289, spaced on vanilla's random-spread grid ([§](wanderings/sites.md#where-sites-go))
- built: wishing wells, flagpoles (with Reworked Mobs' resting dead) and look-throughs (with a peak variant; pumpkins on dry land only) as worldgen structures, and glide rings: aerial courses of 6 to 9 weathered rings off mountainsides, else a single cliff-edge ring, about 1 in 6,000 chunks, each course paying once per world; no two structures within 64 blocks ([§](wanderings/structures.md))
- built: Wandering Explorer, Wandering Apothecary and Wandering Drover sharing the Wandering Trader spawn pool (40/20/20/20 %), visiting Reworked Mobs' trader posts ([§](wanderings/visitors.md#wandering-visitors))
- built: a Wanderite trade tier at the Wandering Trader and the three Wandering Visitors, 3 trades per visit ([§](wanderings/visitors.md#wanderite-trades))
- built: Totems & Artifacts, Reworked Mobs and Infused Gems as dependencies (B22 oneModSet): rune patterns, the Explorer's relic map shred, trader post arrivals, the flagpole's resting dead, the Apothecary's gem trade ([§](wanderings/README.md#compatibility))
- dropped: item frames, target blocks, polished stone in caves, flower counting or breaking in order, a treeline gap, desert wells, abandoned camps, a ring around a giant mushroom, waterfall plunges, anything in the Nether ([§](wanderings/README.md#kinds-still-to-build))

## Repo
- built: every project is on Minecraft 26.4 ([§](build.md))
- designed (low priority, owner): settings for every mod: game rules in a per-mod category, structure datapacks at world creation, optional Mod Menu button ([§](settings.md))
- built: advancements for every mod, 136 in all, from one source file per mod ([§](advancements.md))
- built: test world with stations for most features (the New Wing adds golems, ropes, the Glimmer, the wandering traders, lava fishing and Reworked Mining), and a natural world with examples of the rest; gaps listed in [testworld/stations.md](testworld/stations.md)
- built: the whole set's tick budget: a busy scene report and a milestone check ([§](quality/tick-budget.md))
- built: the playtest mirror, `tools/probe.py`: the owner's world rebuilt from a seed and position, with a screenshot ([§](quality.md))
- built: release pipeline: tags publish from CI, release waves follow `depends`, the Extra Recipes datapack and pack release too ([§](releasing.md))
- parked: compatibility tests before releases (`BACKLOG.md`, Repo)
