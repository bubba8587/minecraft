#!/usr/bin/env python3
# dte:A3,C8
"""Field guide spread: the Wither Captain (specs/posters.md "Field guides", specs/field-guide.md: a red title on a dark
splash, no ribbon), built with guidekit.

Layers, all true to specs/wither-captain.md, specs/soulfire.md, CaptainTuning, CaptainPose and the loot table:
  pictures   the captain mid-swing (vanilla SkeletonModel's aggressive swing), the call (CaptainPose's summoning pose,
             two Soulfire Blazes 2-3.5 out and 1.5 up), the soul lava and its bucket, the spoils;
  numbers    60 hearts (120 health), base attack 5 with Wither, a quarter of the damage while calling, 1-3 blazes a
             beat for each fighter, 4 live at most (+2 a fighter), 3-5 pools, 1-2 shards, 4 shards a star, helm 1 in 4,
             skull 32% (+4% a Looting level), 1 in 50 fortress wither skeletons, never two within 48;
  secrets    real ones, shown and coded, never spelled out: a bucket keeps the soul lava that otherwise drains; outside
             the Nether only the warning comes; his blazes burn out when he dies; a Totem of Warding breaks the call;
             soul fire takes a Totem of Undying for nothing, and his helm carries Soulguard;
  cipher     enchanting-table text that says real things to whoever decodes it;
  links      Warding breaks the call and star shards (home here); his soul lava and helm (home on Soulfire) (LINKS).
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[1]
sys.path.insert(0, str(HERE))

import book  # noqa: E402
import guidekit as gk  # noqa: E402

PAGES = book.pages("wither_captain")
LINKS = {"warding_captain": "totems", "captain_soul_lava": "soulfire", "captains_helm": "soulfire", "star_shards": "gems"}
TITLE_FONT = HERE / "assets/fonts/Oranienbaum-Regular.ttf"

NOTES: list = []  # this spread's secrets are in its pictures and its cipher

MOBS = REPO / "mods/bubbas_reworked_mobs/src/main/resources/assets/bubbas_reworked_mobs/textures"
TWEAKS = REPO / "mods/bubbas_world_tweaks/src/main/resources/assets/bubbas_world_tweaks/textures"
TOTEMS = REPO / "mods/bubbas_totems_artifacts/src/main/resources/assets/bubbas_totems_artifacts/textures"

SOUL = "#5FE0EA"          # soul fire
WITHER = "#8A6CC4"
THEME = gk.Theme(
    ink="#1C2228", accent=SOUL, deep=(28, 92, 104), head="#2C7480", head2="#5A4880", border="#0E1218",
    card="#D6DED6", paper="#15161F",
    wash=("radial-gradient(ellipse 55% 42% at 70% 34%, rgba(64,190,210,.20), transparent 70%),"
          " radial-gradient(ellipse 60% 50% at 20% 80%, rgba(110,80,170,.22), transparent 70%),"
          " radial-gradient(ellipse 50% 40% at 80% 85%, rgba(40,120,140,.16), transparent 70%)"),
    trim="linear-gradient(to right,#2C7480,#5A4880 50%,#2C7480)", corner="#3F6A78", dark=True)
DEEP = THEME.deep          # cipher on the scrolls
DUSK = (84, 60, 140)       # second scroll colour, the wither purple
LIGHT = (132, 220, 232)    # cipher on the dark page
LILAC = (196, 178, 236)


def tex(path: Path, crop: tuple[int, int, int, int] | None = None) -> str:
    """A texture file (or a crop of it) as a data uri."""
    import base64
    import io
    from PIL import Image
    im = Image.open(path).convert("RGBA")
    if crop:
        im = im.crop(crop)
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def sprite(uri: str, w: int, extra: str = "") -> str:
    return f'<img class="px" src="{uri}" style="width:{w}px; {extra}" />'


def cross(size: int = 40, color: str = "#E0483E") -> str:
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 40 40"><path d="M8,8 L32,32 M32,8 L8,32" stroke="{color}" '
            f'stroke-width="6" stroke-linecap="round"/></svg>')


def page_tab(n: int, ink: str = "#1C2228", bg: str = "#fff") -> str:
    """The manual's cross-reference: a little page with its number and a pointer."""
    return (f'<span style="display:inline-flex; align-items:center; gap:2px; font:900 15px Liberation Sans; color:{ink};">'
            f'<span style="border:2px solid {ink}; border-radius:3px; padding:0 4px; background:{bg}; color:#1C2228;">{n}</span>'
            f'<svg width="9" height="12" viewBox="0 0 9 12"><polygon points="0,0 9,6 0,12" fill="{ink}"/></svg></span>')


