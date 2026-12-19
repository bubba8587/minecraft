#!/usr/bin/env python3
# dte:A3
"""Field guide spread: After Finality (specs/field-guide.md "After Finality"; specs/totems-artifacts/echoes.md,
echo-armor.md; specs/monster-camps/haunted.md; pages from book.pages("after")).

Unlocks only after Finality: no title name, only the galaxy corner strip.
  left (Finality unlocked): the white haunted camp banner (HauntedCampRules.LAYERS) beside a sketched Beginning plan
       showing the ring and four spokes (south without a gate), an echoing camp mob card (??? hearts, crossed-out
       campfire), and the cipher line "THE BANNERS MUST COME DOWN AGAIN".
  right (first Echo slain): unnamed ghostly Echo card holding the Echo Sword, 3-panel stare->gone->behind strip,
       Unending charge bar beside a block stack that stays 64 -> 64 with the Unending glint on it, "any block, dearer
       costs more" (no charge numbers), compact Echo Gear smithing
       hint, and one note: "it wore my armor...?".
Kept out: charge numbers, the Finality Echo trigger, Sift details, and lore explanations.
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE / "model3d"))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
import vanilla_jar  # noqa: E402
from guidebook import Note  # noqa: E402
from poses_camps import DYE, _tint  # noqa: E402
import poses_beginning as pb  # noqa: E402
from tunic_front import engrave  # noqa: E402

PAGES = book.pages("after")
LINKS = {"sift_spoke": "beginning", "echo_banner": "camps"}
PROPOSED_LINKS: dict = {}
NOTES = [
    Note("it wore my armor...?", 1430, 224,
         'specs/totems-artifacts/echoes.md "What an Echo is": an Echo copies its carrier\'s armor slots',
         size=28, rotate=-5),
]

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
TA_ENV = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/environment"

T = gk.Theme(
    ink="#1E282C", accent="#2B7A8C", deep=(26, 78, 102), head="#256D7E", head2="#7A5A9A", border="#224D59",
    card="#F9FBF9", paper="#EEF4F2",
    wash=("radial-gradient(ellipse 68% 46% at 18% 18%, rgba(72,62,118,.22), transparent 72%),"
          " radial-gradient(ellipse 56% 48% at 84% 78%, rgba(120,202,216,.34), transparent 72%),"
          " radial-gradient(ellipse 46% 36% at 72% 16%, rgba(170,152,218,.24), transparent 70%)"),
    trim="linear-gradient(to right,#256D7E,#7A5A9A 50%,#256D7E)", corner="#8E9EB4")


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def sprite(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; {extra}" />'


def page_tab(n, ink: str = T.ink, bg: str = "#FFF8E6") -> str:
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def haunted_banner_uri() -> str:
    """White Beginning camp banner matching HauntedCampRules.LAYERS (white base, gray cross, gray circle, white flower)."""
    sheet = vanilla_jar.open_image("textures/entity/banner/banner_base.png").convert("RGBA")
    layers = [("base", "white"), ("straight_cross", "gray"), ("circle", "gray"), ("flower", "white")]
    for name, color in layers:
        mask = vanilla_jar.open_image(f"textures/entity/banner/{name}.png").convert("RGBA")
        sheet.alpha_composite(_tint(mask, DYE[color]))
    return _uri(sheet.crop((1, 1, 21, 41)))


def ghostly_uri(src_path: Path, glow: bool = True) -> str:
    """Matches GhostlyRendering: pale blue-white (190, 215, 255), whitened 50%, soft outer glow."""
    im = Image.open(src_path).convert("RGBA")
    bbox = im.getbbox()
    if bbox:
        im = im.crop(bbox)
    pad = 12
    canvas = Image.new("RGBA", (im.width + pad * 2, im.height + pad * 2), (0, 0, 0, 0))
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = int(0.299 * r + 0.587 * g + 0.114 * b)
            wr = int((r * 0.45 + 255 * 0.55) * 0.4 + (lum * 0.4 + 190 * 0.6) * 0.6)
            wg = int((g * 0.45 + 255 * 0.55) * 0.4 + (lum * 0.4 + 215 * 0.6) * 0.6)
            wb = int((b * 0.45 + 255 * 0.55) * 0.4 + (lum * 0.4 + 255 * 0.6) * 0.6)
            px[x, y] = (min(255, wr), min(255, wg), min(255, wb), int(a * 0.88))
    if glow:
        aura = im.getchannel("A").point(lambda v: int(v * 0.55))
        halo = Image.new("RGBA", canvas.size, (190, 225, 255, 0))
        mask = Image.new("L", canvas.size, 0)
        mask.paste(aura, (pad, pad))
        mask = mask.filter(ImageFilter.GaussianBlur(7))
        halo.putalpha(mask)
        canvas.alpha_composite(halo)
    canvas.alpha_composite(im, (pad, pad))
    return _uri(canvas)


def face_uri(entity_tex: str, box=(8, 8, 16, 16), overlay_box=None, ghostly: bool = False) -> str:
    im = vanilla_jar.open_image(f"textures/entity/{entity_tex}.png").convert("RGBA")
    face = im.crop(box).copy()
    if overlay_box:
        face.alpha_composite(im.crop(overlay_box))
    if ghostly:
        px = face.load()
        for y in range(face.height):
            for x in range(face.width):
                r, g, b, a = px[x, y]
                if a:
                    lum = int(0.299 * r + 0.587 * g + 0.114 * b)
                    px[x, y] = (min(255, int(lum * 0.4 + 190 * 0.6)),
                                min(255, int(lum * 0.4 + 215 * 0.6)),
                                min(255, int(lum * 0.4 + 255 * 0.6)),
                                int(a * 0.85))
    return _uri(face)


def galaxy_corner(width: int = 918, height: int = 190) -> str:
    """Pale galaxy strip across the top corner fading into the page — the sky itself is the title."""
    sky = Image.open(TA_ENV / "beginning_galaxy.png").convert("RGBA")
    f = sky.width // 3
    face = sky.crop((2 * f, f, 3 * f, 2 * f)).crop((0, 0, f, round(f * height / width)))
    face = face.resize((width, height), Image.NEAREST)
    grad = Image.new("L", (width, height), 0)
    d = ImageDraw.Draw(grad)
    for y in range(height):
        for x in range(width):
            fy = max(0.0, 1.0 - y / height)
            fx = max(0.0, 1.0 - max(0.0, x - width * 0.25) / (width * 0.75))
            grad.putpixel((x, y), int(235 * (fy ** 1.25) * (0.45 + 0.55 * fx)))
    face.putalpha(grad)
    return f'<img class="abs" src="{_uri(face)}" style="left:0; top:0; width:{width}px; height:{height}px; z-index:2;" />'


def mini_plan_uri() -> str:
    """Tightly cropped engraved sanctuary plan showing the ring and four spokes (south dissolving, no gate)."""
    im = Image.open(gk.RENDERS / "bg_sanctuary_top.png").convert("RGBA")
    l, t, r, b = im.getbbox()
    x0, x1, z0, z1 = pb.plan_extent()
    ppb = (r - l) / (x1 - x0 + 1)
    cx, cy = l + (0.5 - x0) * ppb, t + (0.5 - z0) * ppb
    half = 23.0 * ppb
    crop = im.crop((round(cx - half), round(cy - half), round(cx + half), round(cy + half)))
    tmp = REPO / "build/posters/renders_tunic/_after_plan_crop.png"
    crop.save(tmp)
    eng = engrave(tmp, width=280, spacing=5)
    tmp.unlink(missing_ok=True)
    return _uri(eng)


def slot(inner: str, size: int = 56, extra: str = "") -> str:
    return (f'<div style="width:{size}px; height:{size}px; background:#8B8B8B; border:3px solid #373737;'
            f' box-shadow:inset 2px 2px 0 #555, inset -2px -2px 0 #C6C6C6; display:flex; align-items:center;'
            f' justify-content:center; position:relative; {extra}">{inner}</div>')


def crossed_campfire() -> str:
    return f"""
    <div style="position:relative; width:74px; height:74px; display:flex; align-items:center; justify-content:center;">
      {sprite(gk.item("campfire"), 60)}
      <svg class="abs" style="left:0; top:0;" width="74" height="74" viewBox="0 0 74 74">
        <line x1="10" y1="10" x2="64" y2="64" stroke="#B03A44" stroke-width="7" stroke-linecap="round"/>
        <line x1="64" y1="10" x2="10" y2="64" stroke="#B03A44" stroke-width="7" stroke-linecap="round"/>
      </svg>
    </div>"""


def left_page() -> str:
    banner = haunted_banner_uri()
    plan = mini_plan_uri()
    z_face = face_uri("zombie/zombie", ghostly=True)
    s_face = face_uri("skeleton/skeleton", ghostly=True)
    card_top = gk.card(56, 128, 806, 446, "", f'<span class="num" style="color:#fff; font-size:18px;">?</span>', body=f'''
      <div class="abs" style="left:66px; top:68px; display:flex; flex-direction:column; align-items:center; gap:14px;">
        <div style="padding:12px 16px; background:#232C30; border:3px solid {T.border}; border-radius:6px; box-shadow:0 6px 0 rgba(30,40,44,.16);">
          <img class="px" src="{banner}" style="width:128px; display:block;" />
        </div>
        {page_tab(book.page("camps"))}
      </div>
      <div class="abs" style="left:256px; top:146px;">
        <svg width="150" height="120" viewBox="0 0 150 120">
          <line x1="8" y1="22" x2="142" y2="22" stroke="{T.head2}" stroke-width="2.4" stroke-dasharray="7 5"/>
          <line x1="8" y1="98" x2="142" y2="98" stroke="{T.head2}" stroke-width="2.4" stroke-dasharray="7 5"/>
          <text x="75" y="68" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="36" fill="{T.head}">=</text>
        </svg>
      </div>
      <div class="abs" style="left:434px; top:66px; display:flex; flex-direction:column; align-items:center; gap:10px;">
        <div style="width:296px; height:296px; border:3px solid {T.border}; border-radius:8px;
          background:radial-gradient(circle at 50% 50%, #F7FAF9 32%, #D4E4E8 88%); display:flex; align-items:center; justify-content:center; position:relative;">
          <img src="{plan}" style="width:276px;" />
          <svg class="abs" style="left:0; top:0;" width="296" height="296" viewBox="0 0 296 296">
            <circle cx="148" cy="148" r="76" fill="none" stroke="{T.head2}" stroke-width="2.2" stroke-dasharray="8 6" opacity=".8"/>
            <line x1="148" y1="224" x2="148" y2="274" stroke="#B03A44" stroke-width="3" stroke-dasharray="6 5"/>
          </svg>
          <span class="abs" style="left:162px; top:236px; font:900 18px Liberation Sans; color:#B03A44;">?</span>
        </div>
        {page_tab(book.page("beginning"))}
      </div>''')

    card_mob = gk.card(56, 610, 806, 310, "???", f'<img class="px" src="{ta("totem_of_unending")}" style="width:22px;" />', alt=True, body=f'''
      <div class="abs" style="left:36px; top:72px; width:280px; height:196px; background:#232C30; border:3px solid #7A5A9A; border-radius:8px;
        display:flex; align-items:center; justify-content:space-evenly;">
        <img class="px" src="{z_face}" style="width:88px; filter:drop-shadow(0 0 12px #C8EAFF);" />
        <img class="px" src="{s_face}" style="width:88px; filter:drop-shadow(0 0 12px #C8EAFF);" />
      </div>
      <div class="abs" style="left:358px; top:84px; display:flex; flex-direction:column; gap:26px;">
        <div style="display:flex; align-items:center; gap:14px;">
          <svg width="34" height="32" viewBox="0 0 16 16"><path d="M8,14 L2,8 A3.6,3.6 0 0,1 8,4.6 A3.6,3.6 0 0,1 14,8 Z" fill="#C94A5A" stroke="#222" stroke-width="1.2"/></svg>
          <span style="font:900 32px Liberation Sans; letter-spacing:4px; color:{T.ink};">???</span>
        </div>
        <div style="display:flex; align-items:center; gap:18px;">
          {crossed_campfire()}
          {gk.arrow(T.head2, 48)}
          <img class="px" src="{banner}" style="width:36px; filter:drop-shadow(0 0 6px #9AD8E8);" />
        </div>
      </div>''')

    cipher_bar = f"""
    <div class="abs" style="left:56px; top:960px; width:806px; padding:18px 26px; background:{T.card}; border:3px solid {T.border};
      border-radius:8px; box-shadow:4px 5px 0 rgba(30,40,44,.14); display:flex; align-items:center; gap:20px; z-index:6; box-sizing:border-box;">
      <img class="px" src="{banner}" style="width:34px; flex:0 0 auto;" />
      <div style="flex:1;">{gk.cipher(["THE BANNERS MUST", "COME DOWN AGAIN"], T.deep, scale=4)}</div>
    </div>"""
    return f"{galaxy_corner()}{card_top}{card_mob}{cipher_bar}"


def stare_panel(x: float, y: float, step_n: int, player_face: str, echo_src: str) -> str:
    """One panel of the stare -> gone -> behind you strip."""
    w, h = 232, 180
    if step_n == 1:
        body = f"""
        <img class="px abs" src="{player_face}" style="left:28px; top:72px; width:44px; z-index:5;" />
        <svg class="abs" style="left:0; top:0; z-index:4;" width="{w}" height="{h}">
          <line x1="76" y1="90" x2="150" y2="90" stroke="#A8ECFF" stroke-width="3" stroke-dasharray="6 4"/>
          <polygon points="156,90 144,82 144,98" fill="#A8ECFF"/>
          <circle cx="96" cy="52" r="14" fill="none" stroke="#E6DAF6" stroke-width="2.5"/>
          <circle cx="96" cy="52" r="5" fill="#E6DAF6"/>
        </svg>
        <img class="abs" src="{echo_src}" style="left:156px; top:26px; height:128px; width:auto; opacity:.92; z-index:5;" />"""
    elif step_n == 2:
        body = f"""
        <img class="px abs" src="{player_face}" style="left:28px; top:72px; width:44px; z-index:5;" />
        <svg class="abs" style="left:0; top:0; z-index:4;" width="{w}" height="{h}">
          <rect x="150" y="48" width="52" height="92" rx="8" fill="none" stroke="#C9B6E4" stroke-width="2.5" stroke-dasharray="6 5"/>
          <circle cx="176" cy="86" r="16" fill="#EAF6FF" opacity=".35"/>
          <circle cx="162" cy="70" r="8" fill="#EAF6FF" opacity=".45"/>
          <circle cx="192" cy="108" r="10" fill="#EAF6FF" opacity=".4"/>
        </svg>"""
    else:
        body = f"""
        <img class="abs" src="{echo_src}" style="left:26px; top:24px; height:132px; width:auto; z-index:5;" />
        <svg class="abs" style="left:0; top:0; z-index:4;" width="{w}" height="{h}">
          <path d="M98,92 Q122,74 140,92" fill="none" stroke="#FF8A9A" stroke-width="3.5" stroke-linecap="round"/>
          <polygon points="146,96 132,96 138,83" fill="#FF8A9A"/>
          <path d="M84,64 A20,20 0 0,1 96,44" fill="none" stroke="#A8ECFF" stroke-width="2.2" opacity=".8"/>
          <path d="M76,58 A28,28 0 0,1 92,34" fill="none" stroke="#A8ECFF" stroke-width="2" opacity=".55"/>
        </svg>
        <img class="px abs" src="{player_face}" style="left:150px; top:72px; width:44px; z-index:5;" />"""
    return (f'<div class="abs" style="left:{x}px; top:{y}px; width:{w}px; height:{h}px; background:#232C30;'
            f' border:2.6px solid #7A5A9A; border-radius:8px;">'
            f'<span class="abs" style="left:8px; top:6px; width:24px; height:24px; border-radius:50%; background:#7A5A9A;'
            f' color:#fff; font:900 14px Liberation Sans; display:flex; align-items:center; justify-content:center;">{step_n}</span>{body}</div>')


def right_page() -> str:
    echo_path = gk.RENDERS / "fr_echo.png"
    echo_ghost = ghostly_uri(echo_path)
    p_face = face_uri("player/wide/steve", overlay_box=(40, 8, 48, 16))
    brick = _uri(vanilla_jar.open_image("textures/block/stone_bricks.png").convert("RGBA"))

    # Unnamed Echo bestiary card (dark slate with purple trim matching p.49)
    hero_card = gk.card(56, 128, 806, 326, "???", sprite(ta("echo_sword"), 24), alt=True, body=f'''
      <div class="abs" style="left:22px; top:56px; width:416px; height:246px; background:#232C30; border:3px solid #7A5A9A; border-radius:8px;">
        <img class="abs" src="{echo_ghost}" style="left:36px; top:11px; height:220px; width:auto; z-index:5;" />
        <div class="abs" style="left:208px; top:38px; display:flex; flex-direction:column; gap:18px; align-items:flex-start;">
          <div style="display:flex; align-items:center; gap:12px;">
            {sprite(ta("echo_sword"), 62, "filter:drop-shadow(0 0 8px #A8ECFF);")}
            <span style="font:900 22px Liberation Sans; color:#A8ECFF;">×3</span>
          </div>
          <div style="display:flex; align-items:center; gap:10px; color:#E6DAF6; font:900 20px Liberation Sans;">
            {sprite(gk.item("echo_shard"), 34)}<span>1–2</span>
          </div>
          <div style="display:flex; align-items:center; gap:8px; color:#C9B6E4; font:900 18px Liberation Sans;">
            {sprite(gk.item("iron_sword"), 28, "opacity:.65;")}<span>⅓</span>
          </div>
        </div>
      </div>
      <div class="abs" style="left:462px; top:66px; width:316px; height:228px; display:flex; flex-direction:column; justify-content:flex-end; gap:14px;">
        <div style="display:flex; align-items:center; gap:12px;">
          <div style="position:relative; width:40px; height:40px; display:flex; align-items:center; justify-content:center; flex:0 0 auto;">
            {sprite(ta("totem_of_warding"), 34, "opacity:.65;")}
            <svg class="abs" style="left:0; top:0;" width="40" height="40" viewBox="0 0 40 40">
              <line x1="6" y1="6" x2="34" y2="34" stroke="#B03A44" stroke-width="4" stroke-linecap="round"/>
            </svg>
          </div>
          <div>{gk.cipher(["NO WARD", "HOLDS IT"], T.deep, scale=3)}</div>
        </div>
      </div>''')

    # 3-panel stare -> gone -> behind you strip
    strip = f"""
    <div class="abs" style="left:56px; top:486px; width:806px; height:232px; background:{T.card}; border:3px solid {T.border};
      border-radius:10px; box-shadow:4px 6px 0 rgba(30,40,44,.14); z-index:4;">
      {stare_panel(22, 26, 1, p_face, echo_ghost)}
      <div class="abs" style="left:258px; top:100px;">{gk.arrow(T.head2, 28)}</div>
      {stare_panel(287, 26, 2, p_face, echo_ghost)}
      <div class="abs" style="left:523px; top:100px;">{gk.arrow(T.head2, 28)}</div>
      {stare_panel(552, 26, 3, p_face, echo_ghost)}
    </div>"""

    # Bottom left: Unending charge bar (no numbers!) -> placed block stack stays 64 -> 64
    charge_slot = slot(
        f'{sprite(ta("totem_of_unending"), 48)}'
        '<div class="abs" style="left:6px; bottom:5px; width:50px; height:6px; background:#000;">'
        '<div style="width:36px; height:3px; background:#A8ECFF;"></div></div>',
        size=64)
    block_before = slot(f'{sprite(brick, 44)}<span class="abs" style="right:3px; bottom:1px; font:900 16px Liberation Sans; color:#fff; text-shadow:1px 1px 0 #222;">64</span>', size=64)
    glints = "".join(f'<svg class="abs" style="left:{x}px; top:{y}px;" width="{r * 2}" height="{r * 2}" viewBox="0 0 20 20">'
                     f'<path d="M10,0 L12,8 L20,10 L12,12 L10,20 L8,12 L0,10 L8,8 Z" fill="#CFF6FF" stroke="#5AA8BC" stroke-width="1"/></svg>'
                     for x, y, r in ((-10, -12, 9), (50, -8, 7), (56, 40, 8), (-12, 44, 6)))
    block_after = slot(f'{glints}{sprite(brick, 44)}<span class="abs" style="right:3px; bottom:1px; font:900 16px Liberation Sans; color:#fff; text-shadow:1px 1px 0 #222;">64</span>', size=64)
    charge_card = gk.card(56, 754, 344, 326, "", sprite(ta("totem_of_unending"), 22), body=f'''
      <div class="abs" style="left:28px; top:86px; display:flex; align-items:center; gap:14px;">
        <img class="abs" src="{echo_ghost}" style="left:0; top:-14px; height:92px; width:auto;" />
        <div style="width:46px;"></div>
        {gk.arrow(T.accent, 34)}
        {charge_slot}
      </div>
      <div class="abs" style="left:28px; top:188px; display:flex; align-items:center; gap:12px;">
        {block_before}
        {gk.arrow(T.head2, 36)}
        {block_after}
      </div>
      <div class="abs" style="left:26px; top:258px;">{gk.cipher(["ANY BLOCK", "DEARER COSTS MORE"], T.deep)}</div>''')

    # Bottom right: compact Echo Gear smithing hint (no prose)
    plus = f'<span style="font:900 22px Liberation Sans; color:{T.ink};">+</span>'
    sm_sword = (f'<div style="display:flex; align-items:center; gap:6px;">'
                f'{slot(sprite(ta("echo_upgrade_smithing_template"), 36), 46)}{plus}'
                f'{slot(sprite(gk.item("diamond_sword"), 36), 46)}{plus}'
                f'{slot(sprite(gk.item("echo_shard"), 34), 46)}'
                f'{gk.arrow(T.accent, 26)}'
                f'{slot(sprite(ta("echo_sword"), 38), 48)}</div>')
    sm_armor = (f'<div style="display:flex; align-items:center; gap:6px;">'
                f'{slot(sprite(ta("echo_upgrade_smithing_template"), 36), 46)}{plus}'
                f'{slot(sprite(gk.item("diamond_chestplate"), 36), 46)}{plus}'
                f'{slot(sprite(gk.item("echo_shard"), 34), 46)}'
                f'{gk.arrow(T.accent, 26)}'
                f'{slot(sprite(ta("echo_chestplate"), 38), 48)}</div>')
    gear_row = (f'<div style="display:flex; align-items:center; justify-content:center; gap:14px;">'
                f'{sprite(ta("echo_helmet"), 36)}{sprite(ta("echo_chestplate"), 36)}'
                f'{sprite(ta("echo_leggings"), 36)}{sprite(ta("echo_boots"), 36)}</div>')
    smith_card = gk.card(422, 754, 440, 326, "", sprite(ta("echo_upgrade_smithing_template"), 22), alt=True, body=f'''
      <div class="abs" style="left:22px; top:74px; display:flex; flex-direction:column; gap:18px;">
        {sm_sword}
        {sm_armor}
      </div>
      <div class="abs" style="left:22px; right:22px; top:216px; border-top:2px dashed {T.border}; padding-top:16px;
        display:flex; flex-direction:column; align-items:center; gap:10px;">
        {gear_row}
        <div style="display:flex; align-items:center; gap:10px;">
          {gk.arrow(T.head2, 26)}{gk.arrow("#2B7A8C", 26)}
        </div>
      </div>''')
    return f"{galaxy_corner()}{hero_card}{strip}{charge_card}{smith_card}"


def build_html() -> str:
    return gk.spread("After Finality", T, PAGES, left_page(), right_page(), NOTES)


def render_after_poster(out_png: Path = REPO / "build/posters/after_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_after_poster()
