# Credits

## Faithful 32x (Faithful)

The 32x biome creeper skins in the 32x resource pack (`src/main/resources/resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/entity/creeper/biome/*.png`) are recoloured from **Faithful 32x** (by the Faithful Resource Pack team; `java-latest` branch of github.com/Faithful-Resource-Pack/Faithful-32x-Java, December 2026). Each one is Faithful 32x's creeper with every pixel replaced by the closest colour (OKLch lightness match) from one Faithful 32x block texture; the pixels and shading are Faithful 32x's creeper's, the colours are Faithful 32x's block's.

| Our texture (`textures/entity/creeper/biome/`) | Derived from (Faithful 32x, `assets/minecraft/textures/`) |
|---|---|
| all 19 skins | `entity/creeper/creeper.png` |
| `oak.png`, `birch.png`, `spruce.png`, `jungle.png`, `acacia.png`, `dark_oak.png`, `mangrove.png`, `cherry.png`, `pale_oak.png`, `poplar.png` | colours of `block/<same name>_log.png` |
| `plains.png`, `meadow.png` | colours of `block/grass_block_top.png`, tinted with vanilla's grass colour for plains / meadow |
| `sand.png`, `red_sand.png`, `snow.png`, `stone.png`, `deepslate.png`, `dripstone.png` | colours of `block/sand.png`, `red_sand.png`, `snow.png`, `stone.png`, `deepslate.png`, `dripstone_block.png` |
| `mushroom_stem.png` | colours of `block/mushroom_stem.png` |
| `sulfur.png` | colours of `block/sulfur.png` |

Made by `tools/creeper-biome-textures.py`.

### Soulguard effect icon (16x and 32x)

`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/mob_effect/soulguard.png` is derived from **Faithful 32x**'s `assets/minecraft/textures/mob_effect/fire_resistance.png` (`java-latest` branch, December 2026): the flame alone (the shield removed) at its own pixel size, recoloured to soul fire colours, with our own padlock drawn at 32x. (The 16x is vanilla's Fire Resistance treated the same way, with a padlock drawn at 16x.) Made by `tools-local/make_soulfire_textures.py`.

### Eye of the Soul item (32x)

`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/item/eye_of_the_soul.png` is derived from **Faithful 32x**'s `assets/minecraft/textures/item/ender_eye.png` (`java-latest` branch, December 2026): each colour mapped to a soul colour, and the dark slit pupil turned pale soul white with its dithering kept. (The 16x is vanilla's Eye of Ender treated the same way.) Made by `tools-local/make_eye_of_the_soul_textures.py`.

### Boss Piglin head (32x)

The head of `resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/entity/boss_piglin.png` (its head, ears, snout, brow and tusk regions; the body is our own) is derived from **Faithful 32x**'s `assets/minecraft/textures/entity/piglin/piglin.png` (`java-latest` branch, December 2026): head and ears as they are, the snout widened and deepened to our bigger snout, the tusks stretched taller, the brow taken from its forehead, recoloured to our palette, with our own gold tusk caps and earring. Made by `tools-local/make_boss_piglin_textures.py`.

### Zombified Boss Piglin head (32x)

The head box and ears of `resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/entity/zombified_boss_piglin.png` are **Faithful 32x**'s `assets/minecraft/textures/entity/piglin/zombified_piglin.png` head and ears (`java-latest` branch, December 2026) as they are, with our own gold earring; the rest of that texture is the Boss Piglin's 32x skin (above) zombified by our own script. Made by `tools-local/make_zombified_boss_piglin_textures.py`.

### Wither Captain spawn egg (32x)

`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/item/wither_captain_spawn_egg.png` is derived from **Faithful 32x**'s `assets/minecraft/textures/item/wither_skeleton_spawn_egg.png` (`java-latest` branch, December 2026): Faithful 32x's egg unchanged, moved down 2 pixels, with our own horns drawn on top. (The 16x is vanilla's wither skeleton spawn egg treated the same way.) Made by `tools-local/make_captain_egg_texture.py`.

### Soul Blaze Rod, Soul Blaze Powder, Soul Fire Charge (32x)
`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/item/soul_blaze_rod.png`, `soul_blaze_powder.png` and `soul_fire_charge.png` are derived from **Faithful 32x**'s `assets/minecraft/textures/item/blaze_rod.png`, `blaze_powder.png` and `fire_charge.png` (`java-latest` branch, December 2026): each colour mapped to a soul colour (the fire charge's rock to dark blackstone). (The 16x are vanilla's treated the same way.) Made by `tools-local/make_soulfire_textures.py`.

### Soulfire Blaze (32x)
`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/entity/soulfire_blaze.png` is derived from **Faithful 32x**'s `assets/minecraft/textures/entity/blaze/blaze.png` (`java-latest` branch, December 2026): recoloured pixel for pixel onto the Soulfire Blaze's soul ramp. (The 16x is vanilla's blaze treated the same way.) Made by `tools-local/make_captain_textures.py`.

### Soulfire Blaze spawn egg (32x)
`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/item/soulfire_blaze_spawn_egg.png` is derived from **Faithful 32x**'s `assets/minecraft/textures/item/blaze_spawn_egg.png` (`java-latest` branch, December 2026): Faithful 32x's egg recoloured pixel for pixel onto the Soulfire Blaze's soul ramp. (The 16x is vanilla's blaze spawn egg treated the same way.) Made by `tools-local/make_captain_egg_texture.py`.

### Captain's Helm and gravestone (32x)

`resourcepacks/bubbas_reworked_mobs_32x/assets/bubbas_reworked_mobs/textures/item/captains_helm.png` and `.../entity/equipment/humanoid/captains_helm.png` are derived from **Faithful 32x**'s `assets/minecraft/textures/item/netherite_helmet.png` and `entity/equipment/humanoid/netherite.png` (`java-latest` branch, December 2026): each netherite shade swapped to a polished blackstone shade, with our own horns drawn at 32x on the icon. `.../textures/block/gravestone.png` uses **Faithful 32x**'s `block/stone.png` with each shade mapped to our gravestone stone ramp; the carved panel, crack and plinth are drawn at 32x and the moss takes its colours from `block/mossy_stone_bricks.png`. Made by `tools-local/make_captain_textures.py` and `tools/gravestone-textures.py`.

Website: https://faithfulpack.net
Used under the Faithful License: https://faithfulpack.net/license