def font_css() -> str:
    import base64
    data = base64.b64encode(TITLE_FONT.read_bytes()).decode("ascii")
    return ("<style>@font-face { font-family:'Oranienbaum'; src:url(data:font/ttf;base64," + data + ") format('truetype'); }"
            ".splash { position:absolute; z-index:7; font-family:'Oranienbaum',serif; font-size:112px; line-height:.92;"
            " letter-spacing:2px; color:#A8342C; white-space:nowrap; }</style>")


def beats() -> str:
    """The call's clock: the first beat at 1.5 s, then every 2.5 s, 1-3 beats, ending 3 s after the last."""
    w, s = 380, 380 / 9.5
    ticks = "".join(f'<line x1="{x * s:.0f}" y1="22" x2="{x * s:.0f}" y2="30" stroke="#6C8A96" stroke-width="1.6"/>' for x in range(10))
    dots = "".join(f'<circle cx="{t * s:.0f}" cy="26" r="{9 if i == 0 else 8}" fill="{SOUL if i == 0 else "none"}" stroke="{SOUL}" '
                   f'stroke-width="3" {"" if i == 0 else "stroke-dasharray=\"4,3\""}/>' for i, t in enumerate((1.5, 4.0, 6.5)))
    end = f'<line x1="{9.5 * s:.0f}" y1="10" x2="{9.5 * s:.0f}" y2="42" stroke="{WITHER}" stroke-width="4"/>'
    return (f'<svg width="{w + 10}" height="52" viewBox="-5 0 {w + 10} 52"><line x1="0" y1="26" x2="{w}" y2="26" stroke="#6C8A96" '
            f'stroke-width="2.4"/>{ticks}{dots}{end}</svg>')


