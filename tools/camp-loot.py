"""Camp chest loot tables from one description, vanilla-dungeon style: every pool is weighted rolls (with empty
entries), nothing guaranteed. Deeper chests get more treasure rolls, fewer empties, less filler, rarer items.

Rules (owner, 2026-11-29; specs/monster-camps/chest-tiers.md "Chest tiers"): every chest going down beats the one above,
roughly doubling, value following how well defended each chest is (fire < tower and skull rock on the surface <
top room < middle room < hoard); the leader's hall always holds a hoard, the full one only three floors down, so two-floor camps
have a lower curve; nothing guaranteed, vanilla-style weighted rolls with empty entries.

Usage: python tools/camp-loot.py            score the tables as written in this file (and the skull chest)
       python tools/camp-loot.py --write    also write them to the mod's loot_table/chests
"""
import json
import pathlib
import sys
from collections import defaultdict


def mean(n):
    if isinstance(n, (int, float)):
        return float(n)
    t = n.get('type', 'minecraft:uniform')
    if t.endswith('uniform'):
        return (mean(n['min']) + mean(n['max'])) / 2
    if t.endswith('constant'):
        return float(n['value'])
    if t.endswith('binomial'):
        return mean(n['n']) * mean(n['p'])
    raise ValueError(n)


def mods(e):
    m = e.get('modifier', e.get('functions', []))
    if isinstance(m, dict):
        m = [m]
    out = []
    for f in m:
        if isinstance(f, dict) and f.get('type', '').endswith('sequence'):
            out += f.get('functions', f.get('modifiers', []))
        else:
            out.append(f)
    return out


def ftype(f):
    return (f.get('type') or f.get('function') or '').replace('minecraft:', '')


def conds(x):
    c = x.get('condition', x.get('conditions', []))
    return [c] if isinstance(c, dict) else c


def entry_name(e):
    name = e.get('name', e.get('type', '?')).replace('minecraft:', '')
    tags = []
    for f in mods(e):
        fn = ftype(f)
        if fn.startswith('enchant'):
            tags.append('enchanted')
        if fn == 'set_potion':
            tags.append(f.get('id', '').replace('minecraft:', ''))
    if 'empty' in e.get('type', ''):
        return '(nothing)'
    return name + (' [' + ','.join(tags) + ']' if tags else '')


def count_mean(e):
    c = 1.0
    for f in mods(e):
        if ftype(f) == 'set_count':
            c = mean(f['count'])
    return c


def ev(path):
    d = json.load(open(path, encoding='utf-8'))
    out = defaultdict(float)
    for pool in d['pools']:
        rolls = mean(pool.get('rolls', 1)) + mean(pool.get('bonus_rolls', 0)) * 0
        chance = 1.0
        for c in conds(pool):
            if (c.get('type') or c.get('condition', '')).endswith('random_chance'):
                chance *= c['chance']
        entries = pool['entries']
        total = sum(e.get('weight', 1) for e in entries)
        for e in entries:
            share = e.get('weight', 1) / total
            n = entry_name(e)
            for c in conds(e):
                if (c.get('type') or c.get('condition', '')).endswith('random_chance'):
                    share *= c['chance']
            if n == '(nothing)':
                continue
            out[n] += rolls * chance * share * count_mean(e)
    return out





def count(lo, hi):
    return {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}


def item(name, weight, lo=1, hi=1, modifier=None):
    e = {"type": "minecraft:item", "name": "minecraft:" + name, "weight": weight}
    if modifier is not None:
        e["modifier"] = modifier
    elif (lo, hi) != (1, 1):
        e["modifier"] = count(lo, hi)
    return e


def empty(weight):
    return {"type": "minecraft:empty", "weight": weight}


def rand_ench():
    return {"type": "minecraft:enchant_randomly", "options": "#minecraft:on_random_loot"}


def lvl_ench(lo, hi):
    return {"type": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": lo, "max": hi},
            "options": "#minecraft:on_random_loot"}


