#!/usr/bin/env python3
# dte:A3
"""Field guide back matter: the checklists (specs/posters.md "Field guides", specs/field-guide.md: no opening, the
boards need no title beyond their own, as TUNIC's p.48 and p.49).

  left    Seen It All, the Wander challenge with one criterion per site kind (specs/wanderings/wanderite.md): all 20
          kinds, the ones found plain and ticked, the rest still in cipher, each with its page tab where a page draws it;
  right   the 64 relic names, 8 adjectives by 8 nouns (specs/totems-artifacts/relics.md "Names"), a box for each; a
          word stays in cipher until a name holding it is found; each name has a /4 and a /9 vault.
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402
from tunic_wander import TA_TEX, tex  # noqa: E402

NOTES: list = []
PAGES = book.pages("checklists")
RELIC_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"

T = gk.Theme(
    ink="#1C2A2E", accent="#B83A34", deep=(36, 74, 80), head="#2E5A5E", head2="#B8902C", border="#1E3436",
    card="#FBFAF5", paper="#EEF0EC",
    wash=("radial-gradient(ellipse 60% 45% at 24% 26%, rgba(176,210,214,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 74%, rgba(236,214,150,.42), transparent 70%)"),
    trim="linear-gradient(to right,#2E5A5E,#C9A445 50%,#2E5A5E)", corner="#9FB4B8")
TEAL, GOLD = "#2E5A5E", "#E8C878"
BOARD_GOLD, CREAM = "#D9A93A", "#FFF1C8"

KINDS = [("lone block", "block/mossy_cobblestone"), ("dig pattern", "block/coarse_dirt"), ("cold campfire", "i:campfire"),
         ("mushroom ring", "block/red_mushroom"), ("flower ring", "block/poppy"), ("standing stones", "block/calcite"),
         ("trilithon", "block/stone"), ("twin boulders", "block/cobblestone"), ("lily pad dive", "lily"),
         ("stepping stones", "block/andesite"), ("pots on a bench", "i:flower_pot"), ("complete the pattern", "block/podzol_top"),
         ("rune pattern", "chisel"), ("wishing well", "i:gold_nugget"), ("flagpole", "i:lantern"), ("look-through", "i:spyglass"),
         ("offering pedestals", "block/smooth_stone"), ("rune monolith", "block/sandstone"), ("hanging bell", "i:bell"),
         ("glide-through arch", "i:elytra")]
DONE = {0, 1, 3, 7, 10, 13, 18}   # a player part way there
# the kinds a Wander page draws
DRAWN = {"dig pattern": 0, "mushroom ring": 0, "twin boulders": 0, "stepping stones": 0, "pots on a bench": 0,
         "cold campfire": 0, "flagpole": 1, "rune pattern": 1}

ADJS = "WONDROUS EGREGIOUS FORGOTTEN GILDED SUNKEN WHISPERING CROOKED RADIANT".split()
NOUNS = "CRAB ZEALOT LANTERN SERPENT CROWN OWL ANVIL BELL".split()
FOUND = {("WONDROUS", "CRAB"): 9, ("GILDED", "OWL"): 4, ("SUNKEN", "BELL"): 4, ("CROOKED", "ANVIL"): 9}


def kind_icon(ref: str) -> str:
    if ref.startswith("i:"):
        return gk.item(ref[2:])
    if ref == "lily":
        return tex("block/lily_pad", (32, 128, 48))
    if ref == "chisel":
        return gk.b64(TA_TEX / "chisel.png")
    return tex(ref)


def page_tab(n: int, ink: str = T.ink, bg: str = "#fff") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:{T.ink};">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def corners(w: int, h: int, color: str) -> str:
    """The boards' printed frame: a double rule and stepped corner ornaments."""
    def corner(x: float, y: float, sx: int, sy: int) -> str:
        p = lambda dx, dy: f"{x + sx * dx},{y + sy * dy}"  # noqa: E731
        return (f'<polyline points="{p(0, 70)} {p(0, 0)} {p(70, 0)}" fill="none" stroke="{color}" stroke-width="3"/>'
                f'<polyline points="{p(10, 52)} {p(10, 10)} {p(52, 10)}" fill="none" stroke="{color}" stroke-width="2"/>'
                f'<polyline points="{p(20, 34)} {p(20, 20)} {p(34, 20)}" fill="none" stroke="{color}" stroke-width="2"/>'
                f'<rect x="{x + sx * 26 - 4}" y="{y + sy * 26 - 4}" width="8" height="8" fill="{color}" transform="rotate(45 {x + sx * 26} {y + sy * 26})"/>')
    m = 18
    return (f'<svg class="abs" style="left:0; top:0; pointer-events:none;" width="{w}" height="{h}" viewBox="0 0 {w} {h}">'
            f'<rect x="{m + 26}" y="{m}" width="{w - 2 * m - 52}" height="{h - 2 * m}" fill="none" stroke="{color}" stroke-width="1.6" opacity=".7"/>'
            f'<rect x="{m}" y="{m + 26}" width="{w - 2 * m}" height="{h - 2 * m - 52}" fill="none" stroke="{color}" stroke-width="1.6" opacity=".7"/>'
            f'{corner(m, m, 1, 1)}{corner(w - m, m, -1, 1)}{corner(m, h - m, 1, -1)}{corner(w - m, h - m, -1, -1)}</svg>')


