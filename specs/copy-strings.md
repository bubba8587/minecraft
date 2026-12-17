<!-- dte:A3 -->
<!-- covers: tools/posters/make.py, docs/research/store-text-drafts-* -->
# Poster and marketing copy (spec)

Rules and approved copy for posters, Modrinth pages (`mods/<mod>/MODRINTH.md`), and social posts. The guardrails below exist mainly to keep generic AI/hype copy out of player-facing marketing. READMEs and player docs follow `specs/player-docs.md`.

How to use it:
- **Allowed** strings set the baseline voice and claims: direct, plain, concrete, and accurate to the current build. Update them when mechanics change rather than letting store pages go stale, while keeping the same tone.
- **Not allowed** strings, and anything close to their style (punchy fake-trailer taglines, melodramatic fragments, vague hype), are never used.
- Check any major new marketing angle with the owner before publishing a poster or release.

## All projects

- **No splash text** on posters (the yellow tilted Minecraft-title text). Not allowed anywhere.
- **"Bubba's" only where required** (project title, package/mod ID): inside body copy, use short names ("Infused Gems", "Reworked Mobs").
- **Never mention the art** (textures, models, placeholder art, how finished it looks).
- **Only what the current build has.** A feature planned for a later Minecraft version gets a `[Coming in <version>]:` tag and stays off Modrinth pages until that version ships and the feature is built; drop the tag then. No line carries one now.
- **Cross-mod requirements** carry a bracketed note when shown standalone (e.g., `[Requires Reworked Beacons]`).

## Reworked Mobs

### Must
- (open: waiting on the owner)

### Allowed

Descriptive strings:
- Undead mobs can be found sleeping throughout the world, and are woken by sound.
- You can loot the sleeping undead, but it may wake them up!
- Woken undead pick up nearby weapons.
- Creepers are creepy: they hide behind walls and watch you.
- Endermen build cairns, can trade with you, and restore the natural world.
- Drowned lie in wait at the shores and drag players and livestock to the depths.
- Spiders have real webs underground, drop onto players and livestock, and bind them in cocoons.
- Watch out for giant spiders in the tallest forests.
- Most random natural mob spawning has been heavily reduced and replaced by enemy camp structures.
- Ancient Fabricators lie near Ancient Cities—discover their secrets.
- Will-o'-wisps lead you to nearby graveyards.
- Graveyard structures often contain crypts with sleeping undead soldiers and valuable loot.

- Frostbites can be found as Sleeping Undead, frozen in ice in Ice Caves, as well as in Monster Camps in cold biomes.

Feature names: Sleeping Undead, Crypt Yards, Ancient Fabricators, Enderman Cairns, Monster Camps, Trader Posts, Giant Spiders, Watcher Creepers, Will-o'-Wisps, Wither Captain, Soulfire Blaze, Boss Piglin.

### Not allowed
- The looping Ancient Fabricator jukebox: not for posters or marketing.
- Subtitles: "Mobs that live somewhere", "Monsters come from places now", "Fewer monsters. Better ones.", "The overworld fights back, quietly", "A rework of Minecraft's mobs, one family at a time".
- Blurbs: "The dead sleep in crypt yards. Make noise and they get up.", "Creepers watch. Endermen build. Something hums below.", "Every graveyard is a dungeon. Every crypt is asleep. Keep it that way.", "That creeper's been watching you for three nights. It's fine. Just don't run.", "The water's edge was never safe. Now it's personal.", "Look up before you mine that cave.", "Monsters don't just appear in the dark anymore. They come from somewhere, and you can go there."
- Splashes: "Shhh, they're sleeping!", "It's watching you...", "Don't turn your back on the water.", "Mind the ceiling."

## Totems & Artifacts

### Must
- (none yet)

### Allowed

