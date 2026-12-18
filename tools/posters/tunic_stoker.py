#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: the Stoker Golem (specs/posters.md "Field guides"; specs/field-guide.md: no title, the page
continues the Helpers chapter and only its name card names it).

Layers, all true to specs/world-tweaks/stoker-golem.md, WorldTweaksTuning.STOKER_* and client/golem/stoker/StokerGolemAnimations:
  pictures   the golem beside a lit furnace; one round (rummage in a chest, carry, stoke a furnace with its own door
             open), which furnace gets what, a few of the fuels it burns and a gap, how far a chain cooks, which chests it uses, where it idles, the build;
  details    every pose is the animation's own (model3d/poses_stoker.py); 10 hearts; 32 blocks; 16 a trip;
             6 blocks round home; built from a carved pumpkin on chiseled polished blackstone;
  no secrets a helper, so the page teaches warmly and invents no mystery;
  cipher     enchanting-table text that says real things to whoever decodes it;
  links      a Soulfire Lava bucket in its fuel row, tab to Soulfire (LINKS).

Also re-exports the shared sga helpers (other spreads import them from here).
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools"))
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE / "model3d"))

from sga import _b64_png, _img_data_url, _vanilla_item_uri, _sga_text_uri, _sga_img_tag  # noqa: E402,F401
import book  # noqa: E402
import guidekit as gk  # noqa: E402

PAGES = book.pages("stoker")
LINKS = {"stoker_soul_lava": "soulfire"}
TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"

NOTES: list = []  # a helper: its page teaches, it keeps no secrets

T = gk.Theme(
    ink="#2A2024", accent="#D2642A", deep=(150, 66, 28), head="#B4542C", head2="#5C5266", border="#5A3A30",
    card="#FFFBF6", paper="#F8F2EA",
    wash=("radial-gradient(ellipse 60% 45% at 24% 30%, rgba(246,196,150,.55), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 72%, rgba(214,200,226,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 70% 14%, rgba(250,214,170,.4), transparent 70%)"),
    trim="linear-gradient(to right,#C8562A,#E8A23C 50%,#5C5266)", corner="#B8A6B0")
SLATE = (78, 70, 96)


def mark(ok: bool, s: int = 30) -> str:
    """A tick (it uses this) or a cross (it doesn't)."""
    if ok:
        return (f'<svg width="{s}" height="{s}" viewBox="0 0 30 30"><circle cx="15" cy="15" r="13" fill="#5E9E4A" stroke="{T.ink}" stroke-width="2.2"/>'
                f'<polyline points="8,15.5 13,20.5 22,10" fill="none" stroke="#fff" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"/></svg>')
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 30 30"><circle cx="15" cy="15" r="13" fill="#C4344C" stroke="{T.ink}" stroke-width="2.2"/>'
            f'<path d="M10,10 L20,20 M20,10 L10,20" stroke="#fff" stroke-width="3.6" stroke-linecap="round"/></svg>')


def page_tab(n: int, ink: str = "#2A2024") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:#fff;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def title_css() -> str:
    """Oranienbaum (OFL, assets/fonts) embedded for the book's titles and labels."""
    import base64
    data = base64.b64encode((HERE / "assets/fonts/Oranienbaum-Regular.ttf").read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".oran { font-family:'Oranienbaum',serif; line-height:1; white-space:nowrap; }</style>")


def flame(s: int = 34) -> str:
    """Burned: a flame."""
    return (f'<svg width="{s}" height="{s}" viewBox="0 0 34 34"><path d="M17,3 C21,10 28,13 27,22 C26,29 21,32 17,32 C12,32 7,29 7,22 '
            f'C7,16 11,14 12,8 C15,12 15,15 17,16 C18,11 16,7 17,3 Z" fill="#F0A030" stroke="{T.ink}" stroke-width="2.2" stroke-linejoin="round"/>'
            f'<path d="M17,18 C20,21 22,24 20,28 C18,30 15,30 14,27 C13,24 16,22 17,18 Z" fill="#FCE07A"/></svg>')