def box(ticked: bool, edge: str, mark: str, size: int = 32) -> str:
    x = (f'<g stroke="{mark}" stroke-width="3.6" stroke-linecap="round"><line x1="7" y1="7" x2="{size - 7}" y2="{size - 7}"/>'
         f'<line x1="{size - 7}" y1="7" x2="7" y2="{size - 7}"/></g>') if ticked else ""
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 {size} {size}" style="flex:none;"><rect x="1.5" y="1.5" width="{size - 3}" height="{size - 3}"'
            f' rx="3" fill="none" stroke="{edge}" stroke-width="2.6"/>{x}</svg>')


def seen_it_all() -> str:
    """The Seen It All board: every site kind, found ones plain."""
    w, h = 806, 1086
    wander = book.pages("wander")
    rows = []
    for i, (name, ref) in enumerate(KINDS):
        done = i in DONE
        label = (f'<span class="kw" style="font-size:18px; color:#F4E6C0; text-transform:uppercase;">{name}</span>' if done
                 else gk.cipher([name.upper().replace("-", " ")], (232, 214, 170)).replace("margin:6px 0", "margin:0"))
        tab = page_tab(wander[DRAWN[name]], GOLD, "#F4E6C0") if name in DRAWN else ""
        rows.append(f'<div style="display:flex; align-items:center; gap:12px; height:84px; border-bottom:1.6px solid rgba(232,200,120,.5);">'
                    f'{box(done, GOLD, T.accent)}<img class="px" src="{kind_icon(ref)}" style="width:32px; flex:none;" />'
                    f'<div style="flex:1; display:flex; align-items:center; overflow:visible;">{label}</div>{tab}</div>')
    return (f'<div class="abs" style="left:56px; top:44px; width:{w}px; height:{h}px; background:{TEAL}; border:2.6px solid {T.border}; border-radius:6px;'
            f' box-shadow:inset 0 0 60px rgba(10,30,32,.45);">'
            f'{corners(w, h, GOLD)}'
            f'<div class="abs" style="left:0; width:{w}px; top:70px; display:flex; justify-content:center;">{gk.cipher(["HAVE YOU [SEEN IT ALL]"], (232, 200, 120))}</div>'
            f'<div class="abs" style="left:58px; top:136px; width:332px;">{"".join(rows[:10])}</div>'
            f'<div class="abs" style="left:416px; top:136px; width:332px;">{"".join(rows[10:])}</div>'
            f'<div class="abs" style="left:0; width:{w}px; top:{h - 106}px; display:flex; justify-content:center;">'
            f'{gk.cipher(["ONE OF EACH KIND AND YOU HAVE SEEN IT ALL"], (232, 214, 170))}</div></div>')