Descriptive strings:
- Find new Totems throughout the world for utility in your hand, placed as a statue, or inside a Beacon. [Requires Reworked Beacons]
- Use the Grave Talisman to detect nearby undead.
- The Totem of Warding causes mobs to run away and keeps the dead from rising.
- Hold on to your inventory upon death with the Totem of Keeping.
- The Totem of Gathering pulls items and XP toward its holder or location.
- The Totem of Fortification protects areas from explosions.
- The Totem of Growth accelerates crop growth and replants seeds in valid areas—try it with a tree farm!
- The Totem of Seeking leads you somewhere new, and remembers where it has been.
- There's a mysterious, ancient power hidden in the Totem of the Beginning... [Requires Reworked Mobs]
- The Totem of Herding draws animals to your hand, and keeps them from wandering when placed down.
- The Totem of the End grants you the power and status of an Enderman.
- Chase away storms with the Totem of Clear Skies.
- The Totem of the North Wind grants boosts in flight.
- Find Relic Map shreds in chests. Piece the right ones together to form a map leading to rare Relic Vaults, which commonly hold Totems and socketed armor and weapons. [Requires Infused Gems]

Feature names: Totems, Artifacts, Grave Talisman, every "Totem of ..." name, Totem Statues, Relic Maps, Relic Vaults.

### Not allowed
- Any mention of the art (see All projects).
- Relic Map shreds in Ice Cave chests (not built).
- Generic hype openers like "Rare totems can be found throughout the world, and do things potions and enchantments can't."

## Infused Gems

### Must
- (none yet)

### Allowed

Descriptive strings:
- Say goodbye to time-limited potions—with Infused Gems, you can distill a potion's effect into a gem at a Brewing Stand and Enchanting Table, then socket it into your armor or weapons for a permanent effect.
- Socket a full set of 12 perfect Nether Star-based gems into Netherite armor for the strongest results.
- Gems found throughout the world may come with minor secondary or tertiary effects, good or bad.
- Some gems are brewed with rare items instead of potions.
- Some gems can only be found as loot.
- Place a gem in a Beacon to apply its effect to everything in range. [Requires Reworked Beacons] This overrides vanilla Beacon behavior.

- A new Freezing Gem, brewed from the new Freezing Potion.

Feature names: Infused Gems, Gems.

### Not allowed
- "armor and tools" (gems only socket into armor and weapons, not pickaxes/shovels/hoes).
- Replaced hype/command drafts: "Brew any potion into a gem, enchant it, and socket it...", "Stack gems of the same effect to make it stronger...", "Some gems are powerful but come with a drawback...", "Use a golden apple instead of a potion...", "Type /gems to see every effect your gear is giving you."

## Reworked Beacons

### Must
- (none yet)

### Allowed

