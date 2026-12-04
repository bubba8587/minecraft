# New Wing Hub + Four Buildable Golems Yard (x 112..142, z -24..0)
forceload add 110 -30 185 45
# Central walkway along z 2..4 connecting all 5 stations of the New Wing
fill 112 -61 1 184 -61 5 minecraft:polished_andesite
setblock 136 -60 1 minecraft:oak_sign[rotation=0]{allow_op_features:1b,front_text:{messages:[{text:"Back to Hub",bold:true,color:"dark_aqua",click_event:{action:"run_command",command:"tp @s 0.5 -60 7.5 180 0"}},{text:"click to return"},{text:""},{text:"New Wing (East)",color:"gray"}]}}
setblock 134 -60 1 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"New Wing",bold:true,color:"gold"},"N: Golems, Ropes","S: Glimmer Cave,","Wanderers, Lava"]}}
# Lighting along walkway
setblock 118 -56 3 minecraft:light[level=15]
setblock 132 -56 3 minecraft:light[level=15]
setblock 148 -56 3 minecraft:light[level=15]
setblock 164 -56 3 minecraft:light[level=15]
setblock 178 -56 3 minecraft:light[level=15]

# --- Golem Yard floor (x 112..142, z -24..0) ---
fill 112 -61 -24 142 -61 0 minecraft:smooth_stone
setblock 118 -54 -12 minecraft:light[level=15]
setblock 134 -54 -12 minecraft:light[level=15]

# 1. Amethyst Golem (x 114..120, z -8..-2)
setblock 115 -60 -1 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Amethyst Golem",bold:true,color:"dark_purple"},"Play note blocks","to record, then","use a Jukebox"]}}
setblock 114 -60 -4 minecraft:note_block[note=6]
setblock 115 -60 -4 minecraft:note_block[note=10]
setblock 116 -60 -4 minecraft:note_block[note=13]
setblock 118 -60 -4 minecraft:jukebox
summon bubbas_world_tweaks:amethyst_golem 116.5 -60 -6.5 {PersistenceRequired:1b}

# 2. Scuttler Golem (x 114..122, z -22..-12)
setblock 115 -60 -11 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Scuttler Golem",bold:true,color:"dark_aqua"},"Hauls barrels","underground","between sculk"]}}
fill 114 -61 -16 115 -61 -15 minecraft:sculk
setblock 114 -60 -15 minecraft:barrel
fill 120 -61 -21 121 -61 -20 minecraft:sculk
summon bubbas_world_tweaks:scuttler_golem 117.5 -60 -17.5 {PersistenceRequired:1b}

# 3. Stoker Golem (x 123..128, z -10..-2)
setblock 124 -60 -1 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Stoker Golem",bold:true,color:"gold"},"Loads furnaces","from nearby","chests"]}}
setblock 124 -60 -5 minecraft:blast_furnace[facing=south]
setblock 125 -60 -5 minecraft:smoker[facing=south]
setblock 127 -60 -5 minecraft:chest[facing=south]{Items:[{Slot:0b,id:"minecraft:coal",count:64},{Slot:1b,id:"minecraft:raw_iron",count:32},{Slot:2b,id:"minecraft:beef",count:32}]}
summon bubbas_world_tweaks:stoker_golem 125.5 -60 -7.5 {PersistenceRequired:1b}

# 4. Tether Golem Open-Air 2-Lodestone Gondola (x 128..141, z -22..-4)
setblock 132 -60 -1 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Tether Golem",bold:true,color:"aqua"},"Sneak-click","Lodestones (max 4)","Lead = shuttle!"]}}
setblock 134 -60 -1 minecraft:chest[facing=south]{Items:[{Slot:0b,id:"minecraft:lead",count:16},{Slot:1b,id:"minecraft:carved_pumpkin",count:8},{Slot:2b,id:"minecraft:lodestone",count:8},{Slot:3b,id:"bubbas_world_tweaks:tether_golem_spawn_egg",count:4},{Slot:4b,id:"bubbas_world_tweaks:amethyst_golem_spawn_egg",count:2},{Slot:5b,id:"bubbas_world_tweaks:scuttler_golem_spawn_egg",count:2},{Slot:6b,id:"bubbas_world_tweaks:stoker_golem_spawn_egg",count:2}]}
# Platform A (lower, y -60) with suspended Lodestone A 7 blocks up (y -53)
fill 130 -61 -9 134 -61 -5 minecraft:polished_deepslate
setblock 132 -53 -7 minecraft:lodestone
# 90-degree corner marker pillar
fill 135 -60 -14 135 -49 -14 minecraft:chiseled_tuff_bricks
setblock 135 -48 -14 minecraft:sea_lantern
# Platform B (upper, y -55, +5 blocks higher) with suspended Lodestone B 7 blocks up (y -48)
fill 136 -56 -21 140 -56 -17 minecraft:polished_deepslate
setblock 138 -48 -19 minecraft:lodestone
# Stairs up to Platform B for walking between platforms
setblock 135 -60 -19 minecraft:deepslate_brick_stairs[facing=east]
setblock 135 -59 -18 minecraft:deepslate_brick_stairs[facing=north]
setblock 135 -58 -19 minecraft:deepslate_brick_stairs[facing=east]
setblock 135 -57 -18 minecraft:deepslate_brick_stairs[facing=north]
summon bubbas_world_tweaks:tether_golem 132.5 -51.85 -7.5 {PersistenceRequired:1b}
summon minecraft:pig 132.5 -60 -7.5 {PersistenceRequired:1b}
