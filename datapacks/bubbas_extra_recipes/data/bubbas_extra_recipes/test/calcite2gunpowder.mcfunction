# A powered crafter turns 1 calcite + 2 charcoal + 2 sulfur spikes into 6 gunpowder.
setblock ~1 ~1 ~1 minecraft:crafter[orientation=up_north]{Items:[{Slot:0b,id:"minecraft:calcite",count:1},{Slot:1b,id:"minecraft:charcoal",count:1},{Slot:2b,id:"minecraft:charcoal",count:1},{Slot:4b,id:"minecraft:sulfur_spike",count:1},{Slot:8b,id:"minecraft:sulfur_spike",count:1}]}
setblock ~2 ~1 ~1 minecraft:redstone_block
await entity @e[type=item,distance=..6,nbt={Item:{id:"minecraft:gunpowder",count:6}}]
