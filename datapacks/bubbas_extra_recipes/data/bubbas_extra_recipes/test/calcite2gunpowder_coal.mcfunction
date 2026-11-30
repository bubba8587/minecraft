# Coal works in place of charcoal, mixed or not, in any grid position.
setblock ~1 ~1 ~1 minecraft:crafter[orientation=up_north]{Items:[{Slot:3b,id:"minecraft:sulfur_spike",count:1},{Slot:5b,id:"minecraft:coal",count:1},{Slot:6b,id:"minecraft:charcoal",count:1},{Slot:7b,id:"minecraft:sulfur_spike",count:1},{Slot:8b,id:"minecraft:calcite",count:1}]}
setblock ~2 ~1 ~1 minecraft:redstone_block
await entity @e[type=item,distance=..6,nbt={Item:{id:"minecraft:gunpowder",count:6}}]
