# Lava & Soulfire Lava Fishing + Reworked Mining Station (x 166..184, z 6..24)
fill 166 -61 8 184 -61 22 minecraft:polished_deepslate
setblock 175 -55 15 minecraft:light[level=15]

# Lava & Soulfire Lava Fishing pools
setblock 168 -60 7 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Lava Fishing",bold:true,color:"gold"},"Fire Fishing &","Soulguard rods","in chest"]}}
setblock 170 -60 7 minecraft:chest[facing=north]{Items:[{Slot:0b,id:"minecraft:fishing_rod",count:1,components:{"minecraft:enchantments":{"bubbas_world_tweaks:fire_fishing":1}}},{Slot:1b,id:"minecraft:fishing_rod",count:1,components:{"minecraft:enchantments":{"bubbas_world_tweaks:fire_fishing":1,"bubbas_reworked_mobs:soulguard":1}}},{Slot:2b,id:"bubbas_world_tweaks:soulfire_lava_bucket",count:2},{Slot:3b,id:"bubbas_world_tweaks:magma_cod",count:4},{Slot:4b,id:"bubbas_world_tweaks:bonefish",count:4},{Slot:5b,id:"bubbas_world_tweaks:ghost_puffer",count:4}]}
# Regular Lava pool (x 167..170, z 11..14)
fill 167 -62 11 170 -61 14 minecraft:lava
# Soulfire Lava pool (x 172..175, z 11..14)
fill 172 -62 11 175 -61 14 bubbas_world_tweaks:soulfire_lava

# Reworked Mining Bench (x 178..183, z 10..20)
setblock 179 -60 7 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Reworked Mining",bold:true,color:"aqua"},"Compare tool","tiers & Quartz","gear on wall"]}}
setblock 181 -60 7 minecraft:chest[facing=north]{Items:[{Slot:0b,id:"minecraft:wooden_pickaxe",count:1},{Slot:1b,id:"minecraft:stone_pickaxe",count:1},{Slot:2b,id:"minecraft:iron_pickaxe",count:1},{Slot:3b,id:"bubbas_reworked_mining:quartz_pickaxe",count:1},{Slot:4b,id:"minecraft:diamond_pickaxe",count:1},{Slot:5b,id:"minecraft:netherite_pickaxe",count:1},{Slot:6b,id:"bubbas_reworked_mining:quartz_helmet",count:1},{Slot:7b,id:"bubbas_reworked_mining:quartz_chestplate",count:1},{Slot:8b,id:"bubbas_reworked_mining:quartz_leggings",count:1},{Slot:9b,id:"bubbas_reworked_mining:quartz_boots",count:1}]}
fill 179 -60 12 183 -57 12 minecraft:stone
fill 179 -60 14 183 -57 14 minecraft:deepslate
fill 179 -60 16 183 -57 16 minecraft:deepslate_iron_ore
fill 179 -60 18 183 -57 18 minecraft:deepslate_diamond_ore
