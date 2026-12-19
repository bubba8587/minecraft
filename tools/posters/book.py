#!/usr/bin/env python3
# dte:A3
"""The field guide as a book: running order, page numbers and openings (specs/field-guide.md).

    python3 tools/posters/book.py                    print the running order
    python3 tools/posters/book.py flatplan           the whole book on one sheet: build/posters/book/flatplan.png
    python3 tools/posters/book.py states <subject>   one spread as the reader can meet it: left only, right only, both
    python3 tools/posters/book.py pdf                every built spread in running order: build/posters/book/field_guide.pdf
    python3 tools/posters/book.py export-mod         every built page, its click targets and the chapters into Bubba's Field Guide (specs/field-guide-mod.md)
    python3 tools/posters/book.py hotspots           the click targets drawn over the mod's pages: build/posters/book/hotspots.png
"""
from __future__ import annotations

import sys
from dataclasses import dataclass
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
POSTERS = REPO / "build" / "posters"
OUT = POSTERS / "book"
# A spread PNG's page boxes (3840 x 2480: the booklet at 2x)
LEFT_BOX = (84, 68, 1920, 2412)
RIGHT_BOX = (1920, 68, 3756, 2412)


@dataclass(frozen=True)
class Entry:
    pages: tuple[int, int]
    chapter: str
    subject: str
    left: str
    right: str
    opens: str
    status: str
    module: str = ""
    out: str = ""
    unlock: tuple[str, str] = ("", "")
    right_built: bool = True


def _E(chapter: str, subject: str, left: str, right: str, opens: str, status: str, module: str = "", out: str = "",
       unlock: tuple[str, str] = ("", ""), right_built: bool = True) -> dict:
    return dict(chapter=chapter, subject=subject, left=left, right=right, opens=opens, status=status, module=module, out=out,
                unlock=unlock, right_built=right_built)


