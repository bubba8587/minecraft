<!-- dte:C1,B15,B17,B18 -->
# Spiders: cocoons (owner, 2026-11-22)

Part of the [Reworked Mobs: spiders spec](README.md).

- **A victim reeled into a nest is cocooned, not bitten to death.** The spider wraps it and **poisons** it while it does (vanilla Poison can't kill: it stops at half a heart). It applies to players and livestock alike, and to the giant spider's livestock too.
- A cocooned victim can't move. The spider **backs off and waits**, then comes back later to feed (attack).
- **Breaking free (owner): attack the cocoon from inside.** Each swing weakens it, and a sword or shears cut faster than a bare hand.
- **Others can cut a victim out** from outside, with attacks or shears, freeing a friend or a cocooned animal alive.
- **Cocooned livestock make their distress sounds loudly and often**, so you can hear a snatched animal from a distance and go after it.
- **Two cocoon shapes (owner):** **vertical** for upright victims (players, villagers, zombies), hanging head-down, and **horizontal** for four-legged ones (pigs, sheep, cows), slung lengthwise.
- The cocoon's look: wrapped in the same crisp, pixel-art silk as the spun webs, hanging from the nest or the giant spider's web.

## Cocoons, giant perch pose, two cocoon shapes (spiders branch)

- **Cocoons (owner).** New entity `silk_cocoon`. A nest spider that reels its victim up, and a giant that hauls a catch to its perch, wraps it instead of biting it to death.
  - The victim rides the cocoon and can't move or sneak off. It shows the hint "Cocooned!". A player who goes creative or spectator drops out at once (vanilla's combat rules, `TargetingConditions.forCombat()`).
  - Wrapping poisons the victim. Vanilla Poison never takes the last half heart.
  - The spider backs off and waits 600 ticks, then comes back and bites: 3 damage every 40 ticks. Those bites can kill.
    - The nest spider waits upside down on the ceiling, then hangs head down to feed.
    - The giant backs off along the underside, or up the trunk, then returns.
  - Cutting: the victim hits from inside, or anyone hits from outside. Silk is 300 (see [harder to escape](#harder-to-escape-owner)).
    - Points per hit: hand 13 (about 24 hits), other items 18, axe 28, sword 35 (9 hits), shears 40. Shears used from outside cut 50.
    - At 0 the victim drops out alive with the poison cleared.
    - Fire and explosions burn or blow the cocoon open.
  - Cocooned livestock cry their ambient sound at volume 2.5 every 30-70 ticks.
  - A nest spider whose victim gets away turns vanilla if a player is near, else goes back to sleep. A giant whose victim gets away goes back to roaming. Hitting a waiting or feeding nest spider makes it drop and fight.
- **Two cocoon shapes (owner).** Animals, and anything wider than it is tall, are slung lengthwise in a horizontal cocoon from two threads. Upright victims (players, villagers, zombies) hang head down in a vertical cocoon tied at the feet.
  - Both are drawn in the same pixel silk as the webs, and the silk thins as it's cut.
  - `SilkCocoonRenderer`: a spindle (vertical, tied at the feet; horizontal, tied at both ends) with two spirals wound opposite ways criss-crossing over it, narrower at the ends, and a few strands lengthwise. As the silk is cut, strands go (seeded, so the same ones each frame) until it gives. Worked out once per cocoon and refreshed each second, not every frame.
- **Giant pose (owner).**
  - The perch prefers an underside: the highest spot beside the trunk with leaves or wood above and room below for the cocoon. There the giant hangs upside down with the cocoon below. Without one, it clings head down on the trunk, belly to the bark.
  - It never flips upright while climbing, waiting or feeding. We pose it ourselves then, with Stormie's render pose skipped.
  - Busy giants don't despawn (`requiresCustomPersistence` while it has a task), so they never leave a cocoon behind.
- **Stormie's Spiders and the Fabricator.**
  - With Stormie's loaded, a Fabricator's deactivated spider stuck to the walls instead of dropping onto its pad.
  - New mixin `StormieDeactivatedSpiderMixin` (Spider, priority 1500) makes Stormie's merged `onTravel` step aside for deactivated mobs.
  - Checked by `ReworkedMobsCoreGameTest.fabricatorSendsItUpAndItWakesReworked` (body `MobFactoryGameTest.teleporterSendsItUpAndItWakesReworked`).
- **Shear string** falls where the web was cut, not at the player.
- **Tests.**
  - New milestone class `CocoonGameTest`:
    - `swordCutsFreeFasterThanAHand`
    - `anotherPlayerCutsAPigFree`
    - `poisonNeverKills`
    - `spiderComesBackToFeed`
    - `releaseReachesTheCocoonedPlayer` (a cocoon that gives sets its player down at 0.1 up, with `syncVelocity` set so the player's own game gets it)
  - The latch and snatch tests expect a cocoon.
  - Spider tests run in their own test environment `bubbas_reworked_mobs-test:spiders`, so they don't shift the big Fabricator tests' layout.
- **Screenshots.** Client parts `spiders` and `webs`, all looked at:
  - cocoon-player-outside and cocoon-player-outside-back: a player head down in a vertical cocoon;
  - spider-held: a pig slung horizontally under its nest;
  - giant-haul-rear-first: on the trunk, head down, sheep below;
  - giant-cocoon-sheep-under-canopy and giant-cocoon-sheep-from-below: upside down under the canopy, sheep slung horizontally below.

## Harder to escape (owner)

- **Owner's words:** "spiders should be a lot harder to break free of (unless you kill them) as should cocoons, the reason being that they don't kill you until after a little while. so if you can break free and survive the fall, that's where the skill comes into play."
- **The grip.** Each hit on a spider holding a victim loosens its grip by the drowned's points × `SpiderTuning.GRIP_HIT_FACTOR` = 0.45. The grip still tightens while it reels the victim up. This applies to nest spiders and to a giant hauling its catch.
  - From a fresh grip, an iron axe takes 3 full hits and a sword about 6 quick ones. A drowned lets go after 1-2 axe hits.
  - A victim who breaks free comes loose well up the thread. The test checks they're freed more than 5 blocks up.
  - Killing the spider is unchanged: an axe kills a nest spider in 2 hits.
- **Cocoons.** Silk is 300: about 24 fist hits or 9 sword hits; shears are still fastest. The feeding wait stays 30 s.
- **Tests.** `hitsBreakTheGrip` swings a full iron axe at its real pace against a spider made tough enough not to die first. It checks that it takes at least 3 hits and that the victim is freed high.
