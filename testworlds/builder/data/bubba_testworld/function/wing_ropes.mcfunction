# Rope & Swinging Vines Course (x 146..180, z -24..0)
fill 146 -61 -4 180 -61 0 minecraft:coarse_dirt
setblock 156 -52 -12 minecraft:light[level=15]
setblock 172 -52 -12 minecraft:light[level=15]

# Loom crafting bench (1 Wool -> 2 Rope, 1 Vine -> 1 Swinging Vine)
setblock 148 -60 -1 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Rope & Vines",bold:true,color:"gold"},"Loom: 1 Wool->2","Rope, 1 Vine->1","Swinging Vine"]}}
setblock 150 -60 -2 minecraft:loom[facing=south]
setblock 151 -60 -2 minecraft:chest[facing=south]{Items:[{Slot:0b,id:"minecraft:white_wool",count:32},{Slot:1b,id:"minecraft:vine",count:32},{Slot:2b,id:"bubbas_world_tweaks:rope",count:16},{Slot:3b,id:"bubbas_world_tweaks:swinging_vine",count:16},{Slot:4b,id:"minecraft:tripwire_hook",count:16}]}

# Stone Hook Towers (x 152..163, z -16..-14) with Redstone Lamps behind the hooks
setblock 154 -60 -5 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Tripwire Hooks",bold:true,color:"dark_gray"},"Click hook w/Rope","to hang/extend;","empty to gather"]}}
fill 152 -60 -16 153 -50 -15 minecraft:stone_bricks
fill 162 -60 -16 163 -50 -15 minecraft:stone_bricks
# Ladder up left tower so players can climb and test swinging/spanning
fill 151 -60 -15 151 -50 -15 minecraft:ladder[facing=west]
# Redstone lamp behind each hook to visualize hook redstone signal while climbing/swinging
setblock 153 -51 -15 minecraft:redstone_lamp
setblock 162 -51 -15 minecraft:redstone_lamp
setblock 154 -51 -15 minecraft:tripwire_hook[facing=east]
setblock 161 -51 -15 minecraft:tripwire_hook[facing=west]

# Jungle Canopy Pair (x 168..179, z -18..-10) for Swinging Vines on Leaves
setblock 168 -60 -5 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Swinging Vines",bold:true,color:"dark_green"},"Attach to Leaves","or Hooks; grab","end to swing!"]}}
fill 168 -60 -15 168 -51 -15 minecraft:jungle_log
fill 167 -51 -16 170 -49 -14 minecraft:jungle_leaves[persistent=true]
fill 167 -60 -15 167 -51 -15 minecraft:ladder[facing=west]
fill 178 -60 -15 178 -50 -15 minecraft:jungle_log
fill 176 -50 -16 179 -48 -14 minecraft:jungle_leaves[persistent=true]