# Running order: page numbers are counted from here (the contents on p.2), so a spread put in renumbers everything after it
_ORDER: list[dict] = [
    _E("Front", "front", "Contents", "Old book: the sanctuary from above", "banner; old book", "built", "tunic_front", out='front', unlock=('opening the book', 'always')),
    _E("I. The Wide World", "wander", "Wander: sites", "Wander: visitors, Wanderite", "corner title", "built", "tunic_wander", out='wander_puzzles', unlock=('first Wander site solved', 'meeting a Wandering Visitor')),
    _E("I. The Wide World", "camps", "Monster camps", "Trader posts", "warning plaque", "built", "tunic_camps", out='monster_camps', unlock=('first monster camp seen', 'a trader post with a visitor')),
    _E("I. The Wide World", "creepers_drowned", "Creepers", "Drowned", "bestiary cards", "built", "tunic_creepers_drowned", out='creepers_drowned', unlock=('first watcher creeper', 'first drowned grab')),
    _E("II. Beneath", "undead", "The Sleeping Dead", "The Sleeping Dead", "splash + scroll label", "built", "tunic_undead", out='sleeping_undead', unlock=('first sleeper heard stirring', 'first sleeper woken')),
    _E("II. Beneath", "graveyards", "Graveyards: crypt yards", "Crypts, the crypt vault in fog", "corner title, map", "built", "tunic_graveyards", out='graveyards', unlock=('first crypt yard', 'first noble crypt')),
    _E("II. Beneath", "relic_vaults", "Relic Vaults: maps", "Relic Vaults: the room", "title across the gutter", "built", "tunic_relic_vaults", out='relic_vaults', unlock=('first relic map shred', 'first relic vault opened')),
    _E("II. Beneath", "spiders_slimes", "Spiders", "Slime geodes", "bestiary cards", "built", "tunic_spiders_slimes", out='spiders_slimes', unlock=('first spider nest', 'first slime geode')),
    _E("II. Beneath", "endermen", "Endermen and cairns", "Endermen and cairns", "corner title", "built", "tunic_endermen", out='endermen', unlock=('first cairn', 'first cairn trade')),
    _E("III. The Deep Dark", "fabricators", "Ancient Fabricators", "Ancient Fabricators", "splash", "built", "tunic_fabricators", out='fabricators', unlock=('first Fabricator seen', 'its secrets found')),
    _E("IV. Helpers", "amethyst", "Amethyst Golem", "Amethyst Golem", "banner (chapter)", "built", "tunic_amethyst", out='amethyst_golem', unlock=('first Amethyst Golem', 'first song sung back')),
    _E("IV. Helpers", "stoker", "Stoker Golem", "Stoker Golem", "none: name card", "built", "tunic_stoker", out='stoker_golem', unlock=('first Stoker Golem', 'first furnace it works')),
    _E("IV. Helpers", "scuttler", "Scuttler Golem", "Scuttler Golem", "scroll label on a scene", "built", "tunic_scuttler", out='scuttler_golem', unlock=('first Scuttler Golem', 'first barrel carried')),
    _E("IV. Helpers", "tether", "Tether Golem", "Tether Golem", "corner title", "built", "tunic_tether", out='tether_golem', unlock=('first Tether Golem', 'first trip home on its line')),
    _E("IV. Helpers", "glimmer", "The Glimmer", "The Glimmer: its light", "splash", "built", "tunic_glimmer", out='glimmer', unlock=('first Glimmer made', 'first light it sets')),
    _E("V. The Nether", "boss_piglin", "Boss Piglin", "Boss Piglin", "warning plaque", "built", "tunic_boss_piglin", out='boss_piglin', unlock=('first Nether outpost', 'the Boss Piglin flees')),
    _E("V. The Nether", "wither_captain", "Wither Captain", "Wither Captain", "red title on a dark splash", "built", "tunic_wither_captain", out='wither_captain', unlock=('first Wither Captain seen', 'first Wither Captain killed')),
    _E("V. The Nether", "soulfire", "Soulfire", "Soulfire", "title across the gutter", "built", "tunic_soulfire", out='soulfire', unlock=('first soul burning', 'first Eye of the Soul or Soulguard')),
    _E("V. The Nether", "lava_fishing", "Lava fishing", "Soulfire Lava", "corner title", "built", "tunic_lava_fishing", out='lava_fishing', unlock=('first lava catch', 'first Soulfire Lava catch')),
    _E("V. The Nether", "fortresses_glider", "Two fortresses; stone from lava", "The Glider", "scroll label; icon banner", "built", "tunic_fortresses_glider", out='fortresses_glider', unlock=('first Deep-Sea Fortress or generator stone', 'first Glider flight')),
    _E("VI. Treasures & Tools", "totems", "Totems & Artifacts", "Totems & Artifacts", "banner (chapter)", "built", "tunic_totems", out='totems_artifacts', unlock=('first totem or artifact', 'first statue set down')),
    _E("VI. Treasures & Tools", "gems", "Infused Gems", "Infused Gems", "icon banner", "built", "tunic_gems", out='infused_gems', unlock=('first gem', 'first gem set in gear')),
    _E("VI. Treasures & Tools", "beacons_mining", "Beacons", "Mining", "item cards", "built", "tunic_beacons_mining", out='beacons_mining', unlock=('first beacon payload', 'first rare find in stone')),
    _E("VII. The Beginning", "gates", "Weathered gates", "(missing: a fourth gate)", "scroll label; right page missing", "half", "tunic_gates", out='weathered_gates', unlock=('first weathered gate found', ''), right_built=False),
    _E("VII. The Beginning", "beginning", "The Beginning", "Finality & Unending", "corner title", "built", "tunic_beginning", out='the_beginning', unlock=('first Beginning Gate entered', 'Finality unlocked')),
    _E("VII. The Beginning", "after", "The world afterwards", "Your Echo", "galaxy corner strip", "built", "tunic_after", out='after', unlock=('Finality unlocked', 'first Echo slain')),
    _E("Back", "secrets", "Hidden Secrets", "Hidden Secrets", "banner (chapter)", "built", "tunic_secrets", out='hidden_secrets', unlock=('a secret found', 'five secrets found')),
    _E("Back", "checklists", "Seen It All", "The 64 relic names", "none", "built", "tunic_checklists", out='checklists', unlock=('first Wander site', 'first relic name')),
    _E("Back", "memo", "Memo", "Memo", "none", "built", "tunic_memo", out='memo', unlock=('always', '')),
]
RUNNING: list[Entry] = [Entry((2 + 2 * i, 3 + 2 * i), **e) for i, e in enumerate(_ORDER)]

