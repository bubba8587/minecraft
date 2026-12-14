<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Keeping (`keeping/Keeping`, `mixin/PlayerKeepingMixin`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

A Totem of Undying for the player's items. Held only in the sense of carried; no beacon use, no statue effect.

- **Where it counts (agent's choice): anywhere in the player's inventory** (hotbar, backpack, off hand), not only in a hand. It's insurance and deaths come unannounced; "must be in hand" would make it a juggling act.
- **On death with `keep_inventory` off:** one Keeping totem is used up and the death goes exactly as under vanilla's keep_inventory (B17): whole inventory kept, **XP levels kept** (agent's choice, because keep_inventory does that), score kept, nothing drops, no XP orbs, curse-of-vanishing items stay. With `keep_inventory` on, the totem isn't used. Mobs: not applicable (mobs don't respawn).
- **How:**
  - At the start of `LivingEntity.dropAllDeathLoot` (`KeepingDeathSourceMixin`, `priority = 500`), the totem is taken, the dead player gets the entity tag `bubbas_totems_artifacts.kept` (saved, so logging out on the death screen still works), and `dropAllDeathLoot` returns early so grave mods (such as Universal Graves, which inject before `dropEquipment`) leave kept deaths alone. `PlayerKeepingMixin` also guards `Player.dropEquipment` and `getBaseExperienceReward`.
  - **Soulfire deaths** (Reworked Mobs' soulfire): when the killing damage is in `#bubbas_reworked_mobs:bypasses_totems`, the totem isn't used and nothing is kept, unless the player has Soulguard (the enchantment on worn armour; `keeping/SoulfireDeaths`, `mixin/KeepingDeathSourceMixin`). Tag and enchantment are named by id, so without Reworked Mobs nothing changes. Rules in `specs/soulfire.md`. Test: `TotemsGameTest.keepingSkippedOnSoulfireDeath` (real with `-PwithMobs`).
  - On respawn, Fabric's `ServerPlayerEvents.COPY_FROM` copies inventory, XP and score the way vanilla's `transferInventoryXpAndScore` does; `AFTER_RESPAWN` clears the tag (vanilla copies entity tags to the new player).
- **Effect:** at the place of death everyone sees the Totem of Undying's particle burst and hears its sound. On respawn the player gets the Totem of Undying animation with the Totem of Keeping filling the screen (custom S2C payload `bubbas_totems_artifacts:kept` → `client/keeping/KeepingEffect`: `LocalPlayer.displayItemActivation` and vanilla's entity event 35 particles around the player, without the client sound since the server plays it for everyone nearby), and the totem sound (no text: owner, 2026-12-14).
- **Prior art:** keep-inventory mods (Keep Inventory Always, Nice Keep Inventory, Keep Inventory Orbs; MIT/GPL), soulbound enchantments, and grave mods (Universal Graves, Gravestones, You're in Grave Danger). With a grave mod installed, a kept death simply has nothing to put in the grave (they compose). None offers a single-use found totem. Hand-rolled (two small injections; no library does it, B9).
