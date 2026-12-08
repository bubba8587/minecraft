# Drowned

*Part of [[Bubba's Reworked Mobs]].*

> [!infobox] Drowned (reworked)
> | | |
> |---|---|
> | **Behavior** | Lurks by the shore, hunts swimmers and boats, grabs and drowns |
> | **Health** | Three times normal, heavy armor |
> | **Tridents** | Not thrown; found in buried treasure |

A **drowned** in [[Bubba's Reworked Mobs]] lurks in shallow water along shores, hunts swimmers, and drags unguarded targets down to drown.

## Spawning

- Drowned spawn in water as in vanilla.
- The reduced monster rate (see [[Monster Spawning]]) holds them back less than other monsters: once the reduced limit is full, a drowned can still spawn naturally as long as fewer than five drowned are within about 48 blocks of the spot, so a player traveling along a coast or river can expect up to five nearby.
- Zombies that drown turn into drowned.
- Drowned from spawners and trial spawners behave as normal vanilla drowned.
- The crew sleeping inside shipwrecks wake up as ordinary vanilla drowned (see [[Shipwreck Crew]]).

## Behavior

### Lurking

- Swims to a shallow spot by the shore, about two blocks deep, and waits facing the land with only its eyes and the top of its head above the water.
- Sinks out of sight when someone looks toward it and rises again when they look away; it will not grab anyone who is watching it.
- Gently drifts in place and occasionally dips under for a moment.
- When nobody is looking its way, it may move to another shallow spot.
- Follows a player who walks along the shore, so a drowned seen a moment ago may have relocated when the player looks back.
- Notices players within about 32 blocks; a sneaking player only from closer, and an invisible one only from right next to it.
- If it cannot reach a shallow spot, it gives up after a few seconds and picks another.
- If hit from dry land while lurking or swimming, it ducks under and relocates.

### Hunting swimmers

- A player swimming or diving within about 32 blocks of a drowned that can see them is hunted, day or night. Wading at the edge with the head above water doesn't count.
- It first rears upright, turns to the swimmer and gurgles, then swims at them.
- It swims faster than a player's ordinary swimming and slower than sprint-swimming.
- When it reaches the swimmer it grabs them and drags them down, as below. It doesn't hit them first.
- Looking at it doesn't stop a hunt.
- It gives up about two seconds after the swimmer leaves the water, and then looks for a spot to lurk nearby. It also gives up on a swimmer more than 40 blocks away, and after half a minute.
- Animals and villagers swimming within about 16 blocks are hunted the same way.
- Hit by someone who is in the water with it, it goes for them.
- Several drowned hunting the same swimmer each take a leg.

### Boats

- A player in a boat or raft on the water is hunted like a swimmer: within about 32 blocks of a drowned that can see them, day or night.
- It swims up under the boat and pounds on the hull, with the sound of a zombie beating on a door. The boat rocks with each blow.
- The fourth blow breaks the boat, a little under four seconds after the first. The boat drops as an item and everyone in it falls into the water.
- A moment later it grabs the player, as it does any swimmer. It never hits the rider while they are in the boat.
- A rowed boat is much faster than a drowned, so a boat that keeps moving gets away. A boat sitting still, for fishing say, does not.
- Animals and villagers in boats, empty boats, and boats on land are left alone.
- With the `mobGriefing` game rule off, drowned ignore boats.

### The grab

- Lunges at a player, animal or villager near the water's edge that has its back turned; it can come a few blocks up onto the bank.
- Just before the lunge it comes up and turns with a splash. Looking at it in that moment sends it back under.
- A lunge that cannot reach its victim (behind a fence, up a high bank) ends after two seconds. After two such lunges it leaves that player alone for about half a minute.
- After a lunge that misses, or after letting go, it backs away under the water for a few seconds.
- Grabs its victim by the ankles and drags it backwards, feet first, into the deepest water nearby. On land it crawls, low and sideways.
- A held player cannot swim up, and sneaking does not get them free. A player who switches to Creative or Spectator mode is let go at once.
- It lets go of anything it has not drowned within a minute.
- Occasionally hits its victim; each hit knocks out some of the victim's breath.

### Grip

- The grip starts half-tight and **tightens the longer the drowned holds on**.
- As it tightens, the drowned strikes more often and harder, knocks out more breath, and more bubbles stream off its victim.
- Every hit on the drowned loosens the grip, from the victim or anyone else; when the grip is gone, it lets go.
- Harder hits loosen it more, so quick, heavy blows work best. Axes and Impaling loosen it most, and Knockback helps.
- A Riptide trident pulls its user free at once, and counts as breaking free for the advancements.
- Water Breathing, Respiration and Conduit Power only buy time.
- An unarmored player who doesn't fight back drowns in under ten seconds.
- The game rule `bubbas_reworked_mobs:show_meters` shows the grip as a blue bar.

- A [[Totem of Warding]] frees the player too: one pulse and the drowned lets go, gurgles and swims away for about 5 seconds, then looks for a new spot (not the one it left).

### Others join in

- Other drowned nearby swim over and grab the victim's other leg, up to three drowned at once.
- Each extra one makes the grip tighten faster and makes blows count for less, so getting free from several usually takes help from another player.

## Loot

- Drowned don't throw tridents. A drowned that picks one up holds it but doesn't throw it.
- Tridents can be found in buried treasure.

## See also

- [[Shipwreck Crew]]
- [[Bogged]]
