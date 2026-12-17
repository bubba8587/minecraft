#!/usr/bin/env python3
# dte:A3
"""Field guide spread: the Sleeping Dead (specs/posters.md "Field guides"; its place in the book: specs/field-guide.md,
pages from book.pages("undead")), built with guidekit. Opens with a splash and a scroll label, as TUNIC's p.31.

Layers, all true to specs/undead/ and UndeadTuning (no page leans on the other: each stands alone):
  pictures   sleepers as the mod draws them (model3d/poses_undead.py: SleeperPoses on the vanilla meshes): a crypt
             hall of niches two deep, the dead lying feet to the aisle, one sat against the far wall;
  numbers    the noise table (step 40, sprint x2, hit 72.5, eat 75, chest 80, break 85, place 87.5, blast 1000),
             stir 50 / wake 100, draining 10 a second, the falloff to 12, walls x0.3, wool and sneaking silent; one
             waking wakes the nearest 4; light 12+ x0.7; a bell 250 falling to 0 at 32 (wakes within ~19, stirs to
             ~25); a lit fire keeps the idle 6 away; back to sleep within 16 where light is 7 or less; robbing 1 in 10
             for a weapon, 3 in 10 for armour; woken: 20 hearts, fist streaks 0/1/3/6, Smite 1 % a level, arrows x0.25
             on skeletons, x2 to a zombie's head; husks blind for 2 s within 4, ice cracks 1.5 s ahead, a Frostbite's
             hit freezes 3 s, a wreck's below-deck spots hold a drowned 12 % of the time;
  secrets    real ones, shown and ciphered: Silk Touch lifts a whole sleeper; survivors lie down again at dawn;
             a bell reaches the dead; why only four wake (the one note);
  links      halves only (LINKS): the sitting guard of the named vaults, a Warding pulse and statue calming sleepers,
             the Grave Talisman's glow near them, a Silence gem dropping some steps,
             the resting dead by a summit flagpole (Wander).
"""
from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

from PIL import Image, ImageEnhance

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidebook as gb  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
import vanilla_jar  # noqa: E402
from tunic_gems import _tint_gem_uri  # noqa: E402
from tunic_wander import wall_post  # noqa: E402

LINKS = {
    "camp_fire_ward": "camps",
    "crypt_sleepers": "graveyards",
    "vault_guard": "relic_vaults",
    "warding_sleepers": "totems",
    "talisman_glow": "totems",
    "silence_gem": "gems",
    "flagpole_dead": "wander",
}

NOTES = [
    gb.Note("why only four?", 1530, 560, size=34, rotate=-5.0,
            source='specs/undead/hearing-and-waking.md "Chain waking": at most 4 wake per awaken event, nearest first '
                   '(UndeadTuning.AWAKEN_CAP)'),
]

T = gk.Theme(
    ink="#1E2622", accent="#C8902E", deep=(38, 74, 62), head="#3D5A4E", head2="#7A5228", border="#24332D",
    card="#F8F6EE", paper="#ECE9DE",
    wash=("radial-gradient(ellipse 60% 45% at 26% 24%, rgba(170,196,180,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 76% 76%, rgba(196,206,226,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 70% 12%, rgba(232,206,150,.35), transparent 70%)"),
    trim="linear-gradient(to right,#2F4A40,#C8902E 50%,#2F4A40)", corner="#8FA39A")
DEEP = T.deep
BROWN = (110, 74, 30)
PALE = (226, 214, 180)
RED = "#B0302C"
TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"


def _uri(im: Image.Image) -> str:
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def tile(path: str) -> str:
    """A vanilla texture's first 16x16 frame."""
    im = vanilla_jar.open_image(f"textures/{path}.png").convert("RGBA")
    return _uri(im.crop((0, 0, im.width, im.width)))


