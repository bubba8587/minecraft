#!/usr/bin/env python3
# dte:A3
"""Field guide spread: Hidden Secrets (specs/field-guide.md "How pages lead to each other"; pages from
book.pages("secrets"), a banner on the left page, the chapter's first).

After TUNIC p.43-44: one short cipher line and a page tab for each secret the book hints, grouped by chapter. Each line
is the secret its page already shows (that spread's docstring lists them, each checked against its specs); the
Beginning's print "??" for their page until that chapter is in hand. A secret found untrue is left out (the Totems
page's "no chest holds it": relic vaults and grand pedestals hold the Beginning too).
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402

PAGES = book.pages("secrets")
LINKS: dict[str, str] = {}
PROPOSED_LINKS: dict = {}
NOTES: list = []


def p(subject: str, right: bool = False) -> int:
    return book.pages(subject)[1 if right else 0]


# (chapter, [(cipher line, page)]): each the secret its page shows
SECRETS = [
    ("I. THE WIDE WORLD", [
        ("A SUMMIT LANTERN LIES TWO OFF", p("wander")),
        ("ONE FACE OF THE CAVE RUNES IS BLANK", p("wander")),
        ("HALF THE POSTS HIDE A CACHE UNDER THE RUG", p("camps", True)),
        ("ON OPEN GROUND IT BUILDS ITS OWN COVER", p("creepers_drowned")),
        ("CAVE CREEPERS STAY BY DAY", p("creepers_drowned")),
        ("WHILE ANYONE STARES AT THE WATER IT NEVER LUNGES", p("creepers_drowned", True)),
    ]),
    ("II. BENEATH", [
        ("[SILK TOUCH] LIFTS A WHOLE SLEEPER", p("undead")),
        ("SURVIVORS LIE DOWN AGAIN AT DAWN", p("undead", True)),
        ("A BELL REACHES THE DEAD", p("undead", True)),
        ("THE WISPS STOP FOR WHOEVER WALKS IN", p("graveyards")),
        ("THE RESTING DEAD NEVER WAKE", p("graveyards")),
        ("SOME NOBLE WALLS HIDE A STAIR", p("graveyards", True)),
        ("THE HELD MAP SHOWS ITS CODE IN A CORNER", p("relic_vaults")),
        ("EACH VAULT OPENS ONCE FOR EACH PLAYER", p("relic_vaults", True)),
        ("A SHOT SLEEPER DROPS STRAIGHT DOWN", p("spiders_slimes")),
        ("A GIANT TAKES LIVESTOCK FIRST", p("spiders_slimes")),
        ("THE LARGEST SLIME SWALLOWS AND GROWS", p("spiders_slimes", True)),
        ("THE TALLEST ROD POINTS TO THE [STRONGHOLD]", p("endermen")),
        ("SOME FINISHED CAIRNS LEAVE AN OFFERING", p("endermen", True)),
    ]),
    ("III. THE DEEP DARK", [
        ("A HIDDEN SPAWNER OVER THE ROOT", p("fabricators", True)),
        ("ONE WRONG TILE OVER THE REJECTS", p("fabricators", True)),
        ("A POWERED [LODESTONE] STOPS THE SENDING", p("fabricators", True)),
    ]),
    ("V. THE NETHER", [
        ("A KING WITHOUT A THRONE SITS ON CUSHIONS", p("boss_piglin", True)),
        ("THE TUNNEL IS TOO NARROW FOR HIM", p("boss_piglin", True)),
        ("A BUCKET KEEPS THE SOUL LAVA", p("wither_captain", True)),
        ("ORDINARY FIRE NEVER TURNS IT ORANGE", p("soulfire")),
        ("BEDROCK HOLDS A PHASING PLAYER", p("soulfire", True)),
        ("A [BONEFISH] CAN BE EATEN", p("lava_fishing")),
        ("TREASURE ONLY IN OPEN LAVA", p("lava_fishing", True)),
    ]),
    ("VI. TREASURES & TOOLS", [
        ("WARDING STATUES CLOSE A RING", p("totems", True)),
        ("CLEAR SKIES ENDS A STORM WITH LIGHTNING", p("totems", True)),
        ("A BEACON UNDER A BLOCK HANGS UPSIDE DOWN", p("beacons_mining")),
        ("A [DIAMOND] IN PLAIN DEEPSLATE", p("beacons_mining", True)),
    ]),
    ("???", [
        ("FEW RUNES SURVIVE ON EACH RUIN", "??"),
        ("EVERY DOOR HAS TWO SIDES", "??"),
        ("TWELVE AND ONE", "??"),
        ("THE NORTH DOOR IS NOT THE LAST", "??"),
        ("IT NEVER RUNS OUT BUT IT IS FOLLOWED", "??"),
        ("TWO GATES MAKE ONE", "??"),
        ("THE FOURTH SPOKE HAS A NAME", "??"),
        ("DON'T LOOK AT IT", "??"),
        ("FIRE KEEPS NO GHOST AWAY", "??"),
    ]),
]

T = gk.Theme(
    ink="#2A2620", accent="#B08A3A", deep=(92, 70, 40), head="#8A6A30", head2="#5A6A7A", border="#4A3A26",
    card="#F6EEDC", paper="#E9EEF2",
    wash=("radial-gradient(ellipse 60% 45% at 30% 30%, rgba(236,214,160,.45), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 74% 70%, rgba(190,210,226,.5), transparent 70%)"),
    trim="linear-gradient(to right,#8A6A30,#D8B060 50%,#8A6A30)", corner="#B4A88E")


def page_tab(n, ink: str = T.ink) -> str:
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:#FFF8E6; color:{T.ink}; min-width:26px;'
            f' text-align:center;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def chapter(title: str, rows: list) -> str:
    lines = "".join(f'<div style="display:flex; align-items:center; gap:12px; margin:2px 0;">{page_tab(pg)}'
                    f'<div style="flex:1;">{gk.cipher([text], T.deep)}</div></div>' for text, pg in rows)
    return (f'<div style="margin-bottom:16px;"><div style="font:900 19px Liberation Sans; letter-spacing:2px; color:{T.head};'
            f' border-bottom:2px solid {T.head}; margin-bottom:4px; padding-bottom:2px;">{title}</div>{lines}</div>')


def scroll(left: float, top: float, width: float, height: float, body: str) -> str:
    """A parchment panel with torn ends, as TUNIC's secrets board."""
    return (f'<div class="abs" style="left:{left}px; top:{top}px; width:{width}px; height:{height}px; background:{T.card};'
            f' border:3px solid {T.border}; border-radius:4px; box-shadow:5px 7px 0 rgba(60,40,20,.18); z-index:5;">'
            f'<div class="abs" style="left:8px; top:8px; right:8px; bottom:8px; border:1.5px solid #CBB78C;"></div>'
            f'<div class="abs" style="left:34px; top:28px; right:30px;">{body}</div></div>')


def build_html() -> str:
    panel, _ = gk.block("tr_panel_solved")
    left_rows = "".join(chapter(t, r) for t, r in SECRETS[:2])
    right_rows = "".join(chapter(t, r) for t, r in SECRETS[2:])
    left = f"""
    {gk.ribbon("HIDDEN SECRETS", T, left=126, top=36, width=666)}
    {scroll(56, 150, 806, 980, left_rows)}
    """
    right = f"""
    {scroll(56, 40, 806, 1000, right_rows)}
    <img class="abs px" src="{panel}" style="left:660px; top:860px; width:190px; z-index:6; opacity:.95;" />
    """
    return gk.spread("Hidden Secrets", T, PAGES, left, right, NOTES)


def render_secrets_poster(out_png: Path = REPO / "build/posters/hidden_secrets_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_secrets_poster()
