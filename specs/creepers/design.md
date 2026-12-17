<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: the owner's design

Part of the [Reworked Mobs: creepers spec](README.md).

## The watcher

A creeper is a **nervous watcher**, not a hunter:

1. **Motion draws it.** It notices things that **move in its field of view**, walks up to them and looks at them.
2. **It picks a moving entity to watch** (players first), gets close, **hides halfway behind a wall** if it can (peeking around cover), then **just watches** it for a while.
3. **If the entity moves out of view**, the creeper **repositions** to watch it again (players first).
4. **Sneaking up on it:** a player who approaches while sneaking makes it **stare at them while backing away behind a wall to hide**.
5. **Cover to cover (owner, 2026-11-24):** instead of approaching in an empty field it **always hides behind a wall unless there is literally zero cover**, creeping to **closer and closer walls** while not looked at. **If you approach it, it runs to the next farther wall.** Owner's picture: "behind a tree out your window, look away, it walks up to your wall and looks through the window; run at it, even from inside the house, and it might run away toward the tree again".
6. **Leaving by day (owner, 2026-11-24):** it **walks behind a wall before despawning** in the daytime, and is **more likely to despawn if you don't look at it**.

## Startle meter (what makes it explode)

- Things that **attack it** or **move quickly near it** startle it. Startles fill an **explosion meter**; a full meter means it explodes.
- **One attack** fills it partway, and it **calms down** from that. **Repeated attacks** keep building it until it blows.
- **Repeated speed** near it (sprinting, fast movement) builds the meter the same way.
- **Being chased (owner, 2026-11-29):** a creeper running from a player fills the meter a bit, up to a limit: never enough to explode alone, but chasing plus one hit sets it off.
- So a player can approach a creeper calmly (sneaking); chasing it, rushing it, sprinting around it or hitting it repeatedly sets it off.

## Spawning (owner)

- **Direction for the whole mobs mod:** almost no random spawning. Mobs come from deliberate placement (sleepers, structures, camps), not vanilla's random spawns.
- **Creepers:** vanilla's random natural creeper spawns are off. The mod spawns its own "natural" creepers at night:
  - **behind cover, just outside the player's view**, at a watching distance;
  - **as many as needed, spaced apart** (owner, 2026-11-29): a new watcher never spawns within 48 blocks of another, so a player travelling at night keeps meeting new ones peeking at them, and one standing still keeps one.
  - At any point at night the player could turn around fast and see one, half behind a tree in the distance, looking at them.
  - Creepers from spawners, structures and commands are unaffected.
- **Peekaboo:** a half-hidden creeper that the player looks at moves about **95 % behind its cover** until they look away, then eases back out and keeps watching.

## Blindness

A **blinded** creeper can't see motion, so all of the above is off while it's blind (e.g. after a Blindness gem hit).

## Charged creepers

Charged creepers keep vanilla's suicide-bomber behavior.

## Owner answers

- **C1 fuse:** a full meter starts vanilla's 1.5 s hiss and swell. During the hiss it **defuses** if nothing attacks it and the target either **sneaks** or **moves outside its trigger range**. A player who hears the hiss, crouches and backs up is safe. Owner, 2026-12-17: "the expectation was vanilla's ability to stop the hiss, mostly": vanilla's exits (beyond 7, out of sight) work even after a hit; a hit takes away only the sneak.
- **C2 watching:** it **never stops watching a player** within aggro range (24 blocks, widened by the owner from vanilla's 16; see [numbers](numbers-and-choices.md)). The meter still drains when nothing startles it (that is the calming down).
- **C3 fast movement:** **any living thing moving faster than a walk within about 6 blocks** startles it: panicking animals, hopping rabbits, running horses and mobs, and players sprinting, gliding (elytra or Glider) or riding. Being knocked toward it (e.g. by Wind Burst) counts too (B18: the same rule for everyone).
- **C4 projectiles:** projectiles flying close past it (near-misses) startle it, not just hits. So rapid things like snowballs set it off from afar; to kill one without an explosion, slay it in melee or one-shot it with a strong bow.
- **C5 no cover:** only when there is no cover at all (watcher item 5): on open ground with nothing to hide behind, it creeps to an **uncomfortably close** distance and stares: just outside the range where a player could sprint and hit it in one motion, so dashing toward it makes it back up (owner: numbers to be playtested).
