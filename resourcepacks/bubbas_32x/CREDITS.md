# Credits

## Faithful 32x (Faithful)

Some textures in this pack are recoloured from **Faithful 32x** (by the Faithful Resource Pack team; `java-latest` branch of github.com/Faithful-Resource-Pack/Faithful-32x-Java, December 2026). All other textures are our own.

### Bubba's Reworked Mining: quartz tools and armor

| Our texture (`assets/bubbas_reworked_mining/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/quartz_sword.png`, `quartz_shovel.png`, `quartz_pickaxe.png`, `quartz_axe.png`, `quartz_hoe.png` | `item/iron_sword.png`, `iron_shovel.png`, `iron_pickaxe.png`, `iron_axe.png`, `iron_hoe.png` |
| `item/quartz_helmet.png`, `quartz_chestplate.png`, `quartz_leggings.png`, `quartz_boots.png` | `item/iron_helmet.png`, `iron_chestplate.png`, `iron_leggings.png`, `iron_boots.png` |
| `entity/equipment/humanoid/quartz.png`, `entity/equipment/humanoid_leggings/quartz.png` | `entity/equipment/humanoid/iron.png`, `entity/equipment/humanoid_leggings/iron.png` |

What changed: each grey shade is mapped to a quartz shade, and thin veins are drawn over the armor; the pixels, outlines and shading are Faithful 32x's.

### Bubba's World Tweaks: lava geyser soot plumes

| Our texture (`assets/bubbas_world_tweaks/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `particle/lava_geyser_plume_01.png` to `_08.png` | `particle/geyser_plume_01.png` to `_08.png` |

What changed: each grey shade is mapped to a soot shade. The pixels and shapes are Faithful 32x's.

### Bubba's World Tweaks: Soulfire Lava

| Our texture (`assets/bubbas_world_tweaks/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `block/soulfire_lava_still.png` (+ `.mcmeta`) | `block/lava_still.png` (+ `.mcmeta`) |
| `block/soulfire_lava_flow.png` (+ `.mcmeta`) | `block/lava_flow.png` (+ `.mcmeta`) |
| `item/soulfire_lava_bucket.png` | `item/lava_bucket.png` |

What changed: each lava pixel is mapped by brightness onto vanilla soul fire's cyan colours; the bucket's iron is untouched. The pixels, animation and shading are Faithful 32x's.

### Bubba's World Tweaks: golems

| Our texture (`assets/bubbas_world_tweaks/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `entity/stoker_golem/*.png`, `item/stoker_golem_spawn_egg.png` | grain of `block/polished_blackstone.png`; glow fire from `block/furnace_front_on.png` |
| `entity/scuttler_golem/*.png`, `item/scuttler_golem_spawn_egg.png` | grain of `block/sculk.png`; bone from `block/sculk_catalyst_side.png` |
| `item/amethyst_golem_spawn_egg.png` | crystal colours of `block/medium_amethyst_bud.png` |

What changed: the golems are drawn at 32x by our scripts; only surface grain and colours come from these textures.

### Bubba's World Tweaks: lava fish

| Our texture (`assets/bubbas_world_tweaks/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/magma_cod.png` | `item/cod.png` |
| `item/ember_salmon.png`, `item/soul_salmon.png` | `item/salmon.png` |
| `item/blaze_puffer.png`, `item/ghost_puffer.png` | `item/pufferfish.png` |

What changed: each colour region mapped by brightness onto a magma, crust or soul ramp, with near-white eyes in a dark socket; the pixels, outline and shading are Faithful 32x's. (The Bonefish is drawn at 32x by our script.)

### Bubba's World Tweaks: The Glimmer

| Our texture (`assets/bubbas_world_tweaks/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `entity/glimmer/glimmer_stage0.png` to `glimmer_stage3.png` | `entity/allay/allay.png` |
| `item/glimmer_spawn_egg.png` | `item/allay_spawn_egg.png` |

What changed: the Allay's blues hue-shifted to four strengths of yellow; the pixels and shading are Faithful 32x's.

### Bubba's World Tweaks: Rope and Swinging Vines

| Our texture (`assets/bubbas_world_tweaks/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/rope.png` | `item/lead.png` (recoloured to hemp, its loop drawn twice as a coil) |
| `item/swinging_vine.png` | `block/twisting_vines.png` (teal turned jungle green) |
| `block/hanging_vine.png`, `hanging_vine_end.png`, `hanging_vine_drape.png` | `block/vine.png` (one strand cut out, its end, and the vine hung as a ragged curtain) |

What changed: as listed; `block/hanging_rope.png` and `hanging_vine_stem.png` are drawn by our script.

### Bubba's Reworked Mobs: biome creeper skins

| Our texture (`assets/bubbas_reworked_mobs/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `entity/creeper/biome/*.png` (all 20) | `entity/creeper/creeper.png` |
| `entity/creeper/biome/{oak,birch,spruce,jungle,acacia,dark_oak,mangrove,cherry,pale_oak,poplar}.png` | colours of `block/<name>_log.png` |
| `entity/creeper/biome/plains.png`, `meadow.png` | colours of `block/grass_block_top.png` (biome grass tint applied) |
| `entity/creeper/biome/{sand,red_sand,snow,stone,deepslate,sulfur}.png`, `dripstone.png`, `mushroom_stem.png` | colours of `block/{sand,red_sand,snow,stone,deepslate,sulfur}.png`, `block/dripstone_block.png`, `block/mushroom_stem.png` |

What changed: each creeper pixel takes the closest colour (OKLch lightness match) from the block texture; the pixels and shading are Faithful 32x's creeper's.

### Bubba's Reworked Mobs: soul blaze items and the Soulfire Blaze

| Our texture (`assets/bubbas_reworked_mobs/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/soul_blaze_rod.png`, `item/soul_blaze_powder.png`, `item/soul_fire_charge.png` | `item/blaze_rod.png`, `item/blaze_powder.png`, `item/fire_charge.png` (each colour mapped to a soul colour) |
| `entity/soulfire_blaze.png` | `entity/blaze/blaze.png` (recoloured onto the Soulfire Blaze's soul ramp) |

### Bubba's Reworked Mobs: Eye of the Soul

| Our texture (`assets/bubbas_reworked_mobs/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/eye_of_the_soul.png` | `item/ender_eye.png` (each colour mapped to a soul colour; the slit pupil turned pale soul white) |

### Bubba's Reworked Mobs: Boss Piglin head

| Our texture (`assets/bubbas_reworked_mobs/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `entity/boss_piglin.png` (head, ears, snout, brow and tusk regions only) | `entity/piglin/piglin.png` (head and ears as they are; snout widened and deepened, tusks stretched, brow from its forehead; our palette, our gold tusk caps and earring) |
| `entity/zombified_boss_piglin.png` (head box and ears only; snout, brow and tusks are the boss's 32x zombified by our script) | `entity/piglin/zombified_piglin.png` (head and ears as they are, with our gold earring) |

### Bubba's Reworked Mobs: Wither Captain spawn egg

| Our texture (`assets/bubbas_reworked_mobs/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/wither_captain_spawn_egg.png` | `item/wither_skeleton_spawn_egg.png` (egg unchanged, moved down 2 px; our horns on top) |
| `item/soulfire_blaze_spawn_egg.png` | `item/blaze_spawn_egg.png` (recoloured onto the Soulfire Blaze's soul ramp) |

### Bubba's Reworked Mobs: Captain's Helm and gravestone

| Our texture (`assets/bubbas_reworked_mobs/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/captains_helm.png` | `item/netherite_helmet.png` (netherite shades to polished blackstone; our horns drawn on top) |
| `entity/equipment/humanoid/captains_helm.png` | `entity/equipment/humanoid/netherite.png` (netherite shades to polished blackstone) |
| `block/gravestone.png` | `block/stone.png` (shades mapped to our stone ramp; panel, crack and plinth drawn by us; moss colours from `block/mossy_stone_bricks.png`) |

### Bubba's Extra Recipes: Glider

| Our texture (`assets/bubbas_extra_recipes/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/glider.png` | `item/elytra.png` |
| `entity/equipment/wings/glider.png` | `entity/equipment/wings/elytra.png` |

What changed: the elytra's silhouette and its membrane's light and shade kept; a bamboo frame (spar, crossbar, battens), phantom membrane colours, a diamond clasp and a feather fringe drawn over it at 32x.

### Bubba's Totems & Artifacts: Totem of Undying statue and Echo gear

| Our texture (`assets/bubbas_totems_artifacts/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `block/totem_statue_undying.png` (front elevation quadrant) | `item/totem_of_undying.png` |
| `item/echo_sword.png` | `item/iron_sword.png` (grey shades recoloured to the echo shard palette, flecks and glints added) |
| `item/echo_upgrade_smithing_template.png` | `item/netherite_upgrade_smithing_template.png` (recoloured to the echo shard palette) |
| `gui/sprites/container/slot/echo_shard.png` | `item/echo_shard.png` (outline in slot grey) |
| `item/echo_helmet.png`, `echo_chestplate.png`, `echo_leggings.png`, `echo_boots.png` | `item/diamond_helmet.png`, `diamond_chestplate.png`, `diamond_leggings.png`, `diamond_boots.png` (recoloured to the echo shard palette, flecks and glints added) |
| `entity/equipment/humanoid/echo.png`, `entity/equipment/humanoid_leggings/echo.png` | `entity/equipment/humanoid/diamond.png`, `entity/equipment/humanoid_leggings/diamond.png` (recoloured to the echo shard palette, flecks and glints added) |

What changed: the statue strips the outer silhouette outline onto its 3D front elevation with our own sculpted back and side tiles; Echo gear textures recolour Faithful 32x's sprites to the echo shard palette.

### Bubba's Field Guide: the pause-menu button

| Our texture (`assets/bubbas_field_guide/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `gui/sprites/field_guide/button.png`, `button_highlighted.png` | `gui/sprites/recipe_book/button.png`, `button_highlighted.png` (the book's greens turned red, brightness kept) |

### Bubba's Wander: Wanderite and the wandering visitors

| Our texture (`assets/bubbas_wanderings/textures/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| `item/wanderite.png` | `item/emerald.png` (laid on its side, four rows shorter and one column narrower, mapped by brightness onto a red ramp) |
| `block/wanderite_block.png` | `block/emerald_block.png` (transposed, same red ramp) |
| `entity/wanderer/wandering_explorer.png`, `wandering_apothecary.png`, `wandering_drover.png` | `entity/wandering_trader/wandering_trader.png` (the cloak's blues recoloured to each visitor's colours) |
| `item/wandering_explorer_spawn_egg.png`, `wandering_apothecary_spawn_egg.png`, `wandering_drover_spawn_egg.png` | `item/wandering_trader_spawn_egg.png` (same recolour) |

The pixels, outlines and shading are Faithful 32x's.

Website: https://faithfulpack.net
Used under the Faithful License: https://faithfulpack.net/license
