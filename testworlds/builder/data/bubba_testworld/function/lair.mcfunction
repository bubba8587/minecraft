# Spider lair (specs/spiders/lairs.md), east of the New Wing: a jungle lair built by the mod's own command, its giant
# comes out when a player walks near. Own forceload.
forceload add 188 -30 242 24
execute positioned 215 -60 -3 run bubbas_reworked_mobs spider lair jungle
fill 186 -61 -1 194 -61 1 minecraft:dirt_path
setblock 192 -60 2 minecraft:oak_sign[rotation=0]{is_waxed:1b,front_text:{messages:[{text:"Spider lair",bold:true,color:"dark_purple"},"walk in: its","giant comes out","tear every web"]}}