def rolls(lo, hi=None):
    return lo if hi is None or hi == lo else {"type": "minecraft:uniform", "min": lo, "max": hi}


FILLER = [item("bone", 20, 1, 4), item("rotten_flesh", 16, 1, 4), item("arrow", 14, 2, 8), item("string", 10, 1, 3)]

# fire chest: supplies only (free, by the fire, no fight)
FIRE = {"pools": [
    {"rolls": rolls(3, 5), "entries": FILLER + [item("bread", 10, 1, 3), item("leather", 8, 1, 3), item("gunpowder", 6, 1, 2),
                                                item("coal", 8, 1, 3), item("iron_nugget", 8, 2, 6), item("gold_nugget", 5, 1, 4)]},
    {"rolls": 1, "entries": [empty(10), item("iron_ingot", 8, 1, 2), item("gold_ingot", 4, 1, 1), item("emerald", 3, 1, 1)]},
]}


def treasure(empties, gear_ench, rare):
    """One treasure pool's entries: metals and food always possible; gear enchanted as given; rare goods as given."""
    e = [empty(empties), item("iron_ingot", 12, 1, 3), item("gold_ingot", 8, 1, 2), item("emerald", 7, 1, 2),
         item("golden_carrot", 5, 1, 3), item("book", 4, modifier=gear_ench), item("iron_sword", 3, modifier=gear_ench),
         item("bow", 3, modifier=gear_ench), item("saddle", 2), item("name_tag", 2)]
    return e + rare


ARMOR = lambda ench: [item("iron_helmet", 2, modifier=ench), item("iron_chestplate", 1, modifier=ench),  # noqa: E731
                      item("iron_leggings", 1, modifier=ench), item("iron_boots", 2, modifier=ench), item("iron_axe", 2, modifier=ench)]

# floor 1 (the cellar under the fire)
ROOM = {"pools": [
    {"rolls": rolls(2, 4), "entries": FILLER + [item("coal", 8, 1, 3), item("candle", 4, 1, 2), item("iron_nugget", 10, 2, 6), item("gold_nugget", 8, 2, 6)]},
    {"rolls": rolls(1, 2), "entries": treasure(18, rand_ench(), [item("chainmail_chestplate", 2), item("chainmail_helmet", 2)])},
]}

# floor 2 of a three-floor camp (the middle floor)
HALL = {"pools": [
    {"rolls": rolls(2, 3), "entries": FILLER + [item("iron_nugget", 10, 3, 8), item("gold_nugget", 10, 3, 8)]},
    {"rolls": rolls(2, 3), "entries": treasure(16, rand_ench(), ARMOR(rand_ench()) + [item("golden_apple", 1)])},
]}

# the leader's hall of a camp with one or two floors
HOARD_LESSER = {"pools": [
    {"rolls": rolls(2, 3), "entries": FILLER + [item("gold_nugget", 12, 3, 9), item("iron_nugget", 8, 3, 8)]},
    {"rolls": rolls(2, 3), "entries": treasure(12, lvl_ench(5, 10), ARMOR(lvl_ench(5, 10)) + [item("golden_apple", 2), item("diamond", 1)])},
]}

# the leader's hall of a three-floor camp
HOARD = {"pools": [
    {"rolls": rolls(2, 3), "entries": FILLER + [item("gold_nugget", 12, 3, 9), item("iron_nugget", 8, 3, 8)]},
    {"rolls": rolls(3, 5), "entries": treasure(8, lvl_ench(5, 12), ARMOR(lvl_ench(5, 12)) + [item("golden_apple", 3), item("diamond", 1)])},
]}

def tipped(potion, weight):
    return {"type": "minecraft:item", "name": "minecraft:tipped_arrow", "weight": weight,
            "modifier": [count(2, 6), {"type": "minecraft:set_potion", "id": "minecraft:" + potion}]}


DISCS = ["13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward", "11", "wait", "lava_chicken"]

