# The Glimmer Cave (x 112..132, z 6..26)
setblock 118 -60 7 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"The Glimmer",bold:true,color:"yellow"},"Sneak+Glowstone","on Allay; settles","in dark -> L15"]}}
setblock 120 -60 7 minecraft:chest[facing=north]{Items:[{Slot:0b,id:"minecraft:allay_spawn_egg",count:8},{Slot:1b,id:"minecraft:glowstone_dust",count:32},{Slot:2b,id:"bubbas_world_tweaks:glimmer_spawn_egg",count:4}]}

# Sealed dark deepslate cave chamber (x 114..126, y -61..-53, z 10..22)
fill 114 -61 10 126 -53 22 minecraft:deepslate_bricks
fill 115 -60 11 125 -54 21 minecraft:air
# Entrance doorway on north wall (120, -60..-59, 10) with oak door to keep light out
setblock 120 -60 10 minecraft:oak_door[facing=south,half=lower]
setblock 120 -59 10 minecraft:oak_door[facing=south,half=upper]
summon bubbas_world_tweaks:glimmer 120.5 -58 16.5 {PersistenceRequired:1b}

# Fenced Creeper pen outside east side of cave to test Glimmer fear/spook state
fill 128 -60 12 132 -60 16 minecraft:oak_fence
fill 129 -60 13 131 -60 15 minecraft:air
summon minecraft:creeper 130.5 -60 14.5 {PersistenceRequired:1b,NoAI:1b}
setblock 129 -60 11 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Fear Test",bold:true,color:"red"},"Bring Glimmer","near Creeper to","see it spook"]}}
