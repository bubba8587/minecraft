<!-- dte:C6,B16,B17,B19,B22 -->
<!-- covers: mods/bubbas_totems_artifacts/src/main/java/io/github/bubba8587/bubbas_totems_artifacts/thebeginning/EchoArmor*, mods/bubbas_totems_artifacts/src/main/java/io/github/bubba8587/bubbas_totems_artifacts/thebeginning/EchoReturn.java, mods/bubbas_totems_artifacts/src/main/java/io/github/bubba8587/bubbas_totems_artifacts/mixin/LivingEntityEchoArmorMixin.java -->
# Echo Armor

Part of the [Bubba's Totems & Artifacts spec](README.md); paired with the [Echo Sword and Echoes](echoes.md). Player page: `player-docs/Projects/Bubba's Totems & Artifacts/Echo Gear.md`.

## Owner rules

- **Upgrade path:** diamond armor piece + **Echo Upgrade** smithing template + **Echo Shard** in a smithing table, preserving enchantments, trims, and components (same shape as vanilla's netherite upgrade; template comes from the Finality Echo, duplicated with 7 diamonds + 1 Echo Shard + 1 template).
- **Repair:** Echo Shards in an anvil (not diamond).
- **Stats:** diamond armor's durability, defense, toughness, and enchantability, with **0 knockback resistance** (netherite has 0.1 per piece). Being pushed clear is the point.
- **Echo back & push:** when a living attacker hits the wearer with damage armor answers (the share is of the hit before armor), each piece worn echoes a quarter of the full set's share back at the attacker as true damage (`bubbas_totems_artifacts:echo_return`, bypassing armor and hurt cooldown), and pushes the wearer farther back away from the hit.
- **No ping-pong:** `echo_return` bypasses armor, so it never triggers another wearer's Echo Armor.
- **No hurt-cooldown clipping:** `echo_return` ignores and preserves the attacker's `damageCooldownTime` and `lastHurt`, so the wearer's next swing still lands in full.
- **Non-player cap:** an Echo wearing a player's copied set caps echoed damage at half a heart (`1.0`). The copy carries no Protection-family enchantments, and its gems do nothing ([Echoes](echoes.md#what-an-echo-is)).
- **Tags:** `#minecraft:{head,chest,leg,foot}_armor` (brings in `#minecraft:trimmable_armor` and armor/durability enchantability automatically), `#bubbas_totems_artifacts:echo_armor`, and `#bubbas_totems_artifacts:repairs_echo_armor`.
- **Advancement:** **Cool Kids** (`cool_kids`, challenge, 100 XP, parent `finality_echo`): hold all four pieces.

## Design

- **Material & items:** `EchoArmor.MATERIAL` registers `echo_helmet`, `echo_chestplate`, `echo_leggings`, and `echo_boots` (`Rarity.UNCOMMON`), using the `echo` equipment asset (`textures/entity/equipment/{humanoid,humanoid_leggings}/echo.png`).
- **Trigger:** `ServerLivingEntityEvents.AFTER_DAMAGE` calls `EchoArmor.echoBack`: skipped if blocked, `base <= 0`, source bypasses armor, no living attacker, attacker is self, wearer has 0 pieces, or attacker is dead.
- **Knockback:** `LivingEntityEchoArmorMixin` wraps `knockback(...)` inside `LivingEntity.dealDefaultKnockback`, adding `EchoReturn.extraKnockback(pieces)` to vanilla's `0.4` power whenever `EchoArmor.answers(wearer, source)` holds.
- **Feedback:** sculk clicking on the wearer, sculk block charge on the attacker, the Warden's sonic boom rings (`EchoStrike.boom`) between them, and `SCULK_SOUL` on the attacker (played only when `hurtServer` returns `true`).
- **Damage type (`echo_return`):** separate from `echo_strike` because `echo_strike` is in `#bubbas_totems_artifacts:echo_weak_to` (3x on Echoes) with `scaling: "never"`, while `echo_return` must NOT deal 3x to Echoes and uses `scaling: "when_caused_by_living_non_player"`. Tagged in `bypasses_armor`, `bypasses_cooldown`, `bypasses_enchantments`, `no_knockback`, `witch_resistant_to`, and `avoids_guardian_thorns`.
- **Textures (16x + 32x):** `mods/bubbas_totems_artifacts/tools-local/make_echo_armor_textures.py` recolours vanilla (16x) and Faithful 32x (32x) diamond armor icons and worn layers onto the echo shard palette, and generates all vanilla trim item model overrides (`CREDITS.md`, `docs/art-todo.md`).

## Numbers (`EchoArmorTuning`)

| Constant | Value | Next to vanilla |
|---|---|---|
| `DURABILITY` | 33 | diamond 33, netherite 37 |
| `DEFENSE_HELMET / CHESTPLATE / LEGGINGS / BOOTS / BODY` | 3 / 8 / 6 / 3 / 11 | diamond 3 / 8 / 6 / 3 / 11 |
| `ENCHANTABILITY` | 10 | diamond 10, netherite 15 |
| `TOUGHNESS` | 2.0 | diamond 2.0, netherite 3.0 |
| `KNOCKBACK_RESISTANCE` | 0.0 | diamond 0.0, netherite 0.1 per piece |
| `RETURN_SHARE_FULL_SET` | 1/3 (1/12 per piece) | Thorns III: 15% chance per piece for 1–4 dmg (~1.5 avg/hit full set), costs durability |
| `MAX_RETURN` | 6.0 (3 hearts) | caps heavy smashes (e.g. Mace) |
| `MAX_RETURN_NON_PLAYER` | 1.0 (half heart) | caps an Echo's copied Echo Armor |
| `EXTRA_KNOCKBACK_FULL_SET` | 0.6 (+0.15 per piece) | vanilla 0.4 bare, 0.7 Knockback I, 1.2 Knockback II; full set = 1.0 |

<!-- report:totems-echo-gear -->
Full-strength swings to kill, unenchanted unless named: Diamond Sword 7, Netherite Sword 8, Netherite Sword with Sharpness V 11, Echo Sword 7 plus its echo (a third of the hit before armor, as true damage, 10 ticks later). An Echo takes 0.67 of physical damage after its armor and 3x of an echo; it copies its carrier's armor without Protection-family enchantments, its gems doing nothing. Protection IV on every piece is 16 enchantment points (64% off).

| Target | HP | Armor / Toughness | Diamond | Netherite | Netherite (s, every swing full) | Netherite Sharpness V | Echo Sword |
|---|---|---|---|---|---|---|---|
| Zombie | 20 | 2 / 0 | 3 | 3 | 1.9 | 2 | 3 |
| Wither Skeleton | 20 | 0 / 0 | 3 | 3 | 1.9 | 2 | 3 |
| Piglin Brute | 50 | 0 / 0 | 8 | 7 | 4.4 | 5 | 6 |
| Vindicator (full diamond) | 24 | 20 / 8 | 13 | 11 | 6.9 | 8 | 6 |
| Zombie (full netherite, Protection IV) | 20 | 20 / 12 | 32 | 27 | 16.9 | 18 | 7 |
| Echo (bare) | 30 | 0 / 0 | 7 | 6 | 3.8 | 5 | 3 |
| Echo (full iron) | 30 | 15 / 0 | 12 | 11 | 6.9 | 7 | 4 |
| Echo (full diamond) | 30 | 20 / 8 | 24 | 21 | 13.1 | 14 | 4 |
| Echo (full netherite) | 30 | 20 / 12 | 26 | 22 | 13.8 | 15 | 4 |
| Finality Echo (carrier in full netherite, Protection IV: left off) | 30 | 20 / 12 | 26 | 22 | 13.8 | 15 | 4 |
| Echo (full netherite, if Protection IV were copied) | 30 | 20 / 12 | 70 | 60 | 37.5 | 40 | 5 |


Echo Armor (diamond stats, 0 knockback resistance, cap 6 player / 1 non-player) vs Thorns III (full set avg ~1.5 dmg/hit, costs durability) and vanilla knockback (0.4 bare, 0.7 KB I, 1.2 KB II).

| Pieces | Return % | Zombie (3) | Echo (9) | Vindicator (13) | Mace (50) | Wearer push |
|---|---|---|---|---|---|---|
| 0 | 0.0% | 0.00 | 0.00 | 0.00 | 0.00 | 0.40 |
| 1 | 8.3% | 0.25 | 0.75 | 1.08 | 4.17 | 0.55 |
| 2 | 16.7% | 0.50 | 1.50 | 2.17 | 6.00 | 0.70 |
| 3 | 25.0% | 0.75 | 2.25 | 3.25 | 6.00 | 0.85 |
| 4 | 33.3% | 1.00 | 3.00 | 4.33 | 6.00 | 1.00 |
<!-- /report:totems-echo-gear -->

## Tests

- JUnit `EchoReturnTest`: piece-sum linearity and clamping, full-set return of 1/3, player/non-player caps, full-set push between Knockback I and II.
- Core `fullSetEchoesAThirdAndPushesTheWearerAway` (body in `EchoArmorGameTest`).
- Milestone `EchoArmorGameTest`: `smithingUpgradesEachDiamondPiece` (smithing upgrade, component preservation, iron rejected, `#minecraft:trimmable_armor`, Protection enchantable, echo-shard-only repair), `onePieceGivesAQuarter`, `twoWearersDontBounceAHit`, `anEchoInCopiedArmourEchoesLittle`, `echoReturnIgnoresAndPreservesHurtCooldown`, `aFullSetEarnsCoolKids`.
- Client part `echo` (`EchoClientGameTest`): plain and gold-trimmed Echo Armor on Echoes and on the player (third-person front/back), hotbar icons, and smithing table GUI (16x and 32x).

## Not vanilla, and why

- `LivingEntityEchoArmorMixin` (`@WrapOperation` on `LivingEntity.dealDefaultKnockback`): Fabric has no event to adjust the knockback strength applied to a hurt living entity, and replacing vanilla's knockback math would drift from shield/resistance rules. Wrapping the single `knockback(...)` call keeps all vanilla direction and scaling rules intact.