# surface chests behind walls (tower, skull rock): between the fire chest and the top room
TOWER = {"pools": [
    {"rolls": rolls(3, 5), "entries": [item("arrow", 20, 8, 16), tipped("slowness", 4), tipped("poison", 3), tipped("weakness", 3),
                                       item("string", 10, 2, 5), item("feather", 8, 2, 6), item("flint", 6, 1, 4), item("bread", 6, 1, 3),
                                       item("iron_ingot", 3, 1, 2), item("gold_nugget", 4, 2, 6)]},
    {"rolls": 1, "entries": [empty(14), item("bow", 6), item("bow", 2, modifier=rand_ench()), item("crossbow", 4),
                             item("crossbow", 1, modifier=rand_ench())]},
    {"rolls": 1, "entries": [empty(18), item("spyglass", 4), item("golden_carrot", 3, 1, 2), item("emerald", 2)]},
]}

SKULL = {"pools": [
    {"rolls": rolls(3, 5), "entries": FILLER + [item("gold_nugget", 12, 2, 6), item("iron_nugget", 8, 2, 6), item("golden_carrot", 3, 1, 2)]},
    {"rolls": 1, "entries": treasure(42, rand_ench(), [])},
    {"rolls": 1, "condition": {"type": "minecraft:random_chance", "chance": 0.08},
     "entries": [{"type": "minecraft:item", "name": "minecraft:music_disc_" + d} for d in DISCS]},
]}

TABLES = {"monster_camp": FIRE, "camp_tower": TOWER, "camp_skull": SKULL, "camp_room": ROOM, "camp_hall": HALL,
          "camp_hoard_lesser": HOARD_LESSER, "camp_hoard": HOARD}

VALUE = {'emerald': 1, 'iron_ingot': 0.5, 'gold_ingot': 0.6, 'iron_nugget': 0.055, 'gold_nugget': 0.067, 'diamond': 4,
         'golden_apple': 3, 'book [enchanted]': 3, 'iron_sword [enchanted]': 2.5, 'iron_axe [enchanted]': 2.5,
         'iron_boots [enchanted]': 2.5, 'iron_chestplate [enchanted]': 3, 'iron_helmet [enchanted]': 2.5,
         'iron_leggings [enchanted]': 2.5, 'bow [enchanted]': 2, 'golden_carrot': 0.4, 'name_tag': 2, 'saddle': 2,
         'chainmail_chestplate': 1.5, 'chainmail_helmet': 1, 'bow': 0.5, 'crossbow': 0.6, 'crossbow [enchanted]': 2,
         'spyglass': 1, 'tipped_arrow [slowness]': 0.1, 'tipped_arrow [poison]': 0.1, 'tipped_arrow [weakness]': 0.1}


def score(path):
    t = ev(path)
    value = sum(VALUE.get(k, 0) * v for k, v in t.items()) + sum(v * 3 for k, v in t.items() if k.startswith('music'))
    special = sum(v for k, v in t.items() if 'enchanted' in k or k in ('saddle', 'name_tag', 'golden_apple', 'diamond')
                  or k.startswith('music') or k.startswith('chainmail'))
    return value, special, t


if __name__ == '__main__':
    out = pathlib.Path(__file__).resolve().parent.parent / 'mods/bubbas_reworked_mobs/src/main/resources/data/bubbas_reworked_mobs/loot_table/chests'
    import tempfile
    with tempfile.TemporaryDirectory() as td:
        tmp = pathlib.Path(td)
        for name, table in TABLES.items():
            body = {"type": "minecraft:chest", "pools": table["pools"]}
            (tmp / (name + '.json')).write_text(json.dumps(body, indent=2) + '\n', encoding='utf-8')
            if '--write' in sys.argv:
                (out / (name + '.json')).write_text(json.dumps(body, indent=2) + '\n', encoding='utf-8')
        for name in TABLES:
            src = tmp / (name + '.json')
            v, sp, t = score(src)
            print(f"{name:18} value {v:4.1f}  special items {sp:4.2f}  diamonds {t.get('diamond', 0):.3f}  golden apples {t.get('golden_apple', 0):.3f}")
