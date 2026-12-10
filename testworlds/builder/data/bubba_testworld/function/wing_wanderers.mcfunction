# Wandering NPCs Plaza (x 138..164, z 6..24)
fill 138 -61 8 162 -61 20 minecraft:spruce_planks
fill 138 -60 20 162 -60 20 minecraft:oak_fence
setblock 138 -59 20 minecraft:lantern
setblock 150 -59 20 minecraft:lantern
setblock 162 -59 20 minecraft:lantern
setblock 150 -55 14 minecraft:light[level=15]

setblock 148 -60 7 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Wandering NPCs",bold:true,color:"dark_green"},"Shared Trader","pool & Trader","Posts"]}}
setblock 152 -60 7 minecraft:chest[facing=north]{Items:[{Slot:0b,id:"minecraft:emerald",count:64},{Slot:1b,id:"minecraft:emerald",count:64},{Slot:2b,id:"minecraft:map",count:16},{Slot:3b,id:"minecraft:white_banner",count:4},{Slot:4b,id:"minecraft:black_banner",count:4},{Slot:5b,id:"minecraft:red_banner",count:4},{Slot:6b,id:"minecraft:glow_ink_sac",count:16},{Slot:7b,id:"minecraft:phantom_membrane",count:8},{Slot:8b,id:"minecraft:spider_eye",count:16},{Slot:9b,id:"minecraft:white_wool",count:32},{Slot:10b,id:"minecraft:leather",count:16},{Slot:11b,id:"bubbas_wanderings:wandering_explorer_spawn_egg",count:4},{Slot:12b,id:"bubbas_wanderings:wandering_apothecary_spawn_egg",count:4},{Slot:13b,id:"bubbas_wanderings:wandering_drover_spawn_egg",count:4},{Slot:14b,id:"minecraft:wandering_trader_spawn_egg",count:4},{Slot:15b,id:"bubbas_wanderings:wanderite",count:16},{Slot:16b,id:"bubbas_wanderings:wanderite_block",count:4}]}

# Stalls for each Wanderer (NoAI so they stay at their labeled stalls; spawn eggs in chest for live AI), each with the two animals it brings on leads
setblock 142 -60 11 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Explorer",bold:true,color:"dark_green"},"Buys maps &","banners; sells","explorer maps"]}}
summon bubbas_wanderings:wandering_explorer 142.5 -60 14.5 {PersistenceRequired:1b,NoAI:1b,DespawnDelay:999999,UUID:[I;1650000001,1,1,1]}
summon minecraft:mule 140.5 -60 17.5 {ChestedHorse:1b,PersistenceRequired:1b,leash:{UUID:[I;1650000001,1,1,1]}}
summon minecraft:mule 144.5 -60 17.5 {ChestedHorse:1b,PersistenceRequired:1b,leash:{UUID:[I;1650000001,1,1,1]}}

setblock 148 -60 11 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Apothecary",bold:true,color:"dark_purple"},"Fills in beyond","Cleric: reagents","& splash brews"]}}
summon bubbas_wanderings:wandering_apothecary 148.5 -60 14.5 {PersistenceRequired:1b,NoAI:1b,DespawnDelay:999999,UUID:[I;1650000002,1,1,1]}
summon minecraft:trader_llama 146.5 -60 17.5 {PersistenceRequired:1b,leash:{UUID:[I;1650000002,1,1,1]}}
summon minecraft:trader_llama 150.5 -60 17.5 {PersistenceRequired:1b,leash:{UUID:[I;1650000002,1,1,1]}}

setblock 154 -60 11 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Drover",bold:true,color:"gold"},"Buys wool/hay;","sells saddles,","buckets & eggs"]}}
summon bubbas_wanderings:wandering_drover 154.5 -60 14.5 {PersistenceRequired:1b,NoAI:1b,DespawnDelay:999999,UUID:[I;1650000003,1,1,1]}
summon minecraft:goat 152.5 -60 17.5 {PersistenceRequired:1b,leash:{UUID:[I;1650000003,1,1,1]}}
summon minecraft:frog 156.5 -60 17.5 {PersistenceRequired:1b,leash:{UUID:[I;1650000003,1,1,1]}}

setblock 160 -60 11 minecraft:oak_sign[rotation=8]{is_waxed:1b,front_text:{messages:[{text:"Vanilla Trader",bold:true,color:"blue"},"Diluted to 40%","in shared pool","with the 3 above"]}}
summon minecraft:wandering_trader 160.5 -60 14.5 {PersistenceRequired:1b,NoAI:1b,DespawnDelay:999999,UUID:[I;1650000004,1,1,1]}
summon minecraft:trader_llama 158.5 -60 17.5 {PersistenceRequired:1b,leash:{UUID:[I;1650000004,1,1,1]}}
summon minecraft:trader_llama 162.5 -60 17.5 {PersistenceRequired:1b,leash:{UUID:[I;1650000004,1,1,1]}}
