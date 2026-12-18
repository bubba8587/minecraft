#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: the Boss Piglin (specs/posters.md "Field guides", specs/field-guide.md: opens chapter V with a
warning plaque; his name is on his bestiary card), built with guidekit.

Layers, all true to specs/boss-piglin.md, BossPiglinTuning, BossPiglinModel, ThroneDesign and the loot table:
  pictures   on his throne (ThroneDesign's blocks and cushions, BossPiglinModel's seated pose), urging and cheering
             his guards, fleeing, sat on a player's cushion square;
  numbers    35 hearts (70 health), 2-5 gold ingots, 6-15 nuggets, a gold block 1 in 5, each armour piece 1 in 2,
             the snout template 1 in 3, fights 10 s when hit seated, home after 60 s with nobody within 32, cornered
             within 2 for 1 s, a cushion square within 16;
  secrets    real ones: a snack on each armrest; he runs for a lit portal and takes everything with him, but the
             stair tunnel is too narrow (the one note asks why); one bribe from the barter table, then only slaps;
             chased, he runs off cliffs; a king with no throne claims any 2x2 of cushions and stays sat on it;
  cipher     enchanting-table text that says real things to whoever decodes it;
  links      warded, he backs off his throne (warding_piglin, home here; the Totems page draws the "?" half); a small dark
             uncarved 5-wide frame low on the left page, no tab, nothing said (a hint at the Beginning's gates).
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
import vanilla_jar  # noqa: E402

PAGES = book.pages("boss_piglin")
LINKS = {"warding_piglin": "totems", "nether_outposts": "camps"}
MOBS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
TOTEMS = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures"
PLAQUE = ("The outposts of the Nether are kept by brutes, who care nothing for gold. "
          "In the larger ones, their lord leaves the fighting to them.")

NOTES = [
    gb.Note("why won't he fit the tunnel??", 1000, 500, size=44, rotate=-2.0, dark=True,
            source='specs/boss-piglin.md "Too fat for the tunnel": no path to the lit portal fits his 1.8-wide body '
                   '(the outpost\'s 2-wide stair tunnel), so he gives up with a grunt and flees round the outpost'),
]

GOLD = "#F2C14E"
CRIMSON = "#A8322C"
THEME = gk.Theme(
    ink="#2A1A14", accent=GOLD, deep=(128, 40, 30), head=CRIMSON, head2="#9A6A14", border="#120C0A",
    card="#EADCC4", paper="#1C1214",
    wash=("radial-gradient(ellipse 55% 42% at 72% 34%, rgba(242,170,70,.16), transparent 70%),"
          " radial-gradient(ellipse 60% 50% at 20% 80%, rgba(168,50,44,.22), transparent 70%),"
          " radial-gradient(ellipse 50% 40% at 80% 85%, rgba(120,40,60,.18), transparent 70%)"),
    trim="linear-gradient(to right,#A8322C,#C8962A 50%,#A8322C)", corner="#7A2A24", dark=True)
DEEP = THEME.deep            # cipher on the parchment
BROWN = (110, 74, 20)        # second parchment colour
LIGHT = (244, 204, 120)      # cipher on the dark page
ROSE = (236, 160, 140)


def uri(im) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tile(path: str) -> str:
    """A vanilla texture's first 16x16 frame."""
    im = vanilla_jar.open_image(path)
    return uri(im.crop((0, 0, im.width, im.width)))


def sprite(src: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{src}" style="width:{w}px; {extra}" />'


def cross(size: int = 40, color: str = "#E0483E") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def crossed(src: str, w: int) -> str:
    return (f'<div style="position:relative; width:{w}px; height:{w}px;">{sprite(src, w)}'
            f'<div style="position:absolute; left:{w // 2 - 20}px; top:{w // 2 - 20}px;">{cross(40)}</div></div>')


def png(path: Path, box=None) -> str:
    from PIL import Image
    im = Image.open(path).convert("RGBA")
    return uri(im.crop(box) if box else im)


def page_tab(n: int, ink: str = "#2A1A14", bg: str = "#fff") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:#2A1A14;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def plaque(face: str) -> str:
    """The warning plaque across the top: a dark board in a gilt frame, his face on the crest, one plain sentence."""
    return f"""
    <div class="abs" style="left:64px; top:40px; width:790px; height:118px; z-index:9;">
      <div class="abs" style="left:-10px; top:6px; width:16px; height:126px; background:#3A1E1C; border:2.6px solid #120C0A;"></div>
      <div class="abs" style="right:-10px; top:6px; width:16px; height:126px; background:#3A1E1C; border:2.6px solid #120C0A;"></div>
      <div class="abs" style="left:0; top:0; right:0; bottom:0; background:#C8962A; border:2.6px solid #120C0A; border-radius:3px;"></div>
      <div class="abs" style="left:7px; top:7px; right:7px; bottom:7px; background:#2A1E22; border:2.6px solid #120C0A;
        box-shadow:inset 0 0 0 3px #4A3236; display:flex; align-items:center; justify-content:center; padding:8px 14px;">
        <div style="font-family:'Courier 10 Pitch','Liberation Mono',monospace; font-size:18px; line-height:1.45; color:#E6D6C0;
          text-align:center;">{PLAQUE}</div></div>
      <div class="abs" style="right:16px; bottom:-16px; z-index:10; padding:3px 5px; background:#E6D6C0; border-radius:4px;">{page_tab(book.page("camps"))}</div>
      <div class="abs" style="left:363px; top:-26px; width:64px; height:48px; background:#C8962A; border:2.6px solid #120C0A;
        border-radius:6px; display:flex; align-items:center; justify-content:center;">{sprite(face, 50)}</div>
    </div>"""


def build_html() -> str:
    t = THEME
    throne, urging, cheering = gk.render("boss_piglin_throne"), gk.render("boss_piglin_urging"), gk.render("boss_piglin_cheering")
    fleeing, cushions = gk.render("boss_piglin_fleeing"), gk.render("boss_piglin_cushions")
    warded = gk.render("boss_piglin_warded")
    face = png(MOBS / "entity/boss_piglin.png", (8, 8, 18, 16))
    warding = png(TOTEMS / "item/totem_of_warding.png")
    totems = book.page("totems")
    I = {k: gk.item(k) for k in ("gold_ingot", "gold_nugget", "golden_chestplate", "golden_sword", "ender_pearl", "string",
                                 "fire_charge", "snout_armor_trim_smithing_template",
                                 "golden_carrot", "cooked_porkchop")}
    clock = tile("textures/item/clock_00.png")
    portal = tile("textures/block/nether_portal.png")
    gold_block = tile("textures/block/gold_block.png")
    tw = 470
    th = int(tw * throne[1][1] / throne[1][0])

    left = f"""
    <svg class="abs" style="left:0; top:0; z-index:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <polygon points="560,0 918,0 918,160 820,600 880,600 800,820 380,820 470,600 420,600" fill="#3A1E1C"/>
      <polygon points="660,0 918,0 918,60 830,470 872,470 780,780 560,780 620,470 580,470" fill="#5E3020"/>
    </svg>
    {plaque(face)}
    {gk.blurb("BOSS PIGLIN", "Lord of a Nether outpost. Never gets up while his guards live. When they fall, he runs.", 56, 196, 400)}
    <div class="abs" style="left:60px; top:398px; width:430px; z-index:7;">
      {gk.cipher(["THE GREATER [OUTPOSTS]", "KEEP A THRONE OF GOLD", "AND A SNACK ON EACH ARM"], LIGHT)}
      <div style="display:flex; gap:8px; margin:6px 0 0 0;">{sprite(I['gold_ingot'], 30)}{sprite(I['golden_carrot'], 30)}{sprite(I['gold_nugget'], 30)}{sprite(I['cooked_porkchop'], 30)}</div>
    </div>
    <div class="abs" style="left:60px; top:596px; width:430px; z-index:7;">
      {gk.cipher(["STRIKE HIM AND THE", "PIGLINS NEAR HIM ANGER"], ROSE)}
    </div>
    <img class="abs" src="{gk.render("fr_dark_gate_nether")[0]}" style="left:72px; top:700px; width:54px; z-index:4; opacity:.95;" />

    <!-- hero: on his throne -->
    <img class="abs" src="{throne[0]}" style="left:{700 - tw // 2}px; top:{792 - th}px; width:{tw}px; z-index:6;" />

    <div class="strip" style="left:56px; top:780px; width:806px; height:62px; z-index:8;">
      {gk.heart_row(35, "#0E0F14")}
      <div style="display:flex; align-items:center; gap:8px;">{sprite(I['gold_ingot'], 34)}<span class="num">×2–5</span></div>
      <div style="display:flex; align-items:center; gap:8px;">{sprite(I['gold_nugget'], 30)}<span class="num">×6–15</span></div>
      <div style="display:flex; align-items:center; gap:8px;">{sprite(gold_block, 30)}<span class="num">1 : 5</span></div>
    </div>

    <!-- while they fight: urging and cheering; hit him and he gets up for 10 s, then sits again -->
    {gk.card(56, 870, 806, 246, "WHILE THEY FIGHT", sprite(I['golden_sword'], 22), overflow=True, body=f'''
      <img class="abs" src="{urging[0]}" style="left:14px; top:40px; width:170px;" />
      <div class="abs" style="left:190px; top:60px;">{gk.cipher(["A GUARD SEES YOU", "HE [POINTS]"], DEEP)}</div>
      <img class="abs" src="{cheering[0]}" style="left:420px; top:34px; width:150px;" />
      <div class="abs" style="left:580px; top:60px;">{gk.cipher(["A GUARD HURTS YOU", "HE [CHEERS]"], DEEP)}</div>
      <div class="abs" style="left:600px; top:160px; display:flex; align-items:center; gap:8px;">
        {sprite(I['golden_sword'], 30)}{gk.arrow(CRIMSON, 34)}<span class="num">10s</span>{gk.arrow(CRIMSON, 34)}
        <img src="{throne[0]}" style="width:44px;" /></div>
    ''')}
    """

    right = f"""
    <!-- the last guard falls: he runs for a lit portal; through it he takes everything -->
    {gk.card(56, 40, 806, 450, "THE LAST GUARD", sprite(I['golden_sword'], 22), overflow=True, body=f'''
      <div class="abs" style="left:24px; top:52px;">{gk.cipher(["WHEN THE LAST GUARD FALLS", "HE RUNS FOR A LIT [PORTAL]"], DEEP)}</div>
      <img class="abs" src="{fleeing[0]}" style="left:30px; top:112px; width:300px; z-index:6;" />
      <div class="abs" style="left:380px; top:210px;">{gk.arrow(CRIMSON, 60)}</div>
      <div class="abs" style="left:460px; top:150px; display:grid; grid-template-columns:repeat(2,64px); border:10px solid #14101C;">
        {"".join(sprite(portal, 64) for _ in range(6))}</div>
      <div class="abs" style="left:640px; top:196px; display:flex; flex-direction:column; align-items:center; gap:4px;">
        {crossed(I['gold_ingot'], 56)}</div>
      <div class="abs" style="left:24px; top:384px;">{gk.cipher(["THROUGH IT HE TAKES EVERYTHING", "CHASE HIM AND HE RUNS OFF [CLIFFS]"], BROWN)}</div>
    ''')}

    <!-- cornered: one barter roll and a squeal, ever; then slaps -->
    <div class="abs" style="left:56px; top:560px; width:806px; height:230px;">
      <div class="abs" style="left:0; top:0; background:{t.head}; border:2.6px solid {t.border}; border-radius:8px; padding:6px 14px;">{gk.head("CORNERED")}</div>
      <div class="abs" style="left:0; top:44px;">{gk.cipher(["TOO CLOSE FOR A MOMENT"], LIGHT)}</div>
      <div class="abs" style="left:0; top:92px; display:flex; align-items:center; gap:10px;">
        <span class="num" style="color:{GOLD};">1st</span>
        <div style="display:flex; gap:6px; background:#EADCC4; border:2.6px solid #120C0A; border-radius:10px; padding:6px 10px;">
          {sprite(I['ender_pearl'], 34)}{sprite(I['string'], 34)}{sprite(I['fire_charge'], 34)}<span class="num" style="color:#2A1A14;">?</span></div>
        <div style="margin-left:6px;">{gk.cipher(["ONE BRIBE NEVER TWO"], LIGHT)}</div>
      </div>
      <div class="abs" style="left:0; top:162px; display:flex; align-items:center; gap:10px;">
        <span class="num" style="color:{GOLD};">2nd+</span>{gk.arrow(CRIMSON, 70)}
        <div style="margin-left:6px;">{gk.cipher(["AFTER THAT ONLY A [SLAP]"], ROSE)}</div>
      </div>
    </div>

    <!-- warded: a Warding pulse sends him off his throne, 12 blocks from the holder, for 5 s; then he walks back and sits -->
    {gk.card(552, 522, 310, 276, "WARDED", sprite(warding, 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:12px; top:52px; display:flex; flex-direction:column; align-items:center; gap:2px;">
        {sprite(warding, 44)}{gk.arcs(40, CRIMSON)}{page_tab(totems)}</div>
      <img class="abs" src="{warded[0]}" style="left:70px; top:50px; width:232px; z-index:6;" />
      <div class="abs" style="left:14px; top:214px; display:flex; align-items:center; gap:8px;">
        <span class="num" style="font-size:22px;">12</span>{gk.cipher(["AWAY"], DEEP)}
        {sprite(clock, 28)}<span class="num" style="font-size:22px;">5s</span>{gk.arrow(CRIMSON, 36)}
        <img src="{throne[0]}" style="width:44px;" /></div>
    ''')}

    <!-- a king with no throne: any 2x2 of cushions within 16; on it he stays sat whoever comes -->
    {gk.card(56, 820, 460, 296, "THRONES", sprite(I['gold_ingot'], 22), alt=True, overflow=True, body=f'''
      <img class="abs" src="{cushions[0]}" style="left:270px; top:48px; width:176px;" />
      <div class="abs" style="left:22px; top:56px;">{gk.cipher(["A KING WITHOUT", "A THRONE TAKES", "ANY FOUR [CUSHIONS]", "SET IN A SQUARE"], DEEP)}</div>
      <div class="abs" style="left:22px; top:228px; display:flex; align-items:center; gap:10px;">
        {sprite(clock, 34)}<span class="num">60s</span>{gk.cipher(["ALONE HE GOES HOME"], BROWN)}</div>
    ''')}

    <!-- spoils -->
    {gk.card(536, 820, 326, 296, "SPOILS", sprite(I['gold_ingot'], 22), body=f'''
      <div class="abs" style="left:24px; top:62px; display:flex; align-items:center; gap:10px;">
        {sprite(I['golden_chestplate'], 46)}<span class="num">1 : 2</span></div>
      <div class="abs" style="left:24px; top:130px; display:flex; align-items:center; gap:10px;">
        {sprite(I['snout_armor_trim_smithing_template'], 46)}<span class="num">1 : 3</span></div>
      <div class="abs" style="left:24px; top:204px;">{gk.cipher(["EACH PIECE", "KEEPS ITS [TRIM]"], DEEP)}</div>
    ''')}
    """
    return gk.spread("Boss Piglin", t, PAGES, left, right, NOTES)


def render_boss_piglin_poster(out_png: Path) -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_boss_piglin_poster(REPO / "build/posters/boss_piglin_poster.png")