def left_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    arrow = gk.arrow(T.accent)
    return f"""
    {gk.blurb("STOKER GOLEM", "Furnace on stubby legs that tends nearby furnaces.", 56, 72, 400)}
    <div class="abs" style="left:60px; top:250px; width:440px;">
      {c(["IT WORKS NEARBY [FURNACES]", "[SMOKERS] AND [BLAST FURNACES]", "FROM NEARBY [CHESTS]"])}
    </div>
    <div class="abs" style="left:60px; top:420px; width:440px;">
      {c(["FIRE CANNOT HURT IT", "SMOKE RISES FROM ITS CROWN", "WHILE ITS DOOR GLOWS"], SLATE)}
    </div>

    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="668" cy="352" r="196" fill="#FBE6D2" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    {gk.img(B['furnace_on'][0], 694, 330, 150, pixel=True, z=5)}
    {gk.img(R['stoker_idle'][0], 520, 204, 200, z=6)}

    <div class="strip" style="left:56px; top:640px; width:806px; height:62px;">
      {gk.heart_row(10, T.ink)}
      <div style="display:flex; align-items:center; gap:8px;"><img class="px" src="{B['chest'][0]}" style="width:34px;" />{gk.arrow(T.accent, 40)}<span class="num">32</span></div>
      <div style="display:flex; align-items:center; gap:6px;"><img class="px" src="{I['raw_iron']}" style="width:34px;" /><span class="num">×16</span></div>
    </div>

    {gk.card(56, 730, 430, 370, "BUILD", overflow=True, body=f'''
      {gk.img(B['carved_pumpkin'][0], 92, 74, 100, pixel=True, z=3)}
      {gk.img(B['chiseled_polished_blackstone'][0], 92, 160, 100, pixel=True)}
      <div class="abs" style="left:222px; top:164px;">{arrow}</div>
      {gk.img(R['stoker_idle'][0], 284, 14, 128, z=8)}
      <div class="abs" style="left:26px; top:276px; width:390px;">{c(["A [CARVED PUMPKIN] ON", "[CHISELED POLISHED BLACKSTONE]"])}</div>''')}

    {gk.card(506, 730, 356, 370, "HOME", f'<span>⌂</span>', alt=True, body=f'''
      <svg class="abs" style="left:58px; top:52px;" width="240" height="190" viewBox="0 0 240 190">
        <circle cx="96" cy="96" r="88" fill="#EEEAF2" stroke="#5C5266" stroke-width="2.4" stroke-dasharray="9,6"/>
        <line x1="96" y1="96" x2="184" y2="96" stroke="#5C5266" stroke-width="2" stroke-dasharray="4,4"/>
        <text x="194" y="104" font-size="28" font-weight="900" fill="#5C5266" font-family="Liberation Sans">6</text>
      </svg>
      {gk.img(B['furnace_on'][0], 112, 104, 84, pixel=True)}
      {gk.img(R['stoker_idle'][0], 66, 96, 50, z=6)}
      <div class="abs" style="left:22px; top:248px; width:320px;">{c(["IT STROLLS NEAR THE LAST", "[FURNACE] IT WORKED", "WORK STILL TAKES IT FAR"], SLATE)}</div>''')}
"""