def relic_names() -> str:
    """The 64 names, adjectives down, nouns across; a word reads plain once a name holding it is found."""
    w, h = 806, 1086
    head_w, col_w, row_h, top = 160, 72, 88, 232
    known_a = {a for a, _ in FOUND}
    known_n = {n for _, n in FOUND}
    word = lambda t, known: (f'<span class="kw" style="font-size:17px; color:#3A2A08;">{t}</span>' if known  # noqa: E731
                             else gk.cipher([t], (92, 64, 16)).replace("margin:6px 0", "margin:0"))
    left0 = 30
    grid_x = left0 + head_w
    out = [f'<div class="abs" style="left:56px; top:44px; width:{w}px; height:{h}px; background:{BOARD_GOLD}; border:2.6px solid #6A4E10; border-radius:6px;'
           f' box-shadow:inset 0 0 60px rgba(120,80,10,.35);">', corners(w, h, CREAM)]
    out.append(f'<div class="abs" style="left:0; width:{w}px; top:70px; display:flex; justify-content:center;">'
               f'{gk.cipher(["SIXTY FOUR NAMES IN EVERY WORLD"], (92, 64, 16))}</div>')
    for j, n in enumerate(NOUNS):
        out.append(f'<div class="abs" style="left:{grid_x + j * col_w + col_w / 2 - 12}px; top:{top - 16}px; width:24px; height:0;">'
                   f'<div style="position:absolute; left:0; bottom:0; transform-origin:left bottom; transform:rotate(-90deg) translateY(100%); '
                   f'display:flex; align-items:center; height:24px;">{word(n, n in known_n)}</div></div>')
    lines = []
    for i in range(9):
        y = top + i * row_h
        lines.append(f'<line x1="{grid_x - 6}" y1="{y}" x2="{grid_x + 8 * col_w + 6}" y2="{y}" stroke="{CREAM}" stroke-width="1.6" opacity=".8"/>')
    for j in range(9):
        x = grid_x + j * col_w
        lines.append(f'<line x1="{x}" y1="{top - 6}" x2="{x}" y2="{top + 8 * row_h + 6}" stroke="{CREAM}" stroke-width="1.6" opacity=".8"/>')
    for i in range(9):
        for j in range(9):
            cx, cy = grid_x + j * col_w, top + i * row_h
            lines.append(f'<path d="M{cx - 9},{cy} L{cx},{cy - 9} L{cx + 9},{cy} L{cx},{cy + 9} Z" fill="none" stroke="{CREAM}" stroke-width="1.6"/>'
                         f'<circle cx="{cx}" cy="{cy}" r="2.4" fill="{CREAM}"/>')
    out.append(f'<svg class="abs" style="left:0; top:0;" width="{w}" height="{h}">{"".join(lines)}</svg>')
    for i, a in enumerate(ADJS):
        y = top + i * row_h
        out.append(f'<div class="abs" style="left:{left0}px; top:{y}px; width:{head_w - 16}px; height:{row_h}px; display:flex; align-items:center;'
                   f' justify-content:flex-end;">{word(a, a in known_a)}</div>')
        for j, n in enumerate(NOUNS):
            size = FOUND.get((a, n))
            shred = (f'<img class="px" src="{gk.b64(RELIC_TEX / f"relic_map_shred_{size}.png")}" style="width:26px; margin-left:-4px;" />'
                     if size else "")
            out.append(f'<div class="abs" style="left:{grid_x + j * col_w}px; top:{y}px; width:{col_w}px; height:{row_h}px; display:flex;'
                       f' align-items:center; justify-content:center;">{box(bool(size), "#5A3E08", T.accent, 30)}{shred}</div>')
    out.append(f'<div class="abs" style="left:0; width:{w}px; top:{h - 112}px; display:flex; justify-content:center; align-items:center; gap:14px;">'
               f'{gk.cipher(["EACH NAME HAS TWO VAULTS: ONE [/4] AND ONE [/9]"], (92, 64, 16))}{page_tab(book.page("relic_vaults"), "#3A2A08")}</div>')
    out.append("</div>")
    return "".join(out)


def build_html() -> str:
    return gk.spread("Checklists", T, PAGES, seen_it_all(), relic_names(), NOTES)


def render_checklists_poster(out_png: Path = REPO / "build/posters/checklists_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_checklists_poster()
