<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: gems beyond potions, Soulguard

Part of the [Bubba's Infused Gems spec](README.md).

## Gems beyond potions (owner)

These do what the thing does, not just apply its potion (`effect/GemActions`; numbers in the model's `WIND_*`, `WEAVING_*`, `OOZING_*`, `ENDER_*`, `BREEZE_*` constants). Hit kind `action` for Wind Burst, Weaving and Oozing.

- **Wind Burst** (key `wind_charged`, brewed from Wind Charged potions, named "Wind Burst"):
  - Hit: throws the target up (0.9 x s/cap blocks/tick, at least `WIND_HIT_UP_MIN` 0.35) and away from the attacker (0.6 x s/cap), syncing the velocity to players. On a mace with the Wind Burst enchantment the strength is x1.6, past the cap (`WIND_MACE_BONUS`, the owner's deliberate exception).
  - Worn: fall damage x (1 - s/cap) (none only at the perfect set), and a small burst (gust particles, wind charge sound) bounces the wearer up (0.6 x s/cap, at least `WIND_LAND_BOUNCE_MIN` 0.25).
- **Weaving:**
  - Worn: `Entity.makeStuckInBlock` in a cobweb moves s/cap of the way to no slowdown. At the cap the multiplier becomes zero, which vanilla reads as not stuck, so walking, sprinting, jumping and falling are exactly as in open air, client-side for players too. (Any non-zero multiplier, even (1, 1, 1), makes `Entity.move` zero the velocity every tick, so speed would never build up.) Tested with a real client player sprinting and falling through webs.
  - Hit: webs the target by the Weaving dial ([what strength does on a hit](weapons.md)), only into air (owner: the webs stay).
- **Oozing:**
  - Worn: fall damage x (1 - s/cap) (none only at the perfect set), and a slime-block bounce (0.9 x s/cap of the impact speed, none while sneaking).
  - Kill: splits off 1 (2 from half strength) size-1 slimes owned by the attacker (Fabric attachment `slime_owner`). They are allied through `Entity.considersEntityAsAlly`, neutral (`Mob.setTarget` refused), allowed in peaceful, and drop no loot or XP. At most 8 living near the owner (within 128 blocks; `OOZING_SLIME_CAP`), counted from an in-memory set of each owner's slimes (a few lookups, no entity search).
  - Owner: the slimes are never saved (`Entity.shouldBeSaved`), so slimes left behind dissolve when their chunk unloads or the server stops; while loaded they never despawn (`checkDespawn` skipped).
  - Oozing slimes stay plain slimes (Q16).
- **Silence** (echo shard; mod status effect `bubbas_infused_gems:silence`): the wearer's movement game events (step, swim, splash, hit ground, flap, elytra glide) are dropped at `ServerLevel.gameEvent` before any listener, each with chance s/cap (all at the cap). Sculk sensors, wardens and Reworked Mobs' hearing (vanilla game events) all miss them. Darkness's source is the sculk shrieker (owner).
- **Ender** (chorus fruit; `bubbas_infused_gems:ender`), worn: when a projectile (not the wearer's own) would actually hurt the wearer (damage above 0; never explosions), with chance s/cap the wearer takes chorus fruit's random teleport (`randomTeleport`, 16 tries) with diameter 4 to 16 by strength, and no damage. A wearer the hit couldn't hurt anyway (a creative player, an invulnerable mob: vanilla's `isInvulnerableTo`) is never blinked (`TopEndGameTest.perfectEnderNeverBlinksTheUnhurtable`).
  - **At the perfect set (owner: "imagine a boss with perfect blink, you'd wanna be able to trap them"):** the blink always triggers, with chorus fruit's normal 16 tries for a safe spot; boxed in (no spot found), the projectile hits.
- **Breeze** (breeze rod; `bubbas_infused_gems:breeze`), worn: `Entity.deflection` for the wearer returns a breeze's deflection (reverse, breeze deflect sound) with chance s/cap. Wind charges get through, as `Breeze.deflection` does (Q17).
- **Chance gems at the top end (owner: "projectile immunity isn't damage immunity"):** worn Ender and Breeze chances are s / 0.90, so the perfect set is certain. Measured: 300 of 300 dispenser arrows and every skeleton arrow deflected; 200 of 200 arrows blinked away from; other damage still lands. Worn Ender and Breeze read only the worn total.
- On a weapon, Silence gives the target the effect for the hit's seconds (pointless, but allowed); Ender and Breeze on a weapon have their own dials ([weapons](weapons.md)).
- Frost waits for the next Minecraft drop's freezing effect.

## Soulguard gem (an effect from Reworked Mobs; owner)

The Soulguard effect, enchantment and potion belong to Reworked Mobs (`specs/soulfire.md`); this is its gem.

- **Another mod's effect:** `OTHER_MOD_EFFECTS` in `tools/gem-balance.py` (`requires_mod: bubbas_reworked_mobs` in `balance.json`, colour #01A7AC). Its 36 brewing recipes carry a `fabric:all_mods_loaded` condition. Without Reworked Mobs, `Balance` drops the effect, so it isn't brewable, in loot or in `/gems`. `ModEffects.vanilla` resolves any id that isn't the mod's own, so it finds Reworked Mobs' effect by id (no compile dependency).
- **No levels** (`NO_LEVELS`): worn, it is always-on like Glowing: any Soulguard gem in worn armour, any strength, keeps the real Soulguard effect on the wearer; a beacon holding one gives it the same way. On a weapon it is an on/off hit (the target gets Soulguard for the hit's seconds). The tooltip shows "+ Soulguard"; strength does nothing for it.
- Never another gem's bonus or drawback roll. Rarity "common" in the model *(builder)*; it only matters for loot gems.