def build_html() -> str:
    t = THEME
    hero = gk.render("wither_captain_idle")
    call = gk.render("wither_captain_summoning")
    alone = gk.render("wither_captain_alone")
    I = {k: gk.item(k) for k in ("stone_sword", "nether_star", "totem_of_undying", "bucket", "netherite_ingot")}
    M = {"shard": tex(MOBS / "item/nether_star_shard.png"), "helm": tex(MOBS / "item/captains_helm.png"),
         "rod": tex(MOBS / "item/soul_blaze_rod.png"), "charge": tex(MOBS / "item/soul_fire_charge.png"),
         "lava_bucket": tex(TWEAKS / "item/soulfire_lava_bucket.png"),
         "lava": tex(TWEAKS / "block/soulfire_lava_still.png", (0, 0, 16, 16)),
         "warding": tex(TOTEMS / "item/totem_of_warding.png")}
    import vanilla_jar
    import base64
    import io
    skin = vanilla_jar.open_image("textures/entity/skeleton/wither_skeleton.png").crop((8, 8, 16, 16))
    buf = io.BytesIO()
    skin.save(buf, format="PNG")
    skull = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")
    wither = "data:image/png;base64," + base64.b64encode(vanilla_jar.read_bytes("textures/mob_effect/wither.png")).decode("ascii")
    totems, soulfire, gems = book.page("totems"), book.page("soulfire"), book.page("gems")
    global HERO_W, HERO_H, CALL_W
    HERO_W = 400
    HERO_H = int(HERO_W * hero[1][1] / hero[1][0])
    CALL_W = 760

    left = f"""
    <!-- soul light falling on him, as the manual lights its bosses -->
    <svg class="abs" style="left:0; top:0; z-index:0;" width="918" height="1172" viewBox="0 0 918 1172">
      <polygon points="600,0 918,0 918,120 800,640 860,640 780,800 420,800 500,640 440,640" fill="#22424C"/>
      <polygon points="690,0 918,0 918,40 812,470 856,470 760,760 590,760 640,470 600,470" fill="#3A7482"/>
    </svg>
    <div class="splash" style="left:58px; top:70px;">WITHER<br/>CAPTAIN</div>
    <div class="abs" style="left:60px; top:330px; width:430px; z-index:7;">
      {gk.cipher(["ONE IN FIFTY OF THE DEAD", "BORN IN A [FORTRESS]", "RISES A CAPTAIN", "NEVER TWO WITHIN FORTY EIGHT"], LIGHT)}
    </div>
    <div class="abs" style="left:60px; top:530px; width:430px; z-index:7;">
      {gk.cipher(["HIS BLADE IS STONE", "HIS CUT IS [WITHER]", "HIS BANNER IS A BAR OF BLUE"], LILAC)}
    </div>

    <!-- hero: at rest, sword in hand -->
    <img class="abs" src="{hero[0]}" style="left:{680 - HERO_W // 2}px; top:{772 - HERO_H}px; width:{HERO_W}px; z-index:6;" />

    <!-- numbers, no words -->
    <div class="strip" style="left:56px; top:762px; width:806px; height:62px; z-index:8;">
      {gk.heart_row(60, "#0E0F14")}
      <div style="display:flex; align-items:center; gap:8px;">{sprite(I['stone_sword'], 34)}<span class="num">+5</span>{sprite(wither, 30)}</div>
      <div style="display:flex; align-items:center; gap:8px;">{sprite(skull, 28)}<span class="num">1 : 3</span></div>
      <div style="display:flex; align-items:center; gap:8px;">{sprite(M['helm'], 34)}<span class="num">1 : 4</span></div>
    </div>

    <!-- the call: when, how long, and what breaks it -->
    {gk.card(56, 852, 806, 264, "THE CALL", sprite(M['rod'], 22), body=f'''
      <div class="abs" style="left:24px; top:52px;">{gk.cipher(["AT FIRST SIGHT", "AND AFTER EVERY [4] HITS", "HE STANDS AND CALLS"], DEEP)}</div>
      <div class="abs" style="left:24px; top:168px;">{beats()}</div>
      <div class="abs" style="left:24px; top:216px;">{gk.cipher(["ONE BLAZE A BEAT FOR EACH OF YOU"], DUSK)}</div>
      <img class="abs" src="{alone[0]}" style="left:452px; top:50px; width:180px;" />
      <div class="abs" style="left:650px; top:62px; display:flex; flex-direction:column; align-items:center; gap:0;">
        {sprite(I['stone_sword'], 40)}<span class="num" style="font-size:36px;">¼</span></div>
      <div class="abs" style="left:614px; top:160px; display:flex; align-items:center; gap:4px;">
        {sprite(M['warding'], 40)}{gk.arcs(34, "#2C7480")}
        <div style="position:relative; width:36px; height:36px;">{sprite(M['rod'], 36)}<div style="position:absolute; left:2px; top:2px;">{cross(32)}</div></div>
        {page_tab(totems)}</div>
    ''')}
    """

    right = f"""
    <!-- the call itself: two of a beat's blazes, 2-3.5 out and 1.5 up -->
    {gk.card(56, 40, 806, 470, "SOUL BLAZES", sprite(M['charge'], 22), overflow=True, body=f'''
      <div class="abs" style="left:24px; top:52px;">{gk.cipher(["THEY APPEAR AROUND HIM", "NO MORE THAN [4] AT ONCE"], DEEP)}</div>
      <div class="abs" style="left:470px; top:52px;">{gk.cipher(["TWO MORE FOR EACH", "FIGHTER WHO JOINS"], DEEP)}</div>
      <img class="abs" src="{call[0]}" style="left:20px; top:104px; width:{CALL_W}px; z-index:6;" />
      <div class="abs" style="left:470px; top:410px;">{gk.cipher(["WHEN HE FALLS", "THEY [BURN OUT]"], DUSK)}</div>
    ''')}

    <!-- soul lava: wells up at his feet, then toward you; drains when the call ends -->
    <div class="abs" style="left:56px; top:540px; width:806px; height:260px;">
      <div class="abs" style="left:0; top:0; background:{t.head}; border:2.6px solid {t.border}; border-radius:8px; padding:6px 14px;">{gk.head("SOUL LAVA")}</div>
      <div class="abs" style="left:470px; top:2px;">{gk.cipher(["IT WELLS AT HIS FEET", "THEN CREEPS TOWARD YOU"], LIGHT)}</div>
      <div class="abs" style="left:0; top:96px; display:flex; align-items:center; gap:14px;">
        <div style="position:relative;">{sprite(M['lava'], 92, "border:2.6px solid #0E0F14;")}
          <div style="position:absolute; left:26px; top:100px;">{page_tab(soulfire, "#EAF6F8")}</div></div>{gk.arrow(SOUL)}
        <div style="display:flex; flex-direction:column; align-items:center;">{sprite(M['lava'], 46, "opacity:.4;")}<span class="num" style="font-size:20px;">3.5s</span></div>
      </div>
      <div class="abs" style="left:330px; top:110px; display:flex; align-items:center; gap:12px;">
        {sprite(I['bucket'], 64)}{gk.arrow(SOUL)}{sprite(M['lava_bucket'], 64)}
      </div>
      <div class="abs" style="left:330px; top:200px;">{gk.cipher(["WHAT YOU CARRY OFF IS YOURS"], LILAC)}</div>
      <div class="abs" style="left:620px; top:92px;">{gk.cipher(["OUTSIDE THE", "[NETHER] ONLY", "THE WARNING"], LIGHT)}</div>
    </div>

    <!-- soul fire and the totems -->
    {gk.card(56, 820, 400, 296, "SOULFIRE", sprite(M['charge'], 22), alt=True, body=f'''
      <div class="abs" style="left:30px; top:62px; display:flex; align-items:center; gap:14px;">
        <div style="position:relative;">{sprite(I['totem_of_undying'], 70)}<div style="position:absolute; left:16px; top:16px;">{cross(40)}</div></div>
        {gk.arrow("#5A4880", 44)}
        {sprite(M['helm'], 70, "filter:drop-shadow(0 0 7px #9C70FF);")}{page_tab(soulfire)}
      </div>
      <div class="abs" style="left:24px; top:160px;">{gk.cipher(["SOUL FIRE TAKES A [TOTEM]", "FOR NOTHING", "HIS [HELM] KNOWS [SOULGUARD]"], DUSK)}</div>
    ''')}

    <!-- spoils -->
    {gk.card(476, 820, 386, 296, "SPOILS", sprite(M['shard'], 22), body=f'''
      <div class="abs" style="left:24px; top:62px; display:flex; align-items:center; gap:8px;">
        {sprite(M['shard'], 48)}<span class="num">×1–2</span></div>
      <div class="abs" style="left:24px; top:132px; display:flex; align-items:center; gap:8px;">
        {sprite(M['shard'], 36)}<span class="num">×4</span>{gk.arrow(SOUL, 44)}{sprite(I['nether_star'], 48)}{page_tab(gems)}</div>
      <div class="abs" style="left:24px; top:204px;">{gk.cipher(["A STAR THE SLOW WAY", "NO [WITHER] NEEDED"], DEEP)}</div>
    ''')}
    """
    html = gk.spread("Wither Captain", t, PAGES, left, right, NOTES)
    return html.replace("</head>", font_css() + "</head>", 1)


def render_wither_captain_poster(out_png: Path) -> Path:
    return gk.render_spread(build_html(), out_png)


if __name__ == "__main__":
    render_wither_captain_poster(REPO / "build/posters/wither_captain_poster.png")
