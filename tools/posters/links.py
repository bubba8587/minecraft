#!/usr/bin/env python3
# dte:A3
"""Links between field guide spreads: real places where one feature meets another in game (specs/posters.md, "Links").

Each spread shows its half of a link (a matching drawing, a fogged part, a page tab) and names it in its module's
`LINKS = {"<id>": "<partner spread>"}`. `python3 tools/posters/guides.py --links` prints them and checks both halves.
"""
from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class Link:
    id: str
    a: str
    b: str
    what: str
    source: str


# Registry
LINKS: list[Link] = [
    Link('crypt_vault', 'graveyards', 'relic_vaults',
         "35 % of noble crypts hide a small relic vault whose stair starts behind the crypt's far wall",
         'specs/graveyards.md "Crypt vaults behind noble crypts"; specs/totems-artifacts/relics.md room table'),
    Link('crypt_warding', 'graveyards', 'totems',
         "a Warding statue stands in each crypt wing's aisle (noble 85 %, family 65 %, pauper 35 %)",
         'specs/graveyards.md "Warding statues in crypts" (GraveTuning.CRYPT_STATUE_*)'),
    Link('noble_gems', 'graveyards', 'gems',
         'the noble dead wear gemmed finery and fight in it',
         'specs/graveyards.md "Noble dead in gemmed armor" (NOBLE_GEM_CHANCE)'),
    Link('vault_guard', 'relic_vaults', 'undead',
         'a sitting skeleton sleeper guards the named vaults',
         'specs/totems-artifacts/relics.md room table, "Sitting guard"'),
    Link('vault_weapon_gems', 'relic_vaults', 'gems',
         'the pedestal weapon carries gems (two in a grand vault)',
         'specs/totems-artifacts/relics.md "Relic vaults: the room" (socket_random_gems)'),
    Link('pedestal_statue', 'relic_vaults', 'totems',
         'half the pedestals hold a working totem statue; only grand vaults the Beginning or the End',
         'specs/totems-artifacts/relics.md (PRIME_STATUE_CHANCE)'),
    Link('rune_sites', 'wander', 'relic_vaults',
         'rune pattern sites are solved by carving the matching runes with the Chisel',
         'specs/wanderings/sites.md rune patterns; specs/totems-artifacts/relics.md "The rune panel"'),
    Link('scuttler_runes', 'scuttler', 'relic_vaults',
         'Scuttler stations are addressed with Chisel runes',
         'specs/world-tweaks/scuttler-golem.md (ScuttlerRunesBridge); specs/totems-artifacts/relics.md "The rune panel"'),
    Link('warding_sleepers', 'totems', 'undead',
         'a Warding pulse calms sleepers within 8; a statue keeps them asleep',
         'specs/totems-artifacts/warding.md (PULSE_CALM_POINTS); statues.md'),
    Link('talisman_glow', 'totems', 'undead',
         'the Grave Talisman glows near sleepers and any undead (40 / 24 / 12 blocks)',
         'specs/totems-artifacts/grave-talisman.md (TALISMAN_RANGE)'),
    Link('warding_captain', 'totems', 'wither_captain',
         "a Warding pulse or ward breaks the Captain's summoning",
         'specs/wither-captain.md player-action table (WARDED_TICKS); WardingGameTest.pulseBreaksAWitherCaptainsSummoning'),
    Link('warding_piglin', 'totems', 'boss_piglin',
         'warded, the Boss Piglin leaves his throne, backs off and comes back to sit',
         'specs/boss-piglin.md; wardedOffHeLeavesEveryStateThenSitsAgain'),
    Link('keeping_soulfire', 'soulfire', 'totems',
         'a Soulfire death skips the Totem of Keeping and of Undying, unless you wear Soulguard',
         'specs/soulfire.md "Totems"; TotemsGameTest.keepingSkippedOnSoulfireDeath'),
    Link('captain_soul_lava', 'wither_captain', 'soulfire',
         'the Captain wells up Soulfire Lava; a blaze in it becomes a Soulfire Blaze',
         'specs/wither-captain.md "Soul lava"; specs/world-tweaks/soulfire-lava.md (blazeTransformsIntoSoulfireBlaze)'),
    Link('captains_helm', 'wither_captain', 'soulfire',
         "the Captain's Helm carries Soulguard I",
         'specs/wither-captain.md "Captain\'s Helm"; specs/soulfire.md "Soulguard"'),
    Link('star_shards', 'wither_captain', 'gems',
         'four Nether Star Shards make a star, a second way to Base Power VI',
         'specs/wither-captain.md "Nether Star Shard"; specs/effect-gems/design.md'),
    Link('stoker_soul_lava', 'stoker', 'soulfire',
         'a Stoker burns a Soulfire Lava bucket like any lava bucket, twice as long',
         'specs/world-tweaks/soulfire-lava.md; specs/world-tweaks/stoker-golem.md'),
    Link('apothecary_gems', 'wander', 'gems',
         'the Apothecary sells gems for Wanderite',
         'specs/wanderings/visitors.md Wanderite table (PRICE_EFFECT_GEM, PRICE_SPECIAL_GEM)'),
    Link('flagpole_dead', 'wander', 'undead',
         '75 % of summit flagpoles have a resting skeleton beside them',
         'specs/wanderings/structures.md (FLAGPOLE_RESTING_DEAD_CHANCE)'),
    Link('silence_gem', 'gems', 'undead',
         "a worn Silence gem drops step sounds, which sleepers don't hear",
         'specs/effect-gems/beyond-potions.md; specs/undead/hearing-and-waking.md'),
    Link('soul_lava_rod', 'lava_fishing', 'soulfire',
         'fishing Soulfire Lava needs a Soulguard rod; its treasure holds soul blaze rods and all three soul books',
         'specs/world-tweaks/lava-fishing.md rod table and loot'),
    Link('ghost_puffer_phasing', 'lava_fishing', 'soulfire',
         'eating a Ghost Puffer gives 3 s of Phasing',
         'specs/world-tweaks/lava-fishing.md "Puffers have a use" (GHOST_PUFFER_PHASING_TICKS)'),
    Link('lava_treasure_gems', 'lava_fishing', 'gems',
         'lava treasure has an 8 % roll for a Fire Resistance or Strength gem',
         'specs/effect-gems/loot.md; Infused Gems crossmod/lava_fishing_treasure.json'),
    Link('lava_treasure_quartz', 'lava_fishing', 'beacons_mining',
         'quartz tools and armour are lava fishing treasure',
         'specs/reworked-mining.md (LAVA_FISHING_QUARTZ_GEAR_WEIGHT); specs/world-tweaks/lava-fishing.md loot'),
    Link('fortification_blast', 'creepers_drowned', 'totems',
         'near a Totem of Fortification (held, a statue or in a beacon) explosions break no blocks',
         'specs/totems-artifacts/fortification.md (FORTIFY_RADIUS)'),
    Link('blindness_creeper', 'creepers_drowned', 'gems',
         'a Blindness gem hit blinds a creeper: its meter only drains and a hiss defuses',
         'specs/creepers/senses-and-fuse.md "Blindness"; specs/effect-gems/weapons.md'),
    Link('blast_finds', 'creepers_drowned', 'beacons_mining',
         'explosions in stone and deepslate can drop rare finds at the no-Fortune odds',
         'specs/reworked-mining.md "Rare finds in plain stone"'),
    Link('crypt_shreds', 'graveyards', 'relic_vaults',
         'crypt chests hold relic map shreds (pauper 15 %, family 35 %, noble 50 %)',
         'specs/totems-artifacts/relics.md shred table (RelicTuning)'),
    Link('crypt_talisman', 'graveyards', 'totems',
         'family and noble crypt chests hold the Grave Talisman (15 % / 25 %)',
         'specs/graveyards.md; TotemsTuning.TALISMAN_LOOT'),
    Link('crypt_sleepers', 'graveyards', 'undead',
         'crypts are full of the sleeping dead, who wake as anywhere else (the resting dead of the yards never wake)',
         'specs/graveyards.md "Crypt sleepers"; "The resting dead"'),
    Link('camp_shreds', 'camps', 'relic_vaults',
         'camp fire and room chests hold relic map shreds (30 %), a dungeon hoard 40 %',
         'specs/totems-artifacts/relics.md shred table; specs/monster-camps/chest-tiers.md'),
    Link('camp_warding', 'camps', 'totems',
         'about four linked Warding statues ward a medium camp, dungeon included; no patrol spawns in a ward',
         'specs/totems-artifacts/warding.md "Statue links"; specs/monster-camps/patrols.md'),
    Link('camp_fire_ward', 'camps', 'undead',
         'a lit fire keeps idle monsters away, and a lit campfire quiets a whole camp',
         'specs/undead/fire-ward.md; specs/monster-camps/banners-and-resets.md'),
    Link('nether_outposts', 'camps', 'boss_piglin',
         'Nether outposts are monster camps of piglin brutes',
         'specs/monster-camps/nether-outposts.md'),
    Link('post_wanderers', 'camps', 'wander',
         'trader posts receive the Wandering Trader or a Wandering Visitor with its animals penned',
         'specs/monster-camps/trader-posts.md; specs/wanderings/visitors.md'),
    Link('graveyard_map', 'camps', 'graveyards',
         'apprentice cartographers sell Graveyard and Monster Camp Explorer Maps (8 emeralds and a compass)',
         'specs/monster-camps/placement-and-maps.md'),
    Link('wanderite_beacon_base', 'beacons_mining', 'wander',
         'a Block of Wanderite works as beacon base',
         'specs/wanderings/wanderite.md (beacon_base_blocks)'),
    Link('gems_in_beacons', 'beacons_mining', 'gems',
         'a gem in the beacon slot gives its effect to everything in range at half strength',
         'specs/effect-gems/beacons.md (BEACON_SHARE)'),
    Link('totems_in_beacons', 'beacons_mining', 'totems',
         'eight totems work in the beacon slot, Warding warding the whole area',
         'specs/reworked-beacons.md; specs/totems-artifacts/shared-mechanics.md'),
    Link('true_unbreaking_crypts', 'beacons_mining', 'graveyards',
         'True Unbreaking books lie in 20 % of noble crypt chests, their main source',
         'specs/reworked-mining.md "True Unbreaking" (TRUE_UNBREAKING_LOOT)'),
    Link('haste_mining', 'beacons_mining', 'gems',
         'Haste gems and gem mining speed stack on top of the mining curve',
         'specs/reworked-mining.md'),
    Link('warding_spiders', 'spiders_slimes', 'totems',
         'nest spiders never drop on a warded player, and a warded giant lets go of its catch and backs off',
         'specs/spiders/nests.md; specs/spiders/giants.md (WARDED)'),
    Link('parasitic_glider', 'beacons_mining', 'fortresses_glider',
         'Parasitic goes on anything with durability, the Glider included (a book at the anvil; the Glider takes no table)',
         'specs/world-tweaks/parasitic.md (supported_items #enchantable/durability); specs/extra-recipes-mod.md "Glider" (Enchanting)'),
    Link('fabricator_pair', 'fabricators', 'beacons_mining',
         "a Fabricator's two halves are a paired beacon holding a Mining Fatigue gem; its Heart works in any beacon",
         'specs/mob-factory/running.md "Debuffs"; specs/reworked-beacons.md'),
    Link('fabricator_shreds', 'fabricators', 'relic_vaults',
         'Fabricator office chests hold relic map shreds (25 %)',
         'specs/totems-artifacts/relics.md shred table (RelicTuning)'),
    Link('fabricator_map', 'fabricators', 'camps',
         'expert cartographers sell a Fabricator explorer map (20 emeralds and a compass)',
         'specs/monster-camps/placement-and-maps.md'),
    Link('cairn_beginning', 'endermen', 'totems',
         'three in ten finished cairns leave a Totem of the Beginning, once ever',
         'specs/endermen/ripple-and-pulse.md "Cairn offerings" (OFFERING_SHARE); specs/totems-artifacts/beginning.md'),
    Link('end_kin', 'endermen', 'totems',
         'held, the Totem of the End makes endermen treat you as kin, cairn anger included',
         'specs/totems-artifacts/end.md'),
    Link('sanctuary_seen_first', 'front', 'beginning',
         "the sanctuary the old-book page shows from above is the plan on the Beginning's own page",
         'specs/field-guide.md "The Beginning" (seen first, understood last); BeginningSanctuaryBuilder'),
    Link('weathered_gates', 'wander', 'gates',
         "rare weathered gates crumble on the Overworld's dry land, on a stone dais, 8-10 of their 14 Overworld runes carved on the "
         "front face; two neighbouring gates show the whole pattern between them",
         'specs/totems-artifacts/the-beginning.md "Weathered Ruined Gates" (WeatheredGateShares.kept: WEATHERED_GATE_HALF 7 plus '
         'MIN_EXTRA / MAX_EXTRA 1-3; half() a checkerboard on placement regions; WeatheredGatePiece.base)'),
    Link('overworld_pattern', 'gates', 'beginning',
         "the runes a weathered gate keeps are its half of the Overworld gate's 14-rune pattern, the gate the Beginning's north "
         "bridge leads to",
         'specs/totems-artifacts/the-beginning.md "Weathered Ruined Gates" (WeatheredGateShares.halfRunes: the Overworld '
         'pattern from BeginningPatterns)'),
    Link('echo_banner', 'camps', 'after',
         "after Finality every monster camp's banners turn white, the Beginning's ring and four spokes on them, and must be "
         "broken again to clear it",
         'specs/monster-camps/haunted.md (CampHaunting.layers; banners broken again to clear the camp)'),
    Link('cairn_inverted', 'endermen', 'beginning',
         "the underside of the Beginning's plaza is one big enderman cairn of purpur and end rods, grown by the cairns' own "
         "grammar and hung point down",
         'specs/totems-artifacts/the-beginning.md "The plaza island from the side: an upside-down enderman cairn" '
         '(BeginningIsles.CairnTree, CairnDesign.growTrunk)'),
    Link('ring_plinths', 'totems', 'beginning',
         "each totem's statue has its own plinth on the sanctuary's ring round the Heart Altar",
         'specs/totems-artifacts/the-beginning.md "outer ring plinths" (BeginningSanctuaryBuilder.PLINTHS)'),
    Link('undying_plinth', 'soulfire', 'beginning',
         "one plinth on the ring waits for a statue of vanilla's Totem of Undying",
         'specs/totems-artifacts/the-beginning.md "outer ring plinths" (UNDYING, gold accent)'),
    Link('gate_runes', 'relic_vaults', 'beginning',
         "a Beginning Gate lights when all 14 frame runes are carved with the Chisel in its world's pattern",
         'specs/totems-artifacts/the-beginning.md "14-Rune White Gates" (BeginningPatterns); specs/totems-artifacts/chisel.md'),
    Link('grand_pedestal_plinth', 'relic_vaults', 'beginning',
         "only a grand vault's pedestal can hold a statue of the Beginning, the totem the Heart Altar waits for",
         'specs/totems-artifacts/relics.md room table ("Pedestal: statue"); the-beginning.md "Heart Altar"'),
    Link('heart_offering', 'endermen', 'beginning',
         "the Totem of the Beginning a cairn offers is the Heart Altar's key",
         'specs/endermen/ripple-and-pulse.md "Cairn offerings"; specs/totems-artifacts/the-beginning.md "Gated Heart Altar"'),
    Link('echo_gems', 'gems', 'beginning',
         "the Echoes that hunt a Totem of Unending's carrier wear a copy of their gem-socketed armour, never dropped",
         'specs/totems-artifacts/echoes.md "What an Echo is" (EchoEntity.mirror: ItemStack.copy of each armour slot, '
         'Infused Gems sockets included; every equipment drop chance 0)'),
    Link('sift_spoke', 'beginning', 'after',
         "the haunted white banner's fourth spoke points south where the Sifting statue stands with no gate, only SIFT",
         'specs/field-guide.md "After Finality"; specs/totems-artifacts/the-beginning.md; specs/monster-camps/haunted.md'),
    Link('cairn_shreds', 'endermen', 'relic_vaults',
         'a cairn trade sometimes brings back a relic map shred beside its answer (10 %)',
         'specs/totems-artifacts/relics.md shred table; specs/endermen/trading.md'),
]


def by_id() -> dict[str, Link]:
    return {link.id: link for link in LINKS}


def check(spread_links: dict[str, dict[str, str]]) -> tuple[list[str], list[str]]:
    """Errors (a broken or unregistered half) and open links (the partner spread isn't built yet)."""
    errors, open_ = [], []
    reg = by_id()
    for spread, shown in spread_links.items():
        for lid, partner in shown.items():
            link = reg.get(lid)
            if link is None:
                errors.append(f"{spread}: link '{lid}' is not in tools/posters/links.py")
            elif {spread, partner} != {link.a, link.b}:
                errors.append(f"{spread}: link '{lid}' joins {link.a} and {link.b}, not {spread} and {partner}")
    for link in LINKS:
        for side, other in ((link.a, link.b), (link.b, link.a)):
            if side not in spread_links:
                open_.append(f"{link.id}: no {side} spread yet (its other half is on {other})")
            elif link.id not in spread_links[side]:
                errors.append(f"{side}: doesn't show its half of '{link.id}' ({link.what})")
    return errors, sorted(set(open_))