def px(src: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{src}" style="width:{w}px; {extra}" />'


def num(text: str, color: str = T.ink, size: int = 26) -> str:
    return f'<span class="num" style="color:{color}; font-size:{size}px;">{text}</span>'


def kw(text: str, size: int = 15, color: str = T.ink) -> str:
    return f'<span class="kw" style="font-size:{size}px; color:{color};">{text}</span>'


def page_tab_late(subject: str) -> str:
    """A tab to the spread's right page."""
    return page_tab(subject).replace(f">{book.page(subject)}<", f">{book.pages(subject)[1]}<", 1)


def page_tab(subject: str) -> str:
    """The manual's cross-reference: a little page with its number (from the book) and a pointer."""
    n = book.page(subject)
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{T.ink};">'
            f'<span style="border:2px solid {T.ink}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{T.ink}"/></svg></span>')


def fog(w: float, h: float, direction: str = "to right", paper: str = T.paper) -> str:
    """Stipple fading a picture out, as the manual's unexplored corners."""
    return (f'<div class="abs" style="left:0; top:0; width:{w}px; height:{h}px;'
            f' background-image:radial-gradient(circle, {paper} 58%, transparent 62%); background-size:7px 7px;'
            f' -webkit-mask-image:linear-gradient({direction}, transparent 0%, transparent 35%, rgba(0,0,0,.8) 70%, #000 92%);"></div>'
            f'<div class="abs" style="left:0; top:0; width:{w}px; height:{h}px;'
            f' background:linear-gradient({direction}, transparent 50%, {paper}dd 100%);"></div>')


def guard_crop() -> str:
    """The sitting guard as the vault page's screenshot shows it (assets/relic_vault_real.png, the same lift)."""
    im = Image.open(HERE / "assets/relic_vault_real.png").convert("RGB").crop((392, 340, 612, 540))
    im = im.point([int(30 + ((i / 255) ** 0.72) * 222) for i in range(256)] * 3)
    return _uri(ImageEnhance.Color(im).enhance(1.12))


def scroll_label(text: str, left: float, top: float, width: int = 380) -> str:
    """A small ribbon set off-centre on a picture (TUNIC's "Fortress of the Eastern Vault")."""
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    h = 64
    return (f"<style>@font-face {{ font-family:'Oranienbaum'; src:url(data:font/ttf;base64,{data}) format('truetype'); }}</style>"
            f'<div class="abs" style="left:{left}px; top:{top}px; z-index:12;"><svg width="{width + 40}" height="{h + 30}">'
            f'<path d="M8,22 L34,22 L34,{h + 18} L8,{h + 18} L20,{h / 2 + 20} Z" fill="#6E4A22" stroke="#1A1410" stroke-width="2.4"/>'
            f'<path d="M{width + 32},22 L{width + 6},22 L{width + 6},{h + 18} L{width + 32},{h + 18} L{width + 20},{h / 2 + 20} Z"'
            f' fill="#6E4A22" stroke="#1A1410" stroke-width="2.4"/>'
            f'<rect x="22" y="10" width="{width - 4}" height="{h}" rx="3" fill="#E9D6A6" stroke="#1A1410" stroke-width="2.6"/>'
            f'<rect x="30" y="17" width="{width - 20}" height="{h - 14}" rx="2" fill="none" stroke="#9A7440" stroke-width="1.4"/>'
            f'<text x="{width / 2 + 20}" y="{h / 2 + 22}" text-anchor="middle" font-family="Oranienbaum, serif" font-size="38"'
            f' letter-spacing="1" fill="#2A1E14">{text}</text></svg></div>')


def crossed(icon: str, cross: bool) -> str:
    """An icon, struck through when it never reaches the sleeper."""
    mark = ('<svg style="position:absolute; left:-2px; top:-2px;" width="28" height="28" viewBox="0 0 28 28"><path d="M4,4 L24,24'
            f' M24,4 L4,24" stroke="{RED}" stroke-width="4" stroke-linecap="round"/></svg>') if cross else ""
    return f'<span style="position:relative; display:inline-block;">{icon}{mark}</span>'


