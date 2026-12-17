#!/usr/bin/env python3
# dte:A3
"""Field guide spread, pages 20-21: Totems & Artifacts (specs/posters.md "Field guides").

Every line is true to specs/totems-artifacts/ (README, shared-mechanics, statues, warding and each totem's page):
  catalog     the twelve artifacts, what each does held, and where each is found (shared-mechanics "How totems are
              found"); found, never crafted; held in either hand by any living thing;
  statues     sneak-use on a block sets a totem down as its statue, which works within 5 blocks (Herding farther);
              every statue from its real block model (model3d/poses_treasures.py);
  beacon      eight totems go in a beacon, one layer is enough (Reworked Beacons payloads);
  secrets     real ones only: the Beginning is in no chest (a once-ever cairn offering); Warding statues 12 to 40
              apart link into a wall and a closed ring wards all inside, shown by right-clicking one (warding.md
              "Statue links"); the Clear Skies totem ends a storm with a lightning strike on its holder.
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import guidekit as gk  # noqa: E402
from guidekit import REPO  # noqa: E402

NOTES: list = []

TA_TEX = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures/item"

T = gk.Theme(
    ink="#24221C", accent="#3E9A7A", deep=(38, 92, 76), head="#4A8670", head2="#A8782E", border="#2E4E44",
    card="#FBFAF4", paper="#F3F0E6",
    wash=("radial-gradient(ellipse 60% 45% at 22% 26%, rgba(170,220,196,.5), transparent 70%),"
          " radial-gradient(ellipse 55% 50% at 78% 72%, rgba(236,210,150,.45), transparent 70%),"
          " radial-gradient(ellipse 40% 30% at 72% 14%, rgba(206,230,214,.4), transparent 70%)"),
    trim="linear-gradient(to right,#3E8A70,#C4963E 50%,#3E8A70)", corner="#A8BCA8")

# (item texture, name, what it does held, where it is found)
CATALOG = [
    ("totem_of_warding", "WARDING", "MONSTERS FLEE ITS PULSE", "MANSIONS AND CRYPTS"),
    ("totem_of_keeping", "KEEPING", "KEEP ALL WHEN YOU DIE", "EVOKERS CARRY IT"),
    ("totem_of_gathering", "GATHERING", "DROPS FLY TO YOU", "OUTPOSTS AND DUNGEONS"),
    ("totem_of_fortification", "FORTIFICATION", "BLASTS BREAK NO BLOCKS", "UNDER THE PYRAMID"),
    ("totem_of_growth", "GROWTH", "PLANTS GROW FASTER", "JUNGLE TEMPLES"),
    ("totem_of_seeking_04", "SEEKING", "POINTS SOMEWHERE NEW", "SHIPWRECKS AND TREASURE"),
    ("totem_of_herding", "HERDING", "LIVESTOCK FOLLOW YOU", "SHEPHERD HOUSES"),
    ("totem_of_clear_skies", "CLEAR SKIES", "ENDS A STORM AT A PRICE", "IGLOOS"),
    ("totem_of_north_wind", "NORTH WIND", "A GUST FOR GLIDERS", "[TRIAL] VAULTS"),
    ("totem_of_the_end", "THE END", "ENDERMEN TAKE YOU AS KIN", "END CITIES"),
    ("totem_of_the_beginning", "THE BEGINNING", "GROUND RETURNS AS IT WAS", "NO CHEST HOLDS IT"),
    ("grave_talisman_glow_3", "GRAVE TALISMAN", "GLOWS NEAR THE UNDEAD", "CRYPTS"),
]
BEACON_TOTEMS = ["totem_of_warding", "totem_of_gathering", "totem_of_fortification", "totem_of_growth",
                 "totem_of_the_beginning", "totem_of_herding", "totem_of_clear_skies", "totem_of_north_wind"]
LINEUP = ["warding", "gathering", "fortification", "growth", "seeking", "beginning", "herding", "clear_skies", "north_wind",
          "keeping", "end"]


def ta(name: str) -> str:
    return gk.b64(TA_TEX / f"{name}.png")


def entry(icon: str, name: str, does: str, found: str) -> str:
    deep = T.deep
    return (f'<div style="display:flex; gap:12px; align-items:flex-start; height:108px;">'
            f'<div style="flex:none; width:58px; height:58px; background:{T.card}; border:2.4px solid {T.border}; border-radius:8px;'
            f' display:flex; align-items:center; justify-content:center;"><img class="px" src="{ta(icon)}" style="width:44px;" /></div>'
            f'<div><div class="kw" style="color:{T.ink}; font-size:18px;">{name}</div>'
            f'<div>{gk.cipher([does], deep)}</div>'
            f'<div style="opacity:.75;">{gk.cipher([found], (150, 112, 46))}</div></div></div>')


def ward_ring() -> str:
    """Four Warding statues, a square 30 apart (links reach 12 to 40; the 42-block diagonal does not): soul-flame
    links make its walls, and the closed ring wards all inside. Seen from above, as the statue's guide draws it."""
    w, h = 400, 236
    pts = [(80, 40), (300, 40), (300, 200), (80, 200)]
    flames = []
    for (x1, y1), (x2, y2) in zip(pts, pts[1:] + pts[:1]):
        n = 14
        for i in range(1, n):
            x, y = x1 + (x2 - x1) * i / n, y1 + (y2 - y1) * i / n
            flames.append(f'<path d="M{x},{y - 8} C{x + 5},{y - 2} {x + 4},{y + 5} {x},{y + 6} C{x - 4},{y + 5} {x - 5},{y - 2} {x},{y - 8} Z" '
                          f'fill="#5FD4E0" stroke="#1E6A78" stroke-width="1.2"/>')
    icon = ta("totem_of_warding")
    egg = gk.item("zombie_spawn_egg")
    return (f'<div class="abs" style="width:{w}px; height:{h}px;">'
            f'<svg class="abs" width="{w}" height="{h}" viewBox="0 0 {w} {h}">'
            f'<defs><pattern id="ward" width="10" height="10" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">'
            f'<line x1="0" y1="0" x2="0" y2="10" stroke="#3E9A7A" stroke-width="2.4" opacity=".35"/></pattern></defs>'
            f'<rect x="80" y="40" width="220" height="160" fill="url(#ward)"/>{"".join(flames)}'
            f'<line x1="80" y1="40" x2="300" y2="200" stroke="#B0302C" stroke-width="2" stroke-dasharray="5,6" opacity=".7"/>'
            f'<text x="190" y="22" text-anchor="middle" font-family="Liberation Sans" font-weight="900" font-size="18" fill="{T.ink}">12-40</text>'
                        f'</svg>'
            + "".join(gk.img(icon, x - 22, y - 22, 44, pixel=True, z=5) for x, y in pts)
            + gk.img(egg, 340, 100, 34, pixel=True) + gk.img(egg, 14, 110, 30, pixel=True)
            + '</div>')


