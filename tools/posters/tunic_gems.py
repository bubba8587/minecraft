#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Infused Gems (specs/posters.md "Field guides"; its place in the book: specs/field-guide.md,
pages from book.pages("gems"), opening with an icon banner: the gem and cipher on a ribbon, no name, as TUNIC p.13-14).

A spread that teaches and invents no mystery; every line is true to specs/effect-gems/:
  base gems   today's six, Base Power I-VI: amethyst shard, nether quartz, ender pearl, diamond, prismarine shard,
              nether star (design.md "One item, Base Power levels"); the gem swap is parked in BACKLOG;
  three steps brewing stand: a potion (or an item carrying the effect) + a base gem -> Infused Gem; the potion's form
              sets the highest enchant (normal I, splash II, lingering III); enchanting table like gear, 8 shelves for
              II, all 15 for III, the preview names the main effect but not the extra; smithing table, no template,
              3 gems in armour and 2 in a weapon (stations.md);
  who         armour: the wearer; weapon: what it hits; bows turn arrows into tipped ones; a beacon: everything in its
              area, players and mobs alike, at half a full set (beacons.md); better armour holds a gem stronger, gold
              counting as diamond; Haste is found only;
  flaws       a fermented spider eye swaps a gem's drawback and its main, a grade weaker; the grindstone hands gems
              back, broken gear drops them;
  links       halves only (LINKS): where gems are found (the Apothecary for 3 or 4 Wanderite, the noble dead's
              finery, a relic vault's pedestal weapon; an Echo, your own silhouette in shadow with a "?", seen wearing them), shards ×4 for Base Power VI, a worn Silence gem and the
              sleepers' noise meter.
"""
from __future__ import annotations

import io
import base64
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE))

import book  # noqa: E402

PAGES = book.pages("gems")
LINKS = {"echo_gems": "beginning", "star_shards": "wither_captain", "noble_gems": "graveyards", "vault_weapon_gems": "relic_vaults",
         "silence_gem": "undead", "apothecary_gems": "wander", "lava_treasure_gems": "lava_fishing",
         "blindness_creeper": "creepers_drowned",
         "gems_in_beacons": "beacons_mining", "haste_mining": "beacons_mining"}
MOBS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
WA = REPO / "mods/bubbas_wanderings/src/main/resources/assets/bubbas_wanderings/textures"
IG_TEX = REPO / "mods/bubbas_infused_gems/src/main/resources/assets/bubbas_infused_gems/textures/item"

NOTES: list = []


def _png(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _tint_gem_uri(kind: str, rgb: tuple[int, int, int]) -> str:
    """The mod's 16x gem sprite (gem or infused_gem) tinted to an effect's colour, with its outline layer."""
    base = Image.open(IG_TEX / f"{kind}.png").convert("RGBA")
    outline = Image.open(IG_TEX / f"{kind}_outline.png").convert("RGBA")
    out = Image.new("RGBA", base.size, (0, 0, 0, 0))
    bp, op = base.load(), out.load()
    tr, tg, tb = rgb
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = bp[x, y]
            if a > 0:
                op[x, y] = (int(r * tr / 255), int(g * tg / 255), int(b * tb / 255), a)
    out.alpha_composite(outline)
    return _png(out)


def _potion_uri(rgb: tuple[int, int, int], kind: str = "potion") -> str:
    """Vanilla's potion bottle (potion, splash_potion or lingering_potion) with its liquid tinted, as the game draws it."""
    import vanilla_jar
    bottle = vanilla_jar.open_image(f"textures/item/{kind}.png").convert("RGBA")
    overlay = vanilla_jar.open_image("textures/item/potion_overlay.png").convert("RGBA")
    tr, tg, tb = rgb
    px = overlay.load()
    for y in range(overlay.height):
        for x in range(overlay.width):
            r, g, b, a = px[x, y]
            if a > 0:
                px[x, y] = (r * tr // 255, g * tg // 255, b * tb // 255, a)
    bottle.alpha_composite(overlay)
    return _png(bottle)


def _tipped_arrow_uri(rgb: tuple[int, int, int]) -> str:
    import vanilla_jar
    base = vanilla_jar.open_image("textures/item/tipped_arrow_base.png").convert("RGBA")
    head = vanilla_jar.open_image("textures/item/tipped_arrow_head.png").convert("RGBA")
    px = head.load()
    for y in range(head.height):
        for x in range(head.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
    base.alpha_composite(head)
    return _png(base)


# Vanilla effect colours (MobEffects)
SPEED = (51, 235, 255)
POISON = (135, 163, 99)
HASTE = (217, 192, 67)
SILENCE = (40, 96, 112)
RED = "#B0302C"


def crossed(icon: str, cross: bool) -> str:
    """An icon, struck through when it never reaches the sleeper (as the Sleeping Dead page draws it)."""
    mark = ('<svg style="position:absolute; left:-2px; top:-2px;" width="28" height="28" viewBox="0 0 28 28"><path d="M4,4 L24,24'
            f' M24,4 L4,24" stroke="{RED}" stroke-width="4" stroke-linecap="round"/></svg>') if cross else ""
    return f'<span style="position:relative; display:inline-block;">{icon}{mark}</span>'


def icon_banner(T, gem: str) -> str:
    """The section ribbon: a key tile holding the gem, its cipher beside, the rest of the ribbon for cipher lines."""
    import guidekit as gk
    w, h = 806, 118
    body = (f'<svg class="abs" style="left:0; top:0;" width="{w}" height="{h + 24}" viewBox="0 0 {w} {h + 24}">'
            f'<polygon points="0,30 70,30 70,{h + 14} 0,{h + 14} 26,{(h + 44) / 2:.0f}" fill="#6E3A7C" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>'
            f'<polygon points="{w},30 {w - 70},30 {w - 70},{h + 14} {w},{h + 14} {w - 26},{(h + 44) / 2:.0f}" fill="#6E3A7C" stroke="#221830" stroke-width="3" stroke-linejoin="round"/>'
            f'<polygon points="56,{h + 2} 76,{h + 18} 76,{h + 2}" fill="#3E1E48"/><polygon points="{w - 56},{h + 2} {w - 76},{h + 18} {w - 76},{h + 2}" fill="#3E1E48"/>'
            f'<rect x="56" y="6" width="{w - 112}" height="{h - 4}" rx="6" fill="{T.head2}" stroke="#221830" stroke-width="3.2"/>'
            f'<rect x="66" y="14" width="{w - 132}" height="{h - 20}" rx="3" fill="none" stroke="#C9A2D2" stroke-width="1.6" opacity=".7"/></svg>')
    tile = (f'<div class="abs" style="left:96px; top:24px; width:76px; height:72px; background:#fff; border:3px solid #221830; border-radius:12px;'
            f' box-shadow:0 4px 0 #221830; display:flex; align-items:center; justify-content:center;">'
            f'<img class="px" src="{gem}" style="width:52px;" /></div>')
    name = f'<div class="abs" style="left:190px; top:34px;">{gk._sga_img_tag("GEM", (255, 255, 255), scale=5, opacity=.97)}</div>'
    lines = f'<div class="abs" style="left:372px; top:14px;">{gk.cipher(["A [POTION] MADE TO LAST", "SET INTO ARMOR OR A WEAPON", "ITS EFFECT NEVER RUNS OUT"], (255, 255, 255))}</div>'
    return f'<div class="abs" style="left:56px; top:22px; width:{w}px; height:{h + 24}px; z-index:6;">{body}{tile}{name}{lines}</div>'


def found_row(T, gem_uri: str) -> str:
    """Where a gem is found before one is ever made: the Apothecary's stall, the noble dead, a vault's pedestal, lava."""
    import guidekit as gk
    from tunic_totems import arrow_box, page_tab
    px = lambda uri, w, extra="": f'<img class="px" src="{uri}" style="width:{w}px;{extra}" />'  # noqa: E731
    glint = lambda w: px(gem_uri, w, " filter:drop-shadow(0 0 4px #fff) drop-shadow(0 0 2px #fff);")  # noqa: E731
    face = _png(Image.open(WA / "entity/wanderer/wandering_apothecary.png").convert("RGBA").crop((8, 8, 16, 18)))
    wanderite = gk.b64(WA / "item/wanderite.png")
    sleeper = gk.render("undead_lying_zombie")[0]
    sword = gk.item("diamond_sword")
    kw = lambda t: f'<span class="num" style="font-size:20px; color:{T.ink};">{t}</span>'  # noqa: E731
    apothecary = (f'<div style="display:flex; align-items:center; gap:8px;">'
                  f'<span style="display:inline-flex; padding:3px; border:2.4px solid {T.ink}; border-radius:4px; background:#fff;">{px(face, 34)}</span>'
                  f'{px(wanderite, 30)}{kw("3·4")}{page_tab("wander", T.ink, late=True)}</div>')
    noble = (f'<div style="display:flex; flex-direction:column; align-items:flex-start; gap:2px;">'
             f'<div style="position:relative; width:112px; height:62px;">'
             f'<img src="{sleeper}" style="position:absolute; left:0; top:4px; width:112px; filter:grayscale(1) brightness(.22) contrast(1.3);" />'
             f'<span style="position:absolute; left:46px; top:6px;">{px(gk.item("iron_chestplate"), 26)}</span>'
             f'<span style="position:absolute; left:66px; top:0;">{glint(12)}</span></div>{arrow_box("graveyards", "CRYPT", late=True)}</div>')
    weapon = (f'<div style="display:flex; align-items:flex-end; gap:6px;"><div style="position:relative; width:56px; height:70px;">'
              f'<img class="px" src="{sword}" style="position:absolute; left:4px; top:8px; width:48px; transform:rotate(135deg);'
              f' filter:grayscale(1) brightness(.22) contrast(1.3);" />'
              f'<span style="position:absolute; left:18px; top:12px;">{glint(20)}</span></div>{page_tab("relic_vaults", T.ink, late=True)}</div>')
    fire_gem = _tint_gem_uri("gem", (0xFF, 0x99, 0x00))
    lava = (f'<div style="display:flex; align-items:center; gap:6px;">{px(gk.item("fishing_rod"), 34)}'
            f'{px(fire_gem, 30, " filter:drop-shadow(0 0 4px #fff);")}{page_tab("lava_fishing", T.ink)}</div>')
    return (f'<div class="abs" style="left:60px; top:296px; display:flex; align-items:flex-end; gap:28px;">'
            f'{apothecary}{noble}{weapon}{lava}</div>')


def echo_mark(T, gem_uri: str) -> str:
    """Seen wearing gems, never dropping them: an Echo, your own shape in your own armour, in shadow, a glint, a "?" and
    a tab to the Beginning."""
    import guidekit as gk
    from tunic_totems import page_tab
    uri = gk.render("fr_echo")[0]
    return (f'<div class="abs" style="left:792px; top:368px; display:flex; align-items:flex-end; gap:4px;">'
            f'<div style="position:relative; width:32px; height:56px;">'
            f'<img src="{uri}" style="position:absolute; left:0; top:0; width:32px; filter:grayscale(1) brightness(.22) contrast(1.3); opacity:.8;" />'
            f'<img class="px" src="{gem_uri}" style="position:absolute; left:13px; top:20px; width:9px; filter:drop-shadow(0 0 3px #fff) drop-shadow(0 0 2px #fff);" />'
            f'<span style="position:absolute; left:34px; top:-6px; font:900 20px Liberation Serif; color:{T.ink};">?</span></div>'
            f'{page_tab("beginning", T.ink)}</div>')


def build_html() -> str:
    import guidekit as gk
    T = gk.Theme(
        ink="#22202C", accent="#2E9AB0", deep=(40, 84, 118), head="#3C7EA0", head2="#9A5AA8", border="#2C4A62",
        card="#FAFBFC", paper="#F1F2F4",
        wash=("radial-gradient(ellipse 60% 45% at 24% 26%, rgba(170,226,240,.55), transparent 70%),"
              " radial-gradient(ellipse 55% 50% at 78% 72%, rgba(220,190,236,.45), transparent 70%),"
              " radial-gradient(ellipse 40% 30% at 70% 14%, rgba(206,236,226,.4), transparent 70%)"),
        trim="linear-gradient(to right,#2E8AB0,#9A5AA8 50%,#2E8AB0)", corner="#A4B6C8")
    deep, ink = T.deep, T.ink
    I = {k: gk.item(k) for k in ("amethyst_shard", "quartz", "ender_pearl", "diamond", "prismarine_shard", "nether_star",
                                 "lapis_lazuli", "experience_bottle", "fermented_spider_eye", "bow", "iron_chestplate",
                                 "golden_chestplate", "diamond_chestplate", "netherite_chestplate", "diamond_sword", "golden_apple", "leather_boots",
                                 "zombie_spawn_egg")}
    tex = lambda n: _png(__import__("vanilla_jar").open_image(f"textures/block/{n}.png").convert("RGBA").crop((0, 0, 16, 16)))  # noqa: E731
    gem_speed, gem_poison = _tint_gem_uri("gem", SPEED), _tint_gem_uri("gem", POISON)
    inf_speed = _tint_gem_uri("infused_gem", SPEED)
    gem_haste = _tint_gem_uri("gem", HASTE)
    pots = [_potion_uri(SPEED, k) for k in ("potion", "splash_potion", "lingering_potion")]
    brew, ench, smith, beacon = gk.block("gems_brewing_stand"), gk.block("gems_enchanting_table"), gk.block("smithing_table"), gk.block("beacon")
    arrow = gk.arrow(T.accent, 44)
    px = lambda uri, w, extra="": f'<img class="px" src="{uri}" style="width:{w}px;{extra}" />'  # noqa: E731
    rn = lambda t, col=None: f'<span class="kw" style="font-size:18px; color:{col or T.head2};">{t}</span>'  # noqa: E731
    plus = f'<span style="font:900 26px Liberation Sans; color:{ink};">+</span>'

    bases = [("amethyst_shard", "I"), ("quartz", "II"), ("ender_pearl", "III"), ("diamond", "IV"), ("prismarine_shard", "V"), ("nether_star", "VI")]
    shard = _png(Image.open(MOBS / "item/nether_star_shard.png").convert("RGBA"))
    from tunic_totems import page_tab
    star_way = (f'<div style="display:flex; flex-direction:column; align-items:flex-start; gap:2px; margin-left:-20px;">'
                f'<div style="display:flex; align-items:center; gap:2px;">{px(shard, 26)}<span class="num" style="font-size:16px; color:{ink};">×4</span></div>'
                f'{page_tab("wither_captain", ink)}</div>')
    base_row = "".join(f'<div style="display:flex; flex-direction:column; align-items:center; gap:4px;">{px(I[k], 46)}{rn(r)}</div>'
                       + (star_way if r == "VI" else "") for k, r in bases)

    def step(left: float, title: str, n: str, station, body: str, lines: list[str]) -> str:
        return gk.card(left, 568, 254, 556, title, f'<span class="num" style="color:#fff; font-size:22px;">{n}</span>', body=f'''
          <img class="abs px" src="{station[0]}" style="left:{127 - 60}px; top:56px; width:120px;" />
          {body}
          <div class="abs" style="left:16px; top:392px;">{gk.cipher(lines, deep)}</div>''')

    brew_body = (f'<div class="abs" style="left:18px; top:204px; display:flex; flex-direction:column; gap:6px;">'
                 + "".join(f'<div style="display:flex; align-items:center; gap:8px;">{px(p, 36)}{rn(r, ink)}</div>' for p, r in zip(pots, ("I", "II", "III")))
                 + f'</div><div class="abs" style="left:110px; top:250px;">{plus}</div>'
                 f'<div class="abs" style="left:136px; top:236px;">{px(I["amethyst_shard"], 40)}</div>'
                 f'<div class="abs" style="left:110px; top:298px;">{arrow}</div>'
                 f'<div class="abs" style="left:160px; top:280px;">{px(inf_speed, 64)}</div>')
    ench_body = (f'<div class="abs" style="left:20px; top:214px; display:flex; align-items:center; gap:6px;">{px(inf_speed, 44)}{plus}{px(I["lapis_lazuli"], 36)}{plus}{px(I["experience_bottle"], 34)}</div>'
                 f'<div class="abs" style="left:40px; top:290px;">{arrow}</div><div class="abs" style="left:100px; top:268px;">{px(gem_speed, 70)}</div>'
                 f'<div class="abs" style="left:186px; top:290px;">{px(tex("bookshelf"), 40)}</div>')
    smith_body = (f'<div class="abs" style="left:18px; top:206px; display:grid; grid-template-columns:auto auto; gap:12px 16px; align-items:center;">'
                  f'{px(I["diamond_chestplate"], 56)}<div style="display:flex; gap:3px;">{px(gem_speed, 30) * 3}</div>'
                  f'{px(I["diamond_sword"], 56)}<div style="display:flex; gap:3px;">{px(gem_poison, 30) * 2}</div></div>')

    left = f"""
    {icon_banner(T, gem_speed)}
    {gk.blurb("INFUSED GEM", "A potion pressed into stone. It never wears off.", 56, 162, 470)}
    {found_row(T, _tint_gem_uri("gem", (255, 255, 255)))}
    {echo_mark(T, _tint_gem_uri("gem", (255, 255, 255)))}
    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="736" cy="270" r="104" fill="#E4F2F6" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    <img class="abs px" src="{gem_speed}" style="left:676px; top:210px; width:120px;" />

    <div class="abs" style="left:56px; top:398px; width:806px; height:140px;">
      <div class="abs" style="left:0; top:0; background:{T.head2}; border:2.6px solid #5E3468; border-radius:8px; padding:6px 14px;">{gk.head("BASE POWER")}</div>
      <div class="abs" style="left:230px; top:2px;">{gk.cipher(["THE BASE GEM SETS ITS STRENGTH"], deep)}</div>
      <div class="strip" style="left:0; top:52px; width:806px; height:86px;">{base_row}</div>
    </div>

    {step(56, "BREW", "1", brew, brew_body, ["[POTION] AND BASE", "THE BOTTLE SETS", "HOW HIGH IT GOES"])}
    {step(332, "ENCHANT", "2", ench, ench_body, ["LIKE ANY GEAR", "[8] SHELVES FOR II", "ALL [15] FOR III"])}
    {step(608, "SET", "3", smith, smith_body, ["NO TEMPLATE", "[3] IN ARMOR", "[2] IN A WEAPON"])}
    <div class="abs" style="left:296px; top:652px; z-index:9;">{gk.arrow(T.head2, 50)}</div>
    <div class="abs" style="left:572px; top:652px; z-index:9;">{gk.arrow(T.head2, 50)}</div>
    """

    import vanilla_jar
    from tunic_creepers_drowned import blindness_jewel, gem as jewel_gem
    blind_gem = jewel_gem(blindness_jewel())
    creeper_face = _png(vanilla_jar.open_image("textures/entity/creeper/creeper.png").convert("RGBA").crop((8, 8, 16, 16)))
    blind_icon = _png(vanilla_jar.open_image("textures/mob_effect/blindness.png").convert("RGBA"))
    who = lambda x, icon, to, lines: (f'<div class="abs" style="left:{x}px; top:60px; width:240px; display:flex; flex-direction:column; align-items:center; gap:10px;">'  # noqa: E731
                                      f'<div style="display:flex; align-items:center; gap:8px;">{icon}{arrow}{to}</div>{gk.cipher(lines, deep)}</div>')
    tiers = [("iron_chestplate", 40), ("diamond_chestplate", 60), ("golden_chestplate", 60), ("netherite_chestplate", 80)]
    bars = "".join(f'<div style="display:flex; flex-direction:column; align-items:center; justify-content:flex-end; gap:6px; height:150px;">'
                   f'<div style="width:30px; height:{h}px; background:{T.accent}; border:2.4px solid {ink}; border-radius:3px;"></div>{px(I[k], 44)}</div>' for k, h in tiers)

    right = f"""
    {gk.card(56, 40, 806, 280, "WHO IT REACHES", px(gem_speed, 22), body=f'''
      {who(18, px(I["diamond_chestplate"], 54), '<span class="kw" style="font-size:17px;">YOU</span>', ["WORN IT WORKS", "ON THE WEARER"])}
      {who(282, f'<span style="display:inline-flex; align-items:center; gap:2px;">{px(blind_gem, 26)}{px(I["diamond_sword"], 50)}</span>',
           f'<span style="display:inline-flex; align-items:center; gap:4px;">{px(creeper_face, 34)}{px(blind_icon, 22)}{page_tab("creepers_drowned", ink)}</span>',
           ["ON A BLADE IT", "WORKS ON WHAT IT HITS"])}
      {who(546, px(I["bow"], 54), px(_tipped_arrow_uri(POISON), 44), ["A BOW TIPS", "EVERY ARROW"])}
      <div class="abs" style="left:46px; top:198px; display:flex; align-items:center; gap:8px;">
        {px(_tint_gem_uri("gem", SILENCE), 32)}{"".join(crossed(px(I["leather_boots"], 24), i % 2 == 1) for i in range(4))}{gk.arrow(T.accent, 28)}
        <svg width="26" height="44"><rect x="2" y="2" width="20" height="40" rx="4" fill="#E4E0D2" stroke="{ink}" stroke-width="2.4"/>
        <rect x="3.2" y="24" width="17.6" height="16.8" rx="3" fill="#5E8A72"/></svg>
        {page_tab("undead", ink)}</div>
      <div class="abs" style="left:420px; top:200px;">{gk.cipher(["[SILENCE] WORN HUSHES YOUR STEPS"], deep)}</div>''')}

    {gk.card(56, 338, 388, 318, "BEACON", px(I["nether_star"], 22), alt=True, overflow=True, body=f'''
      <img class="abs px" src="{beacon[0]}" style="left:30px; top:66px; width:120px;" />
      <img class="abs px" src="{gem_speed}" style="left:68px; top:40px; width:44px; z-index:6;" />
      <div class="abs" style="left:176px; top:96px; display:flex; gap:6px;">{px(I["zombie_spawn_egg"], 40)}<span class="kw" style="font-size:17px;">+ YOU</span></div>
      <div class="abs" style="left:300px; top:44px;">{page_tab("beacons_mining", ink)}</div>
      <div class="abs" style="left:18px; top:226px;">{gk.cipher(["ALL IN RANGE FEEL IT", "MONSTERS TOO", "AT HALF A FULL SET"], (110, 64, 120))}</div>''')}

    {gk.card(464, 338, 398, 318, "BETTER ARMOR", px(I["netherite_chestplate"], 22), body=f'''
      <div class="abs" style="left:24px; top:56px; width:350px; display:flex; justify-content:space-around; align-items:flex-end;">{bars}</div>
      <div class="abs" style="left:20px; top:236px;">{gk.cipher(["HOLDS A GEM STRONGER", "[GOLD] COUNTS AS [DIAMOND]"], deep)}</div>''')}

    <div class="abs" style="left:56px; top:676px; width:806px; height:230px;">
      <div class="abs" style="left:0; top:0; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px;">{gk.head("A FLAW TURNED")}</div>
      <div class="abs" style="left:0; top:64px; display:flex; align-items:center; gap:10px;">
        <div style="position:relative;">{px(gem_speed, 64)}{px(gem_poison, 28, " position:absolute; right:-8px; bottom:-4px;")}</div>{plus}{px(I["fermented_spider_eye"], 48)}{arrow}
        <div style="position:relative;">{px(gem_poison, 64)}{px(gem_speed, 28, " position:absolute; right:-8px; bottom:-4px;")}</div>{arrow}{px(I["diamond_sword"], 56)}</div>
      <div class="abs" style="left:0; top:150px;">{gk.cipher(["A [FERMENTED SPIDER EYE] SWAPS THE FLAW AND THE GIFT", "EACH TIME A LITTLE WEAKER"], deep)}</div>
    </div>

    {gk.card(56, 916, 806, 1132 - 916, "TAKING THEM OUT", px(gem_speed, 22), alt=True, body=f'''
      <div class="abs" style="left:24px; top:70px; display:flex; align-items:center; gap:8px;">{px(I["diamond_chestplate"], 48)}{arrow}{px(gem_speed, 36)}{px(gem_speed, 36)}</div>
      <div class="abs" style="left:24px; top:136px;">{gk.cipher(["THE [GRINDSTONE] GIVES THEM BACK", "BROKEN GEAR DROPS ITS GEMS"], deep)}</div>
      <div class="abs" style="left:440px; top:76px; display:flex; align-items:center; gap:10px;">{px(gem_haste, 52)}{gk.cipher(["[HASTE] IS ONLY FOUND"], (110, 64, 120))}{page_tab("beacons_mining", ink, late=True)}</div>''')}
    """
    return gk.spread("Infused Gems", T, PAGES, left, right, NOTES)


def render_gems_poster(out_png: Path = REPO / "build/posters/infused_gems_poster.png") -> Path:
    import guidekit as gk
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_gems_poster()