def right_page(R: dict, B: dict, I: dict) -> str:
    c = lambda lines, col=T.deep: gk.cipher(lines, col)  # noqa: E731
    arrow = gk.arrow(T.accent)
    row = lambda icon, dest, label, top: (  # noqa: E731
        f'<div class="abs" style="left:26px; top:{top}px; display:flex; align-items:center; gap:12px;">{icon}{gk.arrow(T.accent, 42)}'
        f'<img class="px" src="{B[dest][0]}" style="width:56px;" /><span style="margin-left:6px;">{c([label], SLATE)}</span></div>')
    fuel = lambda k: f'<img class="px" src="{I[k]}" style="width:36px;" />'  # noqa: E731
    unknown = ('<span style="display:inline-flex; width:36px; height:36px; border:2px dashed #5A3A30; border-radius:4px;'
               ' align-items:center; justify-content:center; font:900 18px Liberation Sans; color:#5A3A30;">?</span>')
    fuels = "".join(fuel(k) for k in ("coal", "charcoal")) + unknown + fuel("soul_lava_bucket") + page_tab(book.page("soulfire"))
    return f"""
    {gk.card(40, 40, 838, 452, "ONE TRIP", f'<img class="px" src="{I["raw_iron"]}" style="width:22px;" />', overflow=True, body=f'''
      <div class="abs" style="left:26px; top:54px;">{c(["UP TO SIXTEEN FROM A [CHEST]", "THEN A DIFFERENT ITEM NEXT"])}</div>
      <div class="abs" style="left:440px; top:54px;">{c(["INTO THE FURNACE THAT COOKS IT", "ITS OWN DOOR SWUNG OPEN"])}</div>
      {gk.img(B['chest'][0], 20, 238, 118, pixel=True)}
      {gk.img(R['stoker_rummage'][0], 118, 150, 150, z=6)}
      <div class="abs" style="left:276px; top:262px;">{arrow}</div>
      {gk.img(R['stoker_carry'][0], 344, 140, 150, z=6)}
      {gk.img(I['raw_iron'], 452, 206, 44, pixel=True, z=7)}
      <div class="abs" style="left:502px; top:262px;">{arrow}</div>
      {gk.img(R['stoker_stoke'][0], 568, 140, 152, z=6)}
      {gk.img(B['blast_furnace_on'][0], 706, 226, 112, pixel=True)}
      <div class="abs" style="left:26px; top:370px;">{c(["IT FUELS A SHORT FURNACE", "AND EMPTIES ONE AT EIGHT"])}</div>
      <div class="abs" style="left:470px; top:370px;">{c(["BACK TO A [CHEST]", "ONE HOLDING THAT ITEM FIRST"])}</div>''')}

    {gk.card(40, 520, 404, 330, "WHICH FURNACE", alt=True, body=f'''
      {row(f'<img class="px" src="{I["beef"]}" style="width:40px;" />', "smoker_on", "[FOOD]", 54)}
      {row(f'<img class="px" src="{I["raw_iron"]}" style="width:40px;" />', "blast_furnace_on", "[ORE]", 118)}
      {row(f'<img class="px" src="{B["cobblestone"][0]}" style="width:40px;" />', "furnace_on", "ALL ELSE", 182)}
      <div class="abs" style="left:26px; top:252px;">{c(["A BUSY [SMOKER] SENDS", "FOOD TO A [FURNACE]"], SLATE)}</div>''')}

    {gk.card(474, 520, 404, 330, "FUEL", f'<img class="px" src="{I["coal"]}" style="width:22px;" />', body=f'''
      <div class="abs" style="left:22px; top:60px; display:flex; gap:7px; align-items:center;">{fuels}{flame(32)}</div>
      <div class="abs" style="left:26px; top:112px;">{c(["ONLY WHAT CANNOT COOK", "IS BURNED AND ONLY", "ENOUGH TO FINISH"])}</div>
      <div class="abs" style="left:26px; top:232px; display:flex; gap:12px; align-items:center;">
        <img class="px" src="{B['oak_log'][0]}" style="width:52px;" />{gk.arrow(T.accent, 46)}<img class="px" src="{I['charcoal']}" style="width:44px;" />
        <span style="margin-left:6px;">{c(["A [LOG] IS COOKED", "NEVER BURNED"])}</span></div>''')}

    <div class="abs" style="left:56px; top:878px; width:510px; height:230px;">
      <div class="abs" style="left:0; top:0; background:{T.head}; border:2.6px solid {T.border}; border-radius:8px; padding:6px 14px;">{gk.head("TO THE END")}</div>
      <div class="abs" style="left:4px; top:62px; display:flex; align-items:center; gap:10px;">
        <img class="px" src="{B['cobblestone'][0]}" style="width:84px;" />{arrow}<img class="px" src="{B['stone'][0]}" style="width:84px;" />{arrow}<img class="px" src="{B['smooth_stone'][0]}" style="width:84px;" /></div>
      <div class="abs" style="left:4px; top:164px;">{c(["IT COOKS ON TO THE LAST STEP", "A [HOPPER] KEEPS AN ITEM OUT"])}</div>
    </div>

    {gk.card(596, 872, 266, 250, "CHESTS", alt=True, body=f'''
      <div class="abs" style="left:20px; top:58px; display:flex; gap:16px; align-items:flex-end;">
        <div style="text-align:center;"><img class="px" src="{B['chest'][0]}" style="width:56px;" /><br>{mark(True)}</div>
        <div style="text-align:center;"><img class="px" src="{B['copper_chest'][0]}" style="width:56px;" /><br>{mark(True)}</div>
        <div style="text-align:center;"><img class="px" src="{B['barrel'][0]}" style="width:56px;" /><br>{mark(False)}</div></div>
      <div class="abs" style="left:20px; top:150px;">{c(["[CHESTS] NOT [BARRELS]", "A [CAT] ON THE LID", "TURNS IT AWAY"], SLATE)}</div>''')}
"""


def render_stoker_poster(out_png: Path) -> Path:
    R = {k: gk.render(k) for k in ("stoker_idle", "stoker_carry", "stoker_rummage", "stoker_stoke")}
    B = {k: gk.block(k) for k in ("carved_pumpkin", "chiseled_polished_blackstone", "chest", "copper_chest", "barrel",
                                  "furnace_on", "smoker_on", "blast_furnace_on", "oak_log", "cobblestone", "stone", "smooth_stone")}
    I = {k: gk.item(k) for k in ("raw_iron", "beef", "coal", "charcoal", "blaze_rod", "lava_bucket", "stick")}
    I["soul_lava_bucket"] = gk.b64(TWEAKS / "item/soulfire_lava_bucket.png")
    html = gk.spread("Stoker Golem", T, PAGES, left_page(R, B, I), right_page(R, B, I), NOTES)
    return gk.render_spread(html, out_png)


render_poster = render_stoker_poster

if __name__ == "__main__":
    render_stoker_poster(REPO / "build/posters/stoker_golem_poster.png")
