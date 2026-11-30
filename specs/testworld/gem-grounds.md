<!-- dte:A3 -->
# Test world: Gem Testing Grounds (x -47..46, z 11..63, south of the hub)

Part of the [test world spec](README.md).

- **Click signs (the technique):** a sign whose text lines carry `click_event:{action:"run_command",command:".."}` runs those commands, line by line, when right-clicked (any item in hand).
  - 26.3 runs them only if the sign has `allow_op_features:1b`; otherwise the player sees "click actions disabled".
  - They run as the clicking player (`@s`) at permission level 2, from the sign's position, and their chat output goes nowhere.
  - Click signs are left unwaxed (a waxed sign also plays the "can't edit" thunk on every click).
  - Up to four commands per sign; more goes through a command block chain (below).
  - Checked in the source: `SignBlock.useWithoutItem`, `SignBlockEntity.executeClickCommandsIfPresent`. Vanilla has nothing faster for armor: an armor stand swaps one slot per click into the hand, and the shelf block swaps hotbar items only.
- **Kit sign:**
  - line 1 `item override entity @s armor.* with minecraft:air` (takes the worn armor off; it is deleted, not returned);
  - line 2 `gems kit <effect> [material] [power]` (Infused Gems: a full worn set with 3 gems a piece, plus a sword with 2; Base Power 6 is perfect);
  - line 3 an equip sound.
  - Gems whose test needs a tool also give it (owner: Haste needs mining tools, not a sword), in one `loot give @s loot {pools:[...]}` command with an inline loot table: Haste a netherite pickaxe, shovel and axe; Mining Fatigue and Conduit Power a netherite pickaxe; Luck a fishing rod (the equip sound moves to line 4).
  - The verify step tries the take-off command on an armor stand; the screenshot test clicks the Speed sign as the player and checks the worn chestplate, then the Take off sign.
- **Command blocks:** 26.3's `command_blocks_work` game rule (default true) enables them, in singleplayer or on a server. They sit under the floor at y -62.
  - Arrow gallery: a lever on the floor at (-35, -60, 20) powers a repeating command block at (-35, -62, 20). Its chain (west to x -45) counts `#gallery tw_clock` and puts a redstone block behind each dispenser in turn (ticks 20, 40, 60: one arrow a second), refilling each to 64 arrows.
  - Dummies: an always-on repeating block at (9, -62, 37) stores each dummy's health in `tw_hp` and shows it on the action bar of players in x 7..25, z 35..46. The Reset dummies sign places a redstone block at (9, -61, 39) over an impulse chain (x 9..16, y -62, z 39) that kills and re-summons the five dummies and puts the grass back.
- **Perfect vs Base Power V (owner: perfect sets have extras, so test what is missing without them):** every wardrobe gem, and every station gem with a perfect-only extra, has two signs: the perfect netherite set on an oak sign ("perfect set") and a Base Power V twin (`gems kit <effect> netherite 5`, 88%) on a birch sign ("Base Power V 88%"). The lava moat's twin is warped like its other signs. Stations with twins: gallery and live range (Ender, Breeze), cobweb field (Weaving), pool (Water Breathing, Conduit Power), mob pen (Invisibility), lava moat (Fire Resistance), dark room (Night Vision), food bench (Saturation).
- **Wardrobe** x -4..4, z 18..32 (dark oak floor; walls at x -4 and x 4, z 19..31, 4 high). Entrance signs at (-3/3, -60, 18).
  - West wall, signs facing east: the brewable gems Speed..Healing perfect at y -57, their Base Power V twins below at y -58; then Wind Burst..Hero of the Village perfect at y -59, twins at y -60.
  - East wall: the 13 harmful gems perfect at y -57, twins at y -58; at y -59, Speed in all seven materials (z 19..25), then Take off, Empty bag, No effects, Survival, Creative (z 27..31).
  - **Wardrobe totem:** a Totem of Warding sign at (3, -60, 27) on the east wall's bottom row (gives one).