def build_html() -> str:
    deep, ink = T.deep, T.ink
    hero = gk.render("tr_statue_beginning")
    statues = {s: gk.render(f"tr_statue_{s}") for s in LINEUP}
    beacon = gk.block("beacon")
    cat_l = "".join(entry(*e) for e in CATALOG[:6])
    cat_r = "".join(entry(*e) for e in CATALOG[6:])

    left = f"""
    {gk.ribbon("TOTEMS &amp; ARTIFACTS", T, left=120, width=670)}
    <div class="abs" style="left:60px; top:150px; width:470px;">
      {gk.cipher(["OLD THINGS THAT STILL WORK", "FOUND AND NEVER MADE", "HOLD ONE IN EITHER HAND", "ANY CREATURE CAN HOLD ONE", "AND IT WORKS FOR THEM TOO"], deep)}
    </div>
    <svg class="abs" style="left:0; top:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <circle cx="700" cy="268" r="140" fill="#E6F0E8" stroke="{T.accent}" stroke-width="2.2" stroke-dasharray="10,7"/>
    </svg>
    {gk.img(hero[0], 622, 132, 160)}
    <div class="abs" style="left:60px; top:312px;">{gk.cipher(["[KEEPING] AND [SEEKING] WORK", "FROM ANYWHERE YOU CARRY THEM"], deep)}</div>
    <img class="abs px" src="{ta("totem_of_keeping")}" style="left:470px; top:318px; width:40px;" />
    <img class="abs px" src="{ta("totem_of_seeking_04")}" style="left:516px; top:318px; width:40px;" />

    <div class="abs" style="left:56px; top:424px; width:806px; height:2px; background:{T.border}; opacity:.5;"></div>
    <div class="abs" style="left:56px; top:446px; width:400px;">{cat_l}</div>
    <div class="abs" style="left:476px; top:446px; width:400px;">{cat_r}</div>
    <div class="dash" style="left:458px; top:446px; height:640px;"></div>
    """

    lineup = []
    x = 20
    for i, s in enumerate(LINEUP):
        uri, (w, h) = statues[s]
        width = 62
        lineup.append(f'<img class="abs" src="{uri}" style="left:{x}px; top:{250 - width * h / w + (0 if i % 2 else 10):.0f}px; width:{width}px; z-index:{3 + i % 2};" />')
        x += 62
    beacon_icons = "".join(f'<img class="px" src="{ta(n)}" style="width:34px;" />' for n in BEACON_TOTEMS)

    right = f"""
    {gk.card(56, 40, 806, 380, "SET IT DOWN", f'<img class="px" src="{ta("totem_of_growth")}" style="width:22px;" />', overflow=True, body=f'''
      <div class="abs" style="left:24px; top:54px;">{gk.cipher(["SNEAK AND USE IT ON A BLOCK", "IT STANDS AS A STATUE"], deep)}</div>
      <div class="abs" style="left:450px; top:54px;">{gk.cipher(["IT WORKS FIVE BLOCKS ROUND", "BREAK IT TO TAKE IT BACK"], deep)}</div>
      <div class="abs" style="left:24px; top:136px; display:flex; align-items:center; gap:8px; background:{T.card}; border:2.4px solid {ink}; border-radius:10px; padding:6px 10px;">{gk.mouse(T, sneak=True)}<img class="px" src="{ta("totem_of_growth")}" style="width:40px;" /></div>
      <div class="abs" style="left:46px; top:206px;">{gk.arrow(T.accent, 60)}</div>
      <div class="abs" style="left:76px; top:84px; width:720px; height:290px;">{"".join(lineup)}</div>
      <div class="abs" style="left:24px; top:338px;">{gk.cipher(["[KEEPING] AND [THE END] STATUES ONLY STAND"], deep)}</div>''')}

    {gk.card(56, 448, 470, 400, "WARDS THAT JOIN", f'<img class="px" src="{ta("totem_of_warding")}" style="width:22px;" />', alt=True, body=f'''
      <div class="abs" style="left:30px; top:62px;">{ward_ring()}</div>
      <div class="abs" style="left:24px; top:300px;">{gk.cipher(["TWELVE TO FORTY APART THEY JOIN", "A CLOSED RING WARDS ALL INSIDE", "USE ONE TO SEE ITS LINKS"], (122, 86, 30))}</div>''')}

    {gk.card(546, 448, 316, 400, "BEACON", f'<img class="px" src="{gk.item("nether_star")}" style="width:22px;" />', body=f'''
      <img class="abs px" src="{beacon[0]}" style="left:98px; top:64px; width:120px;" />
      <img class="abs px" src="{ta("totem_of_warding")}" style="left:136px; top:44px; width:44px; z-index:6;" />
      <div class="abs" style="left:20px; top:206px; width:280px; display:flex; flex-wrap:wrap; gap:4px 10px; justify-content:center;">{beacon_icons}</div>
      <div class="abs" style="left:20px; top:298px;">{gk.cipher(["ONE LAYER IS ENOUGH", "ITS RANGE FEELS IT"], deep)}</div>''')}

    <div class="abs" style="left:56px; top:880px; width:806px; height:250px;">
      <div class="abs" style="left:0; top:0; background:{T.head2}; border:2.6px solid #6A4A1E; border-radius:8px; padding:6px 14px;">{gk.head("STORM'S END")}</div>
      <img class="abs px" src="{ta("totem_of_clear_skies")}" style="left:10px; top:74px; width:96px;" />
      <svg class="abs" style="left:116px; top:52px;" width="80" height="140" viewBox="0 0 80 140"><path d="M46,4 L20,70 L40,70 L26,136 L66,54 L44,54 L60,4 Z" fill="#F4E27A" stroke="{ink}" stroke-width="3" stroke-linejoin="round"/></svg>
      <div class="abs" style="left:196px; top:104px;"><div style="display:flex; align-items:center; gap:8px;"><svg width="30" height="28" viewBox="0 0 24 24"><path d="M12 21s-7.5-4.7-9.6-9.2C.9 8.6 3.1 5 6.8 5c2.1 0 3.8 1.2 5.2 2.9C13.4 6.2 15.1 5 17.2 5c3.7 0 5.9 3.6 4.4 6.8C19.5 16.3 12 21 12 21z" fill="#E0483E" stroke="{ink}" stroke-width="1.8"/></svg><span class="num">−2½</span></div></div>
      <div class="abs" style="left:330px; top:4px;">{gk.cipher(["USE IT AND THE RAIN STOPS", "THE BOLT FINDS ITS HOLDER", "A [STATUE] TAKES IT INSTEAD", "A [BEACON] MAY DO IT FOR FREE"], deep)}</div>
      {gk.img(statues["clear_skies"][0], 700, 120, 84, z=6)}
      <svg class="abs" style="left:704px; top:6px;" width="70" height="120" viewBox="0 0 80 140"><path d="M46,4 L20,70 L40,70 L26,136 L66,54 L44,54 L60,4 Z" fill="#F4E27A" stroke="{ink}" stroke-width="3" stroke-linejoin="round"/></svg>
      <img class="abs px" src="{beacon[0]}" style="left:420px; top:160px; width:64px;" />
      <img class="abs px" src="{ta("totem_of_clear_skies")}" style="left:436px; top:144px; width:32px; z-index:6;" />
    </div>
    """
    return gk.spread("Totems & Artifacts", T, (20, 21), left, right, NOTES)


def render_totems_poster(out_png: Path = REPO / "build/posters/totems_artifacts_poster.png") -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_totems_poster()
