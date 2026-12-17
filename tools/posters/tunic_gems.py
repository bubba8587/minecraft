#!/usr/bin/env python3
# dte:A3
"""Field guide spread, pages 22-23: Infused Gems (specs/posters.md "Field guides").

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
              back, broken gear drops them.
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
                                 "golden_chestplate", "diamond_chestplate", "netherite_chestplate", "diamond_sword", "golden_apple",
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
    base_row = "".join(f'<div style="display:flex; flex-direction:column; align-items:center; gap:4px;">{px(I[k], 46)}{rn(r)}</div>' for k, r in bases)

    def step(left: float, title: str, n: str, station, body: str, lines: list[str]) -> str:
        return gk.card(left, 556, 254, 560, title, f'<span class="num" style="color:#fff; font-size:22px;">{n}</span>', body=f'''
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
    {gk.ribbon("INFUSED GEMS", T)}
    <div class="abs" style="left:60px; top:148px; width:520px;">
      {gk.cipher(["A [POTION] MADE TO LAST", "SET INTO ARMOR OR A WEAPON", "ITS EFFECT NEVER RUNS OUT", "THREE STATIONS MAKE ONE"], deep)}
    </div>
    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="716" cy="248" r="118" fill="#E4F2F6" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    <img class="abs px" src="{gem_speed}" style="left:646px; top:178px; width:140px;" />

    <div class="abs" style="left:56px; top:386px; width:806px; height:140px;">
      <div class="abs" style="left:0; top:0; background:{T.head2}; border:2.6px solid #5E3468; border-radius:8px; padding:6px 14px;">{gk.head("BASE POWER")}</div>
      <div class="abs" style="left:230px; top:2px;">{gk.cipher(["THE BASE GEM SETS ITS STRENGTH"], deep)}</div>
      <div class="strip" style="left:0; top:52px; width:806px; height:86px;">{base_row}</div>
    </div>

    {step(56, "BREW", "1", brew, brew_body, ["[POTION] AND BASE", "THE BOTTLE SETS", "HOW HIGH IT GOES"])}
    {step(332, "ENCHANT", "2", ench, ench_body, ["LIKE ANY GEAR", "[8] SHELVES FOR II", "ALL [15] FOR III"])}
    {step(608, "SET", "3", smith, smith_body, ["NO TEMPLATE", "[3] IN ARMOR", "[2] IN A WEAPON"])}
    <div class="abs" style="left:296px; top:640px; z-index:9;">{gk.arrow(T.head2, 50)}</div>
    <div class="abs" style="left:572px; top:640px; z-index:9;">{gk.arrow(T.head2, 50)}</div>
    """

    who = lambda x, icon, to, lines: (f'<div class="abs" style="left:{x}px; top:60px; width:240px; display:flex; flex-direction:column; align-items:center; gap:10px;">'  # noqa: E731
                                      f'<div style="display:flex; align-items:center; gap:8px;">{icon}{arrow}{to}</div>{gk.cipher(lines, deep)}</div>')
    tiers = [("iron_chestplate", 40), ("diamond_chestplate", 60), ("golden_chestplate", 60), ("netherite_chestplate", 80)]
    bars = "".join(f'<div style="display:flex; flex-direction:column; align-items:center; justify-content:flex-end; gap:6px; height:150px;">'
                   f'<div style="width:30px; height:{h}px; background:{T.accent}; border:2.4px solid {ink}; border-radius:3px;"></div>{px(I[k], 44)}</div>' for k, h in tiers)

    right = f"""
    {gk.card(56, 40, 806, 230, "WHO IT REACHES", px(gem_speed, 22), body=f'''
      {who(18, px(I["diamond_chestplate"], 54), '<span class="kw" style="font-size:17px;">YOU</span>', ["WORN IT WORKS", "ON THE WEARER"])}
      {who(282, px(I["diamond_sword"], 54), px(I["zombie_spawn_egg"], 40), ["ON A BLADE IT", "WORKS ON WHAT IT HITS"])}
      {who(546, px(I["bow"], 54), px(_tipped_arrow_uri(POISON), 44), ["A BOW TIPS", "EVERY ARROW"])}''')}

    {gk.card(56, 294, 388, 340, "BEACON", px(I["nether_star"], 22), alt=True, overflow=True, body=f'''
      <img class="abs px" src="{beacon[0]}" style="left:30px; top:66px; width:120px;" />
      <img class="abs px" src="{gem_speed}" style="left:68px; top:40px; width:44px; z-index:6;" />
      <div class="abs" style="left:176px; top:96px; display:flex; gap:6px;">{px(I["zombie_spawn_egg"], 40)}<span class="kw" style="font-size:17px;">+ YOU</span></div>
      <div class="abs" style="left:18px; top:226px;">{gk.cipher(["ALL IN RANGE FEEL IT", "MONSTERS TOO", "AT HALF A FULL SET"], (110, 64, 120))}</div>''')}

    {gk.card(464, 294, 398, 340, "BETTER ARMOR", px(I["netherite_chestplate"], 22), body=f'''
      <div class="abs" style="left:24px; top:56px; width:350px; display:flex; justify-content:space-around; align-items:flex-end;">{bars}</div>
      <div class="abs" style="left:20px; top:236px;">{gk.cipher(["HOLDS A GEM STRONGER", "[GOLD] COUNTS AS [DIAMOND]"], deep)}</div>''')}

    <div class="abs" style="left:56px; top:660px; width:806px; height:240px;">
      <div class="abs" style="left:0; top:0; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px;">{gk.head("A FLAW TURNED")}</div>
      <div class="abs" style="left:0; top:64px; display:flex; align-items:center; gap:10px;">
        <div style="position:relative;">{px(gem_speed, 64)}{px(gem_poison, 28, " position:absolute; right:-8px; bottom:-4px;")}</div>{plus}{px(I["fermented_spider_eye"], 48)}{arrow}
        <div style="position:relative;">{px(gem_poison, 64)}{px(gem_speed, 28, " position:absolute; right:-8px; bottom:-4px;")}</div>{arrow}{px(I["diamond_sword"], 56)}</div>
      <div class="abs" style="left:0; top:150px;">{gk.cipher(["A [FERMENTED SPIDER EYE] SWAPS THE FLAW AND THE GIFT", "EACH TIME A LITTLE WEAKER"], deep)}</div>
    </div>

    {gk.card(56, 916, 806, 1132 - 916, "TAKING THEM OUT", px(gem_speed, 22), alt=True, body=f'''
      <div class="abs" style="left:24px; top:70px; display:flex; align-items:center; gap:8px;">{px(I["diamond_chestplate"], 48)}{arrow}{px(gem_speed, 36)}{px(gem_speed, 36)}</div>
      <div class="abs" style="left:24px; top:136px;">{gk.cipher(["THE [GRINDSTONE] GIVES THEM BACK", "BROKEN GEAR DROPS ITS GEMS"], deep)}</div>
      <div class="abs" style="left:440px; top:76px; display:flex; align-items:center; gap:10px;">{px(gem_haste, 52)}{gk.cipher(["[HASTE] IS ONLY FOUND"], (110, 64, 120))}</div>''')}
    """
    return gk.spread("Infused Gems", T, (22, 23), left, right, NOTES)


def render_gems_poster(out_png: Path = REPO / "build/posters/infused_gems_poster.png") -> Path:
    import guidekit as gk
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_gems_poster()