def meter(h: int = 220, empty: bool = False) -> str:
    """The disturbance meter: 0 to 100, stirring at 50, waking at 100."""
    w = 46
    y = lambda v: 10 + h - v / 100 * h  # noqa: E731
    fill = "#E4E0D2" if empty else "url(#fill)"
    return (f'<svg width="{w + 120}" height="{h + 30}" style="overflow:visible">'
            f'<defs><linearGradient id="fill" x1="0" y1="1" x2="0" y2="0"><stop offset="0" stop-color="#5E8A72"/>'
            f'<stop offset=".5" stop-color="{T.accent}"/><stop offset="1" stop-color="{RED}"/></linearGradient></defs>'
            f'<rect x="2" y="10" width="{w}" height="{h}" rx="6" fill="{fill}" stroke="{T.ink}" stroke-width="3"/>'
            f'<line x1="2" y1="{y(50)}" x2="{w + 14}" y2="{y(50)}" stroke="{T.ink}" stroke-width="3"/>'
            f'<line x1="2" y1="{y(100)}" x2="{w + 14}" y2="{y(100)}" stroke="{T.ink}" stroke-width="3"/>'
            f'<text x="{w + 18}" y="{y(100) + 9}" font-family="Liberation Sans" font-weight="900" font-size="26" fill="{RED}">100</text>'
            f'<text x="{w + 18}" y="{y(50) + 9}" font-family="Liberation Sans" font-weight="900" font-size="26" fill="{T.accent}">50</text>'
            f'<text x="{w + 18}" y="{y(0) + 4}" font-family="Liberation Sans" font-weight="900" font-size="22" fill="{T.ink}">0</text>'
            '</svg>')


def falloff() -> str:
    """How far a noise carries: full within 2, then ((12 - d) / 10)^2, silent at 12."""
    bars = []
    bw, H = 28, 62
    for i, d in enumerate(range(1, 13)):
        f = 1.0 if d <= 2 else ((12 - d) / 10) ** 2
        x = 6 + i * (bw + 6)
        bh = max(2.0, f * H)
        bars.append(f'<rect x="{x}" y="{8 + H - bh:.1f}" width="{bw}" height="{bh:.1f}" fill="{T.head if d > 2 else T.accent}"'
                    f' stroke="{T.ink}" stroke-width="2"/>')
        if d in (2, 4, 6, 8, 10, 12):
            bars.append(f'<text x="{x + bw / 2}" y="{H + 30}" text-anchor="middle" font-family="Liberation Sans" font-weight="900"'
                        f' font-size="17" fill="{T.ink}">{d}</text>')
    w = 6 + 12 * (bw + 6)
    return (f'<svg width="{w}" height="{H + 36}"><line x1="2" y1="{H + 9}" x2="{w}" y2="{H + 9}" stroke="{T.ink}" stroke-width="2.4"/>'
            + "".join(bars) + "</svg>")


def bell_reach() -> str:
    """A ring: 250 at the bell, falling to nothing at 32 blocks: wakes within ~19, stirs to ~25."""
    k = 8.4
    seg = lambda a, b, c: f'<rect x="{a * k + 1}" y="4" width="{(b - a) * k}" height="20" fill="{c}" stroke="{T.ink}" stroke-width="2"/>'  # noqa: E731
    lab = lambda d: (f'<text x="{d * k}" y="44" text-anchor="middle" font-family="Liberation Sans" font-weight="900"'  # noqa: E731
                     f' font-size="16" fill="{T.ink}">{d}</text>')
    return (f'<svg width="{32 * k + 14}" height="48">{seg(0, 19.2, RED)}{seg(19.2, 25.6, T.accent)}{seg(25.6, 32, "#D8D4C4")}'
            f'{lab(19)}{lab(25)}{lab(32)}</svg>')