BY_SUBJECT = {e.subject: e for e in RUNNING}


def pages(subject: str) -> tuple[int, int]:
    return BY_SUBJECT[subject].pages


def page(subject: str) -> int:
    return BY_SUBJECT[subject].pages[0]


def page_images(e: Entry):
    """The left and right page of a built spread, or None for each if it isn't built (a half spread's right page)."""
    from PIL import Image
    png = POSTERS / f"{e.out}_poster.png"
    if not e.out or not png.exists():
        return None, None
    im = Image.open(png).convert("RGB")
    return im.crop(LEFT_BOX), (im.crop(RIGHT_BOX) if e.right_built else None)


def locked_page(size: tuple[int, int], number: int, label: str = ""):
    """A page the reader hasn't unlocked: blank paper and its number."""
    from PIL import Image, ImageDraw
    im = Image.new("RGB", size, (226, 220, 206))
    d = ImageDraw.Draw(im)
    d.text((size[0] // 2, size[1] - 60), str(number), fill=(150, 144, 132), anchor="mm", font_size=size[1] // 30)
    if label:
        d.text((size[0] // 2, size[1] // 2), label, fill=(170, 164, 150), anchor="mm", font_size=size[1] // 40)
    return im


def states(subject: str) -> list[Path]:
    """Left only, right only and both, side by side as the reader meets them."""
    from PIL import Image
    e = BY_SUBJECT[subject]
    left, right = page_images(e)
    if left is None:
        raise SystemExit(f"{subject}: no built spread (build/posters/{e.out}_poster.png)")
    OUT.mkdir(parents=True, exist_ok=True)
    paths = []
    for tag, (a, b) in {"left": (left, None), "right": (None, right), "both": (left, right)}.items():
        a = a or locked_page(left.size, e.pages[0])
        b = b or locked_page(left.size, e.pages[1])
        im = Image.new("RGB", (a.width + b.width, a.height))
        im.paste(a, (0, 0))
        im.paste(b, (a.width, 0))
        path = OUT / f"{e.pages[0]}-{e.pages[1]}_{tag}.png"
        im.save(path)
        paths.append(path)
    return paths


def flatplan() -> Path:
    """Every page in running order, built pages as their art, the rest as labelled slots, links listed under."""
    from PIL import Image, ImageDraw
    import links
    pw, ph, cols = 230, 294, 4
    rows = (len(RUNNING) + cols - 1) // cols
    cell_w, cell_h = 2 * pw + 40, ph + 120
    sheet = Image.new("RGB", (cols * cell_w + 40, rows * cell_h + 40), (24, 22, 28))
    d = ImageDraw.Draw(sheet)
    shown = {}
    for e in RUNNING:
        if e.module and (REPO / "tools" / "posters" / f"{e.module}.py").exists():
            sys.path.insert(0, str(REPO / "tools" / "posters"))
            try:
                shown[e.subject] = getattr(__import__(e.module), "LINKS", {})
            except Exception:
                shown[e.subject] = {}
    for i, e in enumerate(RUNNING):
        x, y = 40 + (i % cols) * cell_w, 30 + (i // cols) * cell_h
        left, right = page_images(e)
        for k, (img, n, text) in enumerate(((left, e.pages[0], e.left), (right, e.pages[1], e.right))):
            tile = img.resize((pw, ph)) if img is not None else locked_page((pw, ph), n, "")
            if img is None:
                td = ImageDraw.Draw(tile)
                td.multiline_text((pw // 2, ph // 2 - 20), "\n".join(_wrap(text, 22)), fill=(120, 114, 104), anchor="mm", align="center", font_size=17)
            sheet.paste(tile, (x + k * pw, y))
            d.text((x + k * pw + 4, y + ph + 6), f"{n}: {e.unlock[k]}"[:34], fill=(170, 170, 180), font_size=13)
        d.text((x, y + ph + 26), f"{e.chapter} | {e.status} | {e.opens}"[:62], fill=(230, 200, 120), font_size=14)
        mine = [l for l in links.LINKS if e.subject in (l.a, l.b)]
        tags = [("+" if l.id in shown.get(e.subject, {}) else "-") + l.id for l in mine]
        for j, line in enumerate(_wrap(" ".join(tags), 60)[:3]):
            d.text((x, y + ph + 46 + j * 18), line, fill=(140, 200, 160), font_size=13)
    OUT.mkdir(parents=True, exist_ok=True)
    path = OUT / "flatplan.png"
    sheet.save(path)
    return path


def pdf() -> Path:
    """The built spreads in running order, one spread a page; pages not yet made are left out."""
    from PIL import Image
    spreads = [Image.open(POSTERS / f"{e.out}_poster.png").convert("RGB").resize((2880, 1860), Image.LANCZOS)
               for e in RUNNING if e.out and (POSTERS / f"{e.out}_poster.png").exists()]
    OUT.mkdir(parents=True, exist_ok=True)
    path = OUT / "field_guide.pdf"
    spreads[0].save(path, save_all=True, append_images=spreads[1:], resolution=150, quality=85)
    return path


# export-mod: the in-game book's pages (specs/field-guide-mod.md "Page art")
MOD_RES = REPO / "mods" / "bubbas_field_guide" / "src" / "main" / "resources" / "assets" / "bubbas_field_guide"
# Not under textures/: illustrations at one size, with no 32x twin (specs/textures.md)
MOD_PAGES = MOD_RES / "field_guide" / "pages"
MOD_INDEX = MOD_RES / "field_guide" / "pages.json"
# 1024 x 1312: multiples of 16 for mipmaps; the 1836 x 2344 page box at 0.56x, pixel for pixel at 1440p
MOD_PAGE_SIZE = (1024, 1312)
MOD_PAGE_COLOURS = 256
MOD_HOTSPOTS = MOD_RES / "field_guide" / "hotspots.json"
# The bookmark tabs: (label on the tab, name in its tooltip) per chapter of the running order
CHAPTER_TABS = {"Front": ("C", "Contents"), "Back": ("?", "Secrets, Checklists & Memo")}

# Every page reference a spread draws, found in its HTML by the browser that rendered it (CSS pixels, before the 2x):
# an element marked data-goto (the contents' lines), a page tab (a number then the 9 x 12 pointer), an arrow box ending "p.N"
_HOTSPOT_JS = r"""
(async () => {
  await document.fonts.ready;
  const out = [], seen = new Set();
  const add = (el, to, kind) => {
    const r = el.getBoundingClientRect();
    out.push({x: r.left, y: r.top, w: r.width, h: r.height, to: to, kind: kind});
    seen.add(el);
  };
  document.querySelectorAll('[data-goto]').forEach(el => add(el, +el.dataset.goto, 'contents'));
  document.querySelectorAll('svg[viewBox="0 0 9 12"]').forEach(svg => {
    const num = svg.previousElementSibling, box = svg.parentElement;
    if (num && box && !seen.has(box) && /^\d+$/.test(num.textContent.trim())) add(box, +num.textContent.trim(), 'tab');
  });
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  for (let n; (n = walker.nextNode());) {
    const parent = n.parentElement;
    if (!parent || parent.closest('script,style')) continue;
    const m = n.textContent.match(/\bp\.\s?(\d+)\s*$/);
    if (!m) continue;
    let el = parent;
    if (el.children.length === 0 && el.textContent.trim() === m[0].trim() && el.parentElement) el = el.parentElement;
    const r = el.getBoundingClientRect();
    if (seen.has(el) || r.width > 460 || r.height > 120) continue;
    add(el, +m[1], 'arrow');
  }
  const pre = document.createElement('pre');
  pre.id = 'bfg-hotspots';
  pre.textContent = JSON.stringify(out);
  document.body.appendChild(pre);
})();
"""


def spread_hotspots(e: Entry) -> tuple[list[dict], list[dict]]:
    """The click targets on a built spread's left and right page, in the mod's page pixels: each a box and the page it
    points to. Measured in the spread's own HTML (written beside its PNG by guidekit.render_spread), so they sit on the
    tabs the art draws."""
    import html as html_lib
    import json
    import math
    import re
    import subprocess
    sys.path.insert(0, str(REPO / "tools" / "posters" / "model3d"))
    from browser import chrome
    src = POSTERS / f"{e.out}_poster.html"
    if not src.exists():
        raise SystemExit(f"{e.subject}: no {src.relative_to(REPO)} to find its page tabs in (run guides.py {e.subject})")
    OUT.mkdir(parents=True, exist_ok=True)
    probe = OUT / f"_hotspots_{e.out}.html"
    probe.write_text(src.read_text(encoding="utf-8").replace("</body>", f"<script>{_HOTSPOT_JS}</script></body>"), encoding="utf-8")
    try:
        dom = subprocess.run([chrome(), "--headless=new", "--no-sandbox", "--disable-gpu-sandbox", "--hide-scrollbars",
                              "--force-device-scale-factor=2", "--window-size=1920,1240", "--virtual-time-budget=10000",
                              "--dump-dom", f"file://{probe}"], check=True, capture_output=True, text=True).stdout
    finally:
        probe.unlink(missing_ok=True)
    found = re.search(r'<pre id="bfg-hotspots">(.*?)</pre>', dom, re.S)
    if not found:
        raise SystemExit(f"{e.subject}: the browser didn't report its page tabs")
    sides: tuple[list[dict], list[dict]] = ([], [])
    sx, sy = MOD_PAGE_SIZE[0] / (LEFT_BOX[2] - LEFT_BOX[0]), MOD_PAGE_SIZE[1] / (LEFT_BOX[3] - LEFT_BOX[1])
    for h in json.loads(html_lib.unescape(found.group(1))):
        right = (h["x"] + h["w"] / 2) * 2 >= RIGHT_BOX[0]
        if right and not e.right_built:
            continue
        ox, oy = (RIGHT_BOX if right else LEFT_BOX)[:2]
        x0 = max(0, math.floor((h["x"] * 2 - ox) * sx))
        y0 = max(0, math.floor((h["y"] * 2 - oy) * sy))
        x1 = min(MOD_PAGE_SIZE[0], math.ceil(((h["x"] + h["w"]) * 2 - ox) * sx))
        y1 = min(MOD_PAGE_SIZE[1], math.ceil(((h["y"] + h["h"]) * 2 - oy) * sy))
        if x1 - x0 < 4 or y1 - y0 < 4:
            continue
        sides[1 if right else 0].append({"x": x0, "y": y0, "w": x1 - x0, "h": y1 - y0, "to": h["to"], "kind": h["kind"]})
    for side in sides:
        side.sort(key=lambda b: (b["y"], b["x"]))
    return sides


def export_mod(only: set[str] | None = None) -> list[str]:
    """Each built page as a paletted PNG in the mod, plus the pages index; unchanged pages are left untouched.
    When `only` is given, only those subjects are exported and all other committed pages and index entries are kept."""
    import io
    import json
    from PIL import Image
    MOD_PAGES.mkdir(parents=True, exist_ok=True)
    blank = locked_page((900, 1200), 8)
    paper = blank.getpixel((0, 0))
    ink = min(blank.get_flattened_data(), key=sum)
    existing_by_subject_side: dict[tuple[str, str], tuple[dict, bytes]] = {}
    if only is not None and MOD_INDEX.exists():
        old_pages = json.loads(MOD_INDEX.read_text(encoding="utf-8")).get("pages", [])
        by_subj: dict[str, list[dict]] = {}
        for p in old_pages:
            by_subj.setdefault(p["subject"], []).append(p)
        for subj, plist in by_subj.items():
            plist.sort(key=lambda x: x["page"])
            for k, p in enumerate(plist):
                old_path = MOD_PAGES / f"p{p['page']:02d}.png"
                if old_path.exists():
                    existing_by_subject_side[(subj, "left" if k == 0 else "right")] = (p, old_path.read_bytes())
    old_spots = {}
    if only is not None and MOD_HOTSPOTS.exists():
        old_spots = json.loads(MOD_HOTSPOTS.read_text(encoding="utf-8")).get("pages", {})
    pages, written, total, spots = [], [], 0, {}
    for e in RUNNING:
        selected = only is None or e.subject in only
        imgs = page_images(e) if selected else (None, None)
        if imgs[0] is not None:
            for k, side_spots in enumerate(spread_hotspots(e)):
                if side_spots:
                    spots[str(e.pages[k])] = side_spots
        for k, img in enumerate(imgs):
            n = e.pages[k]
            side = "left" if k == 0 else "right"
            if img is None:
                if only is not None:
                    prev_entry = existing_by_subject_side.get((e.subject, side))
                    if prev_entry is not None:
                        prev, data = prev_entry
                        if str(prev["page"]) in old_spots:
                            spots[str(n)] = old_spots[str(prev["page"])]
                        new_path = MOD_PAGES / f"p{n:02d}.png"
                        if prev["page"] != n or not new_path.exists() or new_path.read_bytes() != data:
                            new_path.write_bytes(data)
                            written.append(f"{prev['page']:02d}->{n:02d}")
                        total += len(data)
                        pages.append({"page": n, "texture": f"bubbas_field_guide:field_guide/pages/{new_path.name}",
                                      "subject": e.subject, "what": e.right if k else e.left, "unlock": e.unlock[k]})
                continue
            small = img.convert("RGB").resize(MOD_PAGE_SIZE, Image.LANCZOS).quantize(
                MOD_PAGE_COLOURS, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG)
            buf = io.BytesIO()
            small.save(buf, "PNG", optimize=True)
            data = buf.getvalue()
            total += len(data)
            path = MOD_PAGES / f"p{n:02d}.png"
            if not path.exists() or path.read_bytes() != data:
                path.write_bytes(data)
                written.append(path.name)
            pages.append({"page": n, "texture": f"bubbas_field_guide:field_guide/pages/{path.name}", "subject": e.subject,
                          "what": e.right if k else e.left, "unlock": e.unlock[k]})
    keep = {f"p{p['page']:02d}.png" for p in pages}
    for old in MOD_PAGES.glob("p*.png"):
        if old.name not in keep:
            old.unlink()
            written.append(f"removed {old.name}")
    built = {p["page"] for p in pages}
    chapters = []
    for e in RUNNING:
        mine = [n for n in e.pages if n in built]
        if not mine:
            continue
        if not chapters or chapters[-1]["chapter"] != e.chapter:
            tab, name = CHAPTER_TABS.get(e.chapter, (e.chapter.split(".")[0], e.chapter))
            chapters.append({"chapter": e.chapter, "tab": tab, "name": name, "pages": []})
        chapters[-1]["pages"].extend(mine)
    index = {"_comment": "Written by python3 tools/posters/book.py export-mod; unlocks live in unlocks.json beside it.",
             "page_size": list(MOD_PAGE_SIZE), "locked": {"paper": "#%02X%02X%02X" % paper, "ink": "#%02X%02X%02X" % ink},
             "pages": pages, "chapters": chapters}
    MOD_INDEX.parent.mkdir(parents=True, exist_ok=True)
    MOD_INDEX.write_text(json.dumps(index, indent=2) + "\n", encoding="utf-8")
    hotspots = {"_comment": "Written by python3 tools/posters/book.py export-mod from each spread's HTML: the page tabs, arrow"
                            " boxes and contents lines the art draws, in page pixels, and the page each points to.",
                "page_size": list(MOD_PAGE_SIZE),
                "pages": {k: spots[k] for k in sorted(spots, key=int)}}
    MOD_HOTSPOTS.write_text(json.dumps(hotspots, indent=1) + "\n", encoding="utf-8")
    return [f"{len(pages)} pages, {total / 1e6:.1f} MB ({MOD_PAGE_SIZE[0]}x{MOD_PAGE_SIZE[1]}, {MOD_PAGE_COLOURS} colours)",
            f"written: {', '.join(written) or 'none (all unchanged)'}", str(MOD_INDEX.relative_to(REPO)),
            f"{sum(len(v) for v in spots.values())} click targets on {len(spots)} pages: {MOD_HOTSPOTS.relative_to(REPO)}"]


def hotspot_sheet() -> Path:
    """The mod's exported pages with their click targets outlined and labelled with the page each goes to, to check
    by eye that every box sits on its tab."""
    import json
    from PIL import Image, ImageDraw
    spots = json.loads(MOD_HOTSPOTS.read_text(encoding="utf-8"))["pages"]
    tiles = []
    for n in sorted(spots, key=int):
        im = Image.open(MOD_PAGES / f"p{int(n):02d}.png").convert("RGB")
        d = ImageDraw.Draw(im)
        for b in spots[n]:
            d.rectangle((b["x"], b["y"], b["x"] + b["w"], b["y"] + b["h"]), outline=(255, 0, 160), width=3)
            d.text((b["x"], b["y"] - 22), f"->{b['to']}", fill=(255, 0, 160), font_size=20)
        d.text((10, 10), f"p.{n}", fill=(255, 0, 160), font_size=40)
        tiles.append(im)
    cols = 6
    sheet = Image.new("RGB", (cols * 1024, -(-len(tiles) // cols) * 1312), (24, 22, 28))
    for i, t in enumerate(tiles):
        sheet.paste(t, ((i % cols) * 1024, (i // cols) * 1312))
    OUT.mkdir(parents=True, exist_ok=True)
    path = OUT / "hotspots.png"
    sheet.save(path)
    return path


def _wrap(text: str, width: int) -> list[str]:
    out, line = [], ""
    for w in text.split():
        if len(line) + len(w) + 1 > width and line:
            out.append(line)
            line = w
        else:
            line = f"{line} {w}".strip()
    return out + ([line] if line else [])


def main() -> int:
    if sys.argv[1:2] == ["flatplan"]:
        print(flatplan())
        return 0
    if sys.argv[1:2] == ["hotspots"]:
        print(hotspot_sheet())
        return 0
    if sys.argv[1:2] == ["pdf"]:
        print(pdf())
        return 0
    if sys.argv[1:2] == ["export-mod"]:
        only = None
        if "--only" in sys.argv[2:]:
            idx = sys.argv.index("--only")
            only = set(sys.argv[idx + 1:])
            if not only:
                raise SystemExit("export-mod --only needs at least one subject")
        for line in export_mod(only):
            print(line)
        return 0
    if sys.argv[1:2] == ["states"]:
        for path in states(sys.argv[2]):
            print(path)
        return 0
    chapter = ""
    for e in RUNNING:
        if e.chapter != chapter:
            chapter = e.chapter
            print(f"\n{chapter}")
        print(f"  {e.pages[0]:>2}-{e.pages[1]:<2} {e.status:9} {e.left} | {e.right}   ({e.opens})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
