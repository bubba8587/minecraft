# dte:A3
"""The headless browser the field guide renderers drive (specs/posters.md, "Field guides")."""
from __future__ import annotations

import glob
import os
import shutil
from functools import lru_cache


@lru_cache(maxsize=1)
def chrome() -> str:
    """Path to Chrome or Chromium: $CHROME, then the usual names on PATH, Playwright's bundled Chromium, Windows installs."""
    if os.environ.get("CHROME"):
        return os.environ["CHROME"]
    for name in ("google-chrome", "google-chrome-stable", "chromium", "chromium-browser", "chrome"):
        found = shutil.which(name)
        if found:
            return found
    candidates = glob.glob("/opt/pw-browsers/chromium-*/chrome-linux*/chrome") + glob.glob(
        os.path.expanduser("~/.cache/ms-playwright/chromium-*/chrome-linux*/chrome"))
    for env in ("PROGRAMFILES", "PROGRAMFILES(X86)", "LOCALAPPDATA"):
        base = os.environ.get(env)
        if base:
            candidates.append(os.path.join(base, "Google", "Chrome", "Application", "chrome.exe"))
    for path in candidates:
        if os.path.isfile(path):
            return path
    raise SystemExit("no Chrome or Chromium found: install one, or set CHROME to its path")
