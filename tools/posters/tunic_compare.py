#!/usr/bin/env python3
# dte:A3
"""Lay a field guide spread above real TUNIC manual spreads, to judge it against the real thing every iteration
(specs/posters.md, "Field guides"). The manual's pages are TUNIC's own art: fetched into build/posters/tunic_ref/
(gitignored), for comparison only, never committed or published.

    python3 tools/posters/tunic_compare.py amethyst                 vs pages 26-27 and 22-23
    python3 tools/posters/tunic_compare.py amethyst --pages 36-37 44-45
Writes build/posters/compare_<name>.jpg.
"""
from __future__ import annotations

import json
import subprocess
import sys
import urllib.parse
from pathlib import Path

from PIL import Image

REPO = Path(__file__).resolve().parents[2]
REF = REPO / "build/posters/tunic_ref"
API = "https://tunic.fandom.com/api.php"


def fetch_manual() -> None:
    """Every 'Manual-*' image from the TUNIC wiki's file list, once."""
    if any(REF.glob("Manual-page-*.jpg")):
        return
    REF.mkdir(parents=True, exist_ok=True)
    cont = None
    while True:
        q = {"action": "query", "list": "allimages", "aiprefix": "Manual-", "ailimit": "500", "format": "json", "aiprop": "url"}
        if cont:
            q["aicontinue"] = cont
        out = subprocess.run(["curl", "-sSL", "-A", "Mozilla/5.0", API + "?" + urllib.parse.urlencode(q)],
                             capture_output=True, text=True, check=True).stdout
        data = json.loads(out)
        for img in data["query"]["allimages"]:
            subprocess.run(["curl", "-sSfL", "-A", "Mozilla/5.0", "-o", str(REF / img["name"]), img["url"]], check=False)
        cont = data.get("continue", {}).get("aicontinue")
        if not cont:
            break


def main(argv: list[str]) -> int:
    name = argv[0] if argv else "amethyst"
    pairs = [tuple(int(n) for n in p.split("-")) for p in argv[argv.index("--pages") + 1:]] if "--pages" in argv else [(26, 27), (22, 23)]
    fetch_manual()
    poster = next((REPO / "build/posters").glob(f"{name}*_poster.png"), None)
    if poster is None:
        print(f"no build/posters/{name}*_poster.png: run tools/posters/guides.py {name} first")
        return 1
    ours = Image.open(poster).convert("RGB")
    ours.thumbnail((1800, 1800))
    rows = [ours]
    for a, b in pairs:
        pages = [Image.open(REF / f"Manual-page-{n}.jpg").convert("RGB") for n in (a, b)]
        h = 560
        pages = [p.resize((int(p.width * h / p.height), h)) for p in pages]
        row = Image.new("RGB", (sum(p.width for p in pages), h), "white")
        x = 0
        for p in pages:
            row.paste(p, (x, 0))
            x += p.width
        rows.append(row)
    out = Image.new("RGB", (max(r.width for r in rows), sum(r.height + 20 for r in rows)), (40, 40, 40))
    y = 0
    for r in rows:
        out.paste(r, (0, y))
        y += r.height + 20
    target = REPO / "build/posters" / f"compare_{name}.jpg"
    out.save(target, quality=85)
    print(target)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