- **Armor stands** x -4..4, z 37 (facing north, no gravity): Speed netherite, Fire Resistance diamond, Water Breathing iron, Slow Falling gold, Jump Boost leather, every piece and the sword with perfect gems; a sign in front of each (z 35). Name tags are off on purpose: vanilla name tags show through walls, into the dark room too.
- **Arrow gallery** x -44..-30, z 19..31 (smooth stone): stand on the red block (-37, 22).
  - Dispensers at (-37, -59, 30) facing north, (-43, -59, 22) east, (-31, -59, 22) west.
  - A backstop wall x -40..-34, z 19: kit signs on its north face (Resistance x -40, Breeze twin and perfect -39/-38, Ender perfect and twin -36/-35, Turtle Master -34); the lever, Survival and Creative on its south face.
- **Live range** x -46..-32, z 37..47, walls 5 high, door in the west wall at (-46, 38) (path at x -47), so the archers can't see the avenues.
  - Two skeletons and a pillager in oak boats on a ledge (z 45..46, y -57), tagged `tw_turret`. Archers only shoot survival players.
  - Signs inside on the north wall: Turrets on (re-summons), Turrets off, Ender and Breeze (perfect and Base Power V), Survival, Creative.
- **Drop pads** x -22..-10, z 19..31: stone brick pillars at z 23 with ladders at z 22, tops running to z 25, heights 4, 8, 12, 16, 24 at x -22, -19, -16, -13, -10. Stepping off does height minus 3 damage; 24 kills at full health. Signs at z 21; kit signs (Wind Burst, Oozing, Slow Falling, Jump Boost, Healing), Heal me, Survival, Creative at z 19.
- **Jump steps** x -13..-7 at z 40, 1 to 4 high.
- **Cobweb field** x -23..-17, z 38..46: webs 2 high at x -23..-21, a stone brick wall at x -20, an open lane x -19..-17. Reset webs refills only air; a Shears sign.
- **Deep pool** x 8..18, z 20..30: stone brick tank, water y -60..-54 (7 deep, flush with the rim), glass windows in the north wall, stairs up the west side (x 7, z 22..28), deepslate on the floor (x 10..12, z 28) to mine. Signs at z 19, including a Pickaxe sign (netherite pick).
- **Sky column** x 22..25, z 20..24: a 3x3 water pit 2 deep, and a white pole (x 25, z 23) 40 blocks tall with a red block every 5 and signs at 10, 20, 30, 40.
- **Mob pen** x 30..44, z 19..31: a glass box with a glass roof, oak door at (30, 25). Signs at z 18: spawn signs (pig, cow, zombie, skeleton, spider, wither skeleton, slime, husk), Clear pen, Invisibility kit, Oozing and Weaving swords, a Wind Burst mace.
- **Target dummies** x 8..24, z 36..46: NoAI zombie, skeleton, wither skeleton, spider and pig (tags `tw_dummy`, `tw_d_<mob>`) at z 43.5 in an oak fence pen. Signs at z 37: weapon signs (netherite swords with 2 perfect gems of Poison, Wither, Harming, Healing, Slowness, Weakness, Levitation, Glowing, Nausea; a Poison bow with arrows), Heal dummies, Reset dummies.
- **Villagers** x 30..44, z 36..46: NoAI, invulnerable level 5 armorer, librarian and weaponsmith at x 33, 37, 41, with their work stations behind them and fixed trades of 10 to 32 emeralds. An Emeralds chest at (31, 38); a Hero of the Village kit sign.
- **Sculk hall** x -42..-38, z 52..63: sculk sensors (west wall) and calibrated sensors (east wall) at z 54..60 with redstone lamps above; two zombie sleepers lying at (-41/-39, -60, 61). Silence kit and Reset sleepers (kills woken zombies within 24 blocks, places both back) at z 52 beside the entrance.
- **Lava moat** x -28..-20, z 53..62: lava 2 deep (x -27..-21, z 55..60) in a deepslate brick rim, exit stairs at x -24 (z 59, 60). Warped signs (not flammable) at z 53, including Get me out (teleports past the moat with 10 s of Fire Resistance). Lava in a closed pit never flows, and with nothing flammable nearby it never lights fires.
- **Dark room** x -12..-4, z 53..61: a sealed polished blackstone brick box with no light. The sign at (-9, -60, 52) teleports in; a glowing Way out sign inside at (-8, -59, 54) teleports out. Inside: a NoAI zombie and three colored blocks. Night Vision, Darkness, Blindness kits and No effects at z 52.
- **Food bench** x 0..8, z 52..57: Hungry and Starving signs (a moment of Hunger 201), Fill up (Saturation), Saturation and Hunger kits, Survival, Creative; a food chest at (4, 55).
- **Mining wall** x 10..24, z 56, 3 high: dirt, stone, deepslate, obsidian, oak logs (3 wide each). Signs at z 53: Haste and Mining Fatigue kits, Tools (netherite pick), two Rebuild signs, Survival, Creative. A tools chest at (16, -60, 53) holds netherite, diamond and iron pickaxes, shovels and axes, plain (left) and with Efficiency V (right), to compare Haste with and without Efficiency.
- **Boss arena** x -16..16, z 66..92: stone brick walls 5 high, coarse dirt floor.
  - An oak fence gate at (-2, -60, 66), reached by a lane x -3..-1 from avenue C (between the dark room and the food bench) and a path along the north wall (z 64..65).
  - Bosses appear on the gold block at (0, 80); the Stalker on the gold block at (10, 86), next to two skeleton sleepers at (8/12, -60, 89).
  - Signs on the outside of the north wall (z 65, facing north): Boss Arena info (x 0); the eight boss signs (x 1..8: line 1 `kill @e[tag=tw_boss]`, line 2 the summon; the Stalker's lines 3-4 put its sleepers back); Clear arena (x 10, also kills drops inside); Survival (11); Creative (12); Counter Kits info (x -6) and the eight counter kits (x -15..-8).
  - **Bosses** are summoned with `Tags:["tw_boss"]`, a red custom name, raised `max_health` (attribute `base`) and matching `Health`, `PersistenceRequired`, `drop_chances` 0 for every slot (no gemmed loot), and `equipment` items carrying `bubbas_infused_gems:socketed_gems` (`/gems kit` only works on players).

    | Boss | Mob | Health | Gear |
    |---|---|---|---|
    | Webmaster | zombie | 120 | netherite with 3 Weaving each, Weaving sword |
    | Puppeteer | vindicator | 100 | iron with Resistance, axe with Levitation + Slow Falling |
    | Blinker | skeleton | 80 | perfect Ender netherite, bow |
    | Juggernaut | zombie | 200 | netherite with Turtle Master + Absorption + Regeneration in every piece, Slowness axe |
    | Gale | piglin brute (immune to zombification) | 120 | gold with Speed, Wind Burst mace |
    | Plague | wither skeleton | 120 | chainmail with Poison, sword with Poison + Hunger (plus its own Wither) |
    | Phantom | zombie | 100 | perfect Invisibility netherite, Darkness sword |
    | Stalker | husk | 100 | netherite with Silence, Silence, Invisibility; iron sword |

  - **Counter kits** (click signs; most take off worn armor first): Web Walker (Weaving set, shears), Crowd Ctrl (sword with Levitation + Slow Falling, bow with Levitation + Slowness, arrows), Deflector (perfect Breeze set, 64 cobblestone to box the Blinker in), Siege (Strength set, axe with Wither + Harming), Anchor (Wind Burst set, Slow Falling sword), Attrition (Regeneration set, milk, golden apples), Lantern (Night Vision set, Glowing sword), Hunter (Silence set, sword with Glowing + Slowness).