def splash() -> str:
    """The crypt hall, full bleed and candle-dark, the cipher laid on it pale."""
    uri, _ = gk.render("undead_splash")
    glow = lambda x, y, r: (f'radial-gradient(circle {r}px at {x}px {y}px, rgba(255,186,90,.6), rgba(255,150,60,.2) 45%,'  # noqa: E731
                            f' transparent 100%)')
    return (f'<div class="abs" style="left:0; top:0; width:918px; height:800px; overflow:hidden; background:#0C0F0E; z-index:2;">'
            f'<img src="{uri}" style="position:absolute; left:-30px; top:-110px; width:978px; filter:brightness(.78) contrast(1.15)'
            f' saturate(.8) sepia(.15);" />'
            f'<div class="abs" style="left:0; top:0; width:918px; height:800px; mix-blend-mode:screen;'
            f' background:{glow(440, 460, 150)}, {glow(200, 300, 100)}, {glow(640, 440, 110)}, {glow(800, 560, 90)};"></div>'
            f'<div class="abs" style="left:0; top:0; width:918px; height:800px;'
            f' background:radial-gradient(ellipse 72% 64% at 58% 56%, transparent 45%, rgba(6,8,8,.78) 100%),'
            f' linear-gradient(to bottom, rgba(6,8,8,.7), transparent 22%);"></div></div>')


def summit_dead() -> str:
    """The resting dead beside a summit flagpole's foot, as Wander's summit card draws it (block 38 px, the skeleton
    2.4 blocks wide), here in full: one who never wakes."""
    S = 38
    grass, cob = tile("block/grass_block_side"), tile("block/cobblestone")
    skel = gk.render("undead_lying_skeleton")
    sw = int(2.4 * S)
    out = [f'<div style="position:relative; width:{5 * S}px; height:{3 * S}px;">']
    for x in range(5):
        out.append(f'<img class="px" src="{grass}" style="position:absolute; left:{x * S}px; top:{2 * S}px; width:{S}px; height:{S}px;" />')
    for y in (0, 1):
        out.append(wall_post(cob, 3 * S, y * S, S))
    out.append(f'<img src="{skel[0]}" style="position:absolute; left:{0.1 * S}px; top:{2 * S - sw * skel[1][1] / skel[1][0] + 20:.0f}px; width:{sw}px;" />')
    out.append("</div>")
    return "".join(out)