Descriptive strings:
- Switches beacons from consumed ingots to reusable items (Amethyst, Quartz, Ender Pearl, Diamond, Prismarine Shard, or Nether Star—one for each of vanilla's six powers).
- Beacon effects apply equally to all living entities in range.
- Paired Beacons: pair a beacon with an upside-down beacon above it for a wider horizontal area of effect that works underground without sky access.
- Infused Gems and Totems & Artifacts build on it. With Infused Gems, beacons run on Infused Gems instead of the default items and broadcast that gem's effect. Totems from Totems & Artifacts also broadcast their effects (except the Totem of Undying).

Feature names: Reworked Beacons, Paired Beacons, Upside-Down Beacons.

### Not allowed
- Pyramid size or range as a selling point (unchanged from vanilla).
- Replaced drafts: "Beacons are reworked: put one item in the slot...", "Pick a beacon's power with Amethyst, Quartz...", "Your pyramid sets how far the beacon reaches...", "No more power buttons, and no more emerald and iron payments."

## Reworked Mining

### Must
- (none yet)

### Allowed

Descriptive strings:
- Fists, wooden, and stone pickaxes are slower and weaker. Deepslate mines significantly slower and deals extra durability damage to any tool weaker than diamond, while the Efficiency enchantment is stronger and much more valuable.
- Mining stone and deepslate has a small chance to drop iron and gold nuggets, and a tiny chance to drop more valuable gems.
- The rare True Unbreaking enchanted book prevents an item from ever taking durability damage again.
- Quartz tools and armor sit near copper and iron, with extra efficiency in the Nether.

Feature names: Reworked Mining, Rare Finds, True Unbreaking, Quartz Tools, Quartz Armor.

### Not allowed
- Ice Cave rare finds (not built).
- Replaced drafts: "Tools are now a real progression...", "Netherite now mines faster than vanilla.", "Efficiency and Unbreaking are worth chasing...", "Find the rare True Unbreaking enchantment in chests...", "Quartz tools and armor: a white set about as strong as iron..."

## World Tweaks

### Must
- (none yet)

### Allowed

Descriptive strings:
- Magma blocks below lava create bubbles and powerful black smoke geysers that launch and boost you like Sulfur Geysers.
- Stone generators: the floor block under a lava generator changes what it produces—cobbled deepslate on bedrock, end stone in the End, and netherrack (or blackstone over magma) with blue ice; crying obsidian comes from lava meeting Soulfire Lava.
- Deep-Sea Fortresses: flooded fortresses on the deep ocean floor guarded by drowned and a guardian spawner, with bubble lifts, a courtyard conduit shrine, and ocean loot.
- Parasitic: a Mending-exclusive enchantment that repairs gear using your health instead of XP—and it can kill you.
- Three buildable golems (never spawn naturally): the Amethyst Golem (records note block tunes and sings from a jukebox), the Stoker Golem (loads and fuels nearby furnaces from chests), and the Scuttler Golem (hauls whole barrels underground between 2x2 sculk pads at any distance).

Feature names: World Tweaks, Lava Geysers, Stone Generators, Deep-Sea Fortresses, Parasitic, Amethyst Golem, Stoker Golem, Scuttler Golem.

### Not allowed
- Replaced drafts: "The Nether's lava seas now bubble and plop...", "Watch out for lava geysers...", "Lava geysers and sulfur geysers create updrafts...", "Pair geyser updrafts with the Glider..."

## Extra Recipes

Covers the datapack and its companion Fabric mod.

### Must
- (none yet)

### Allowed

Descriptive strings:
- Extra Recipes adds a handful of vanilla-style recipes to deepen gameplay loops and automation and cut down on grind. It doesn't change or remove any vanilla recipes.
- Renewable blocks: sand, red sand, gravel, clay, calcite, tuff, and smooth basalt.
- Tools, equipment, and armor: craftable Tridents, smoke rotten flesh into leather, and the Glider (an elytra with slower speed and heavier handling).
- Materials: blast stone into iron nuggets, smoke glow berries into glowstone dust, craft gunpowder from calcite, coal, and sulfur spikes, and blast coal or charcoal blocks for a chance at diamonds via Synthetic Diamond Ore.
- Quartz Shards (mod only): blast andesite, diorite, granite, or netherrack into 2, 4, 8, or 1 Quartz Shards, and craft 4 shards into a Nether Quartz.
- Mod-only: most of Extra Recipes works with just the datapack. The companion Fabric mod is required for the Glider, Quartz Shards, and Synthetic Diamond Ore.

Feature names: Extra Recipes, The Glider, Synthetic Diamond Ore, Quartz Shards.

### Not allowed
- "Never breaks" for the Glider (it has durability, like the elytra).
- "Diorite & co. blast to Quartz" (the datapack removed direct stone-to-quartz smelting to avoid infinite loops; quartz blasting is Quartz Shards in the companion mod).
- Replaced drafts: "New recipes for grindy and hard-to-get items...", "Craft your own Trident from prismarine shards and crystals.", "The Glider: a craftable, weaker cousin of the Elytra that never breaks.", "Cook a block of coal for long enough and it becomes Synthetic Diamond Ore...", "Works as a datapack in plain vanilla, or as a Fabric mod with extra features."