def build_html() -> str:
    deep, ink = DEEP, T.ink
    woken = gk.render("undead_woken_zombie")
    sit = gk.render("undead_sitting_zombie")
    lying_sk = gk.render("undead_lying_skeleton")
    husk, stray, frost, drowned = (gk.render(n) for n in ("undead_lying_husk", "undead_lying_stray", "undead_lying_frostbite",
                                                         "undead_sitting_drowned"))
    warding = gk.render("tr_statue_warding")
    I = {k: gk.item(k) for k in ("leather_boots", "iron_pickaxe", "iron_sword", "bread", "bell", "campfire", "clock_00",
                                 "iron_chestplate", "enchanted_book", "arrow", "bone", "rotten_flesh", "snowball")}
    B = {k: tile(f"block/{k}") for k in ("cobblestone", "tnt_side", "stone", "white_wool", "torch", "sand", "ice",
                                         "packed_ice", "oak_planks")}
    chest = gk.block("chest")[0]
    talisman = [gk.b64(TA_TEX / f"grave_talisman{s}.png") for s in ("", "_glow_1", "_glow_2", "_glow_3")]
    silence = _tint_gem_uri("gem", (40, 96, 112))
    arcs = gk.arcs(54, T.accent)

    def chip(icon: str, value: str, extra: str = "") -> str:
        return f'<div style="display:flex; align-items:center; gap:10px; height:44px;">{icon}{extra}{num(value, size=24)}</div>'

    stats = (f'<div class="strip" style="left:56px; top:756px; width:806px; height:62px; z-index:9;">'
             f'{gk.heart_row(20, ink)}'
             f'<div style="display:flex; align-items:center; gap:6px;">{px(I["iron_chestplate"], 30)}{num("0·1·3·6", size=22)}</div>'
             f'<div style="display:flex; align-items:center; gap:6px;">{px(I["enchanted_book"], 30)}{num("1%", size=22)}</div>'
             f'<div style="display:flex; align-items:center; gap:6px;">{px(I["arrow"], 30)}{num("×¼", size=22)}'
             f'<span style="width:6px"></span>{num("×2", size=22)}</div></div>')

    left = f"""
    {splash()}
    <div class="abs" style="left:40px; top:44px; width:440px; z-index:10;">
      {gk.cipher(["UNDER THE OLD YARDS", "THE DEAD LIE AS [BLOCKS]", "NOISE WAKES THEM", "AND NEVER DICE"], PALE)}
    </div>
    {scroll_label("The Sleeping Dead", 470, 36, 370)}
    <div class="abs" style="left:782px; top:132px; z-index:9; padding:3px 5px; background:#E9E2CC; border-radius:4px;">{page_tab_late("graveyards")}</div>
    <div class="abs" style="left:40px; top:540px; width:250px; height:170px; z-index:10; border:2.6px solid #0A0C0B; border-radius:4px;
      overflow:hidden; background:#0C0F0E;">
      <img src="{guard_crop()}" style="position:absolute; left:0; top:-10px; width:250px; filter:brightness(.85);" />
      {fog(250, 170, "to right", "#0C0F0E")}
      <div class="abs" style="left:184px; top:40px; font:900 70px Liberation Serif; color:#E9D6A6;">?</div>
    </div>
    <div class="abs" style="left:50px; top:684px; z-index:11;">{page_tab("relic_vaults")}</div>
    {stats}
    {gk.blurb("SLEEPING ZOMBIE", "Lies down where nobody walks. Hears every footstep.", 470, 160, 360)}
    {gk.card(462, 840, 400, 292, "TAKE", px(I["iron_sword"], 22), body=f'''
      <div class="abs" style="left:16px; top:54px; display:flex; align-items:center; gap:8px;">
        {gk.mouse(T)}{px(I["iron_sword"], 34)}{num("1:10", size=21)}<span style="width:8px"></span>{px(I["iron_chestplate"], 34)}{num("3:10", size=21)}</div>
      <div class="abs" style="left:16px; top:100px;">{gk.cipher(["AN EMPTY HAND TAKES ONE THING", "A BAD ROLL WAKES IT ANGRY"], deep)}</div>
      <div class="abs" style="left:16px; top:186px; display:flex; align-items:center; gap:10px;">
        {px(I["iron_pickaxe"], 34)}{gk.arrow(T.accent, 30)}{px(I["bone"], 30)}{px(I["rotten_flesh"], 30)}</div>
      <div class="abs" style="left:16px; top:232px; display:flex; align-items:center; gap:10px;">
        {px(I["iron_pickaxe"], 34, "filter:drop-shadow(0 0 3px #B86CFF) drop-shadow(0 0 2px #B86CFF);")}{gk.arrow(T.accent, 30)}
        <img src="{sit[0]}" style="width:34px;" />{gk.cipher(["[SILK TOUCH] ?"], deep)}</div>''')}

    {gk.card(56, 840, 390, 292, "IT GLOWS", px(talisman[3], 22), alt=True, body=f'''
      <div class="abs" style="left:18px; top:52px;">{gk.cipher(["A [TALISMAN] KNOWS", "WHERE THE DEAD LIE", "BRIGHTER THE NEARER"], deep)}</div>
      <div class="abs" style="left:14px; top:160px; display:flex; align-items:flex-end; gap:14px;">
        {"".join(f'<div style="display:flex; flex-direction:column; align-items:center; gap:4px;">{px(talisman[i], 54, "filter:drop-shadow(0 0 %dpx #FFE08A);" % (3 * i))}{num(d, size=20)}</div>' for i, d in ((0, "—"), (1, "40"), (2, "24"), (3, "12")))}
        <img src="{lying_sk[0]}" style="width:66px; margin-bottom:26px;" /></div>
      <div class="abs" style="left:310px; top:56px;">{page_tab("totems")}</div>''')}
    """

    right = f"""
    {gk.card(56, 40, 806, 420, "NOISE", px(I["leather_boots"], 22), body=f'''
      <div class="abs" style="left:22px; top:52px;">{gk.cipher(["EVERY SOUND FILLS ITS [METER]", "NEAR AND LOUD FILLS IT FAST"], deep)}</div>
      <div class="abs" style="left:24px; top:124px; display:grid; grid-template-columns:repeat(2, 236px); column-gap:12px;">
        {chip(px(I["leather_boots"], 36), "40")}
        {chip(px(I["leather_boots"], 36), "80", f'<span class="num" style="font-size:18px; color:{T.accent};">×2</span>')}
        {chip(px(I["iron_sword"], 36), "72.5")}
        {chip(px(I["bread"], 36), "75")}
        {chip(f'<img src="{chest}" style="width:38px;" />', "80")}
        {chip(px(I["iron_pickaxe"], 36), "85")}
        {chip(px(B["cobblestone"], 34), "87.5")}
        {chip(px(B["tnt_side"], 34), "1000")}
      </div>
      <div class="abs" style="left:530px; top:52px;">{meter(200)}</div>
      <div class="abs" style="left:612px; top:92px;">{arcs}</div>
      <div class="abs" style="left:640px; top:60px;">{gk.cipher(["[WAKES]"], (176, 48, 44))}</div>
      <div class="abs" style="left:666px; top:142px;">{gk.cipher(["[STIRS]"], (150, 100, 30))}</div>
      <div class="abs" style="left:654px; top:218px; display:flex; align-items:center; gap:6px;">{px(I["clock_00"], 26)}{num("−10/s", size=20)}</div>
      <div class="abs" style="left:22px; top:322px;">{falloff()}</div>
      <div class="abs" style="left:450px; top:296px; display:flex; align-items:center; gap:9px;">
        {px(B["stone"], 30)}{num("×0.3", size=20)}<span style="width:4px"></span>{px(B["white_wool"], 30)}{num("×0", size=20)}
        <span style="width:4px"></span><span style="font:700 15px Liberation Sans; border:2px solid {ink}; border-radius:5px; padding:1px 6px; background:#fff;">⇧</span>{px(I["leather_boots"], 26)}{num("0", size=20)}</div>
      <div class="abs" style="left:450px; top:346px; display:flex; align-items:center; gap:8px;">
        {px(silence, 32)}{"".join(crossed(px(I["leather_boots"], 24), i % 2 == 1) for i in range(4))}{gk.arrow(T.accent, 28)}
        <svg width="26" height="44"><rect x="2" y="2" width="20" height="40" rx="4" fill="#E4E0D2" stroke="{ink}" stroke-width="2.4"/>
        <rect x="3.2" y="24" width="17.6" height="16.8" rx="3" fill="#5E8A72"/></svg>
        {page_tab("gems")}</div>''')}

    <div class="abs" style="left:56px; top:482px; width:806px; height:180px;">
      <div class="abs" style="left:0; top:0; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px;">{gk.head("ONE WAKES OTHERS")}</div>
      <img class="abs" src="{woken[0]}" style="left:10px; top:46px; width:66px; z-index:6;" />
      <div class="abs" style="left:92px; top:80px;">{arcs}</div>
      <div class="abs" style="left:160px; top:78px; display:flex; align-items:center; gap:6px;">
        {"".join(f'<img src="{lying_sk[0]}" style="width:92px;" />' for _ in range(4))}
        <img src="{lying_sk[0]}" style="width:92px; opacity:.28;" /></div>
      {"".join(f'<div class="abs" style="left:{194 + 98 * i}px; top:56px;">{num(str(i + 1), T.accent, 22)}</div>' for i in range(4))}
      <div class="abs" style="left:300px; top:4px;">{gk.cipher(["A WAKING WAKES THE NEAREST [4]"], deep)}</div>
      <div class="abs" style="left:160px; top:150px;">{gk.cipher(["AND THEY NEVER FIGHT EACH OTHER"], deep)}</div>
    </div>

    {gk.card(56, 674, 420, 246, "CALM", px(I["bell"], 22), body=f'''
      <div class="abs" style="left:16px; top:52px; display:flex; align-items:center; gap:8px;">
        {px(B["torch"], 32)}{num("12+", size=20)}{gk.arrow(T.accent, 28)}{num("×0.7", size=20)}</div>
      <div class="abs" style="left:16px; top:98px; display:flex; align-items:center; gap:8px;">{px(I["bell"], 32)}{bell_reach()}</div>
      <div class="abs" style="left:16px; top:150px; display:flex; align-items:center; gap:8px;">{px(I["campfire"], 30)}{num("6", size=20)}
        {gk.cipher(["KEEPS THE [IDLE] AWAY"], BROWN)}{page_tab("camps")}</div>
      <div class="abs" style="left:16px; top:192px; display:flex; align-items:center; gap:8px;">
        <img src="{warding[0]}" style="width:40px; margin-top:-14px;" />{num("8", size=20)}{num("−40", T.accent, 20)}{page_tab("totems")}</div>''')}

    {gk.card(492, 674, 370, 246, "DAWN", px(I["clock_00"], 22), alt=True, overflow=True, body=f'''
      <div class="abs" style="left:14px; top:50px;">{gk.cipher(["WHO SAW THE NIGHT LIES DOWN"], BROWN)}</div>
      <img class="abs" src="{woken[0]}" style="left:20px; top:92px; width:62px;" />
      <div class="abs" style="left:90px; top:150px;">{gk.arrow(T.accent, 40)}</div>
      <img class="abs" src="{sit[0]}" style="left:138px; top:118px; width:90px;" />
      <div class="abs" style="left:250px; top:110px; display:flex; align-items:center; gap:6px;">{px(I["clock_00"], 30)}{num("16", size=20)}</div>
      <div class="abs" style="left:250px; top:156px; display:flex; align-items:center; gap:6px;">{px(B["torch"], 26, "opacity:.45;")}{num("≤7", size=20)}</div>''')}

    {gk.card(56, 936, 806, 196, "WHERE THEY LIE", px(B["sand"], 22), body=f'''
      <div class="abs" style="left:8px; top:44px; width:150px; text-align:center;">
        <div style="height:84px; display:flex; align-items:flex-end; justify-content:center;"><img src="{husk[0]}" style="max-width:136px; max-height:84px;" /></div><div style="display:flex; justify-content:center; align-items:center; gap:6px;">
        {px(B["sand"], 24)}{num("4 · 2s", size=18)}</div></div>
      <div class="abs" style="left:160px; top:44px; width:150px; text-align:center;">
        <div style="height:84px; display:flex; align-items:flex-end; justify-content:center;"><img src="{stray[0]}" style="max-width:136px; max-height:84px;" /></div><div style="display:flex; justify-content:center; align-items:center; gap:6px;">
        {px(B["ice"], 24)}{num("1.5s", size=18)}</div></div>
      <div class="abs" style="left:312px; top:44px; width:150px; text-align:center;">
        <div style="height:84px; display:flex; align-items:flex-end; justify-content:center;"><img src="{frost[0]}" style="max-width:136px; max-height:84px;" /></div><div style="display:flex; justify-content:center; align-items:center; gap:6px;">
        {px(B["packed_ice"], 24)}{px(I["snowball"], 20)}{num("3s", size=18)}</div></div>
      <div class="abs" style="left:462px; top:30px; width:110px; text-align:center;">
        <div style="height:98px; display:flex; align-items:flex-end; justify-content:center;"><img src="{drowned[0]}" style="max-height:98px;" /></div><div style="display:flex; justify-content:center; align-items:center; gap:6px;">
        {px(B["oak_planks"], 24)}{num("12%", size=18)}</div></div>
      <div class="abs" style="left:584px; top:46px;">{summit_dead()}</div>
      <div class="abs" style="left:600px; top:162px; display:flex; align-items:center; gap:6px;">{num("3:4", size=18)}{page_tab("wander")}</div>
      <div class="abs" style="left:18px; top:156px;">{gk.cipher(["[HUSKS] BURST AND [STRAYS] CRACK"], deep)}</div>''')}
    """
    return gk.spread("The Sleeping Dead", T, book.pages("undead"), left, right, NOTES)


def render_undead_poster(out_png: Path = REPO / "build/posters/sleeping_undead_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_undead_poster()
