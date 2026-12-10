#!/usr/bin/env python3
# dte:A2
"""Every test the flaky-test log has ever named says why it fails, not only what (specs/quality.md, "A failure says why").

Reads the test names in specs/quality.md ("Flaky tests") and specs/quality/test-isolation.md, finds each test method in
the mods' game tests (following a one-line delegation to another method), and fails on any assertion or fail() whose
message is a bare string with no state joined to it.

  python3 tools/flaky-messages.py          # check (CI)
  python3 tools/flaky-messages.py --list   # the tests it checks
"""
import glob
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DOCS = [ROOT / "specs/quality.md", ROOT / "specs/quality/test-isolation.md"]


def names():
    found = set()
    for doc in DOCS:
        text = doc.read_text()
        if doc.name == "quality.md":
            start = text.find("## Flaky tests")
            end = text.find("\n## ", start + 1)
            text = text[start:end]
        for tok in re.findall(r"`([^`\s]+)`", text):
            tok = tok.split(".")[-1]
            if re.fullmatch(r"[a-z][a-z0-9]*(_[a-z0-9]+)+", tok):
                parts = tok.split("_")
                tok = parts[0] + "".join(p.title() for p in parts[1:])
            if re.fullmatch(r"[a-z][A-Za-z0-9]{6,}", tok):
                found.add(tok)
    return found


def sources():
    out = {}
    for f in glob.glob(str(ROOT / "mods/*/src/gametest/java/**/*.java"), recursive=True):
        out[f] = Path(f).read_text()
    return out


def body(text, name):
    m = re.search(r"void " + re.escape(name) + r"\(GameTestHelper[^)]*\)\s*\{", text)
    if not m:
        return None, 0
    i = j = m.end()
    depth = 1
    while depth and j < len(text):
        depth += {"{": 1, "}": -1}.get(text[j], 0)
        j += 1
    return text[i:j], text[:i].count("\n") + 1


BARE = re.compile(r'(?:assert(?:True|False)\((?:[^;]*?),\s*|\.fail\()("(?:[^"\\]|\\.)*")\s*\)\s*;', re.S)


def main():
    files = sources()
    todo = sorted(names())
    seen = set()
    checked = []
    faults = []
    while todo:
        name = todo.pop()
        if name in seen:
            continue
        seen.add(name)
        for f, text in files.items():
            b, line0 = body(text, name)
            if b is None:
                continue
            checked.append(f"{Path(f).name}:{line0} {name}")
            d = re.fullmatch(r"\s*(?:new \w+\(\)\.|\w+\.)?(\w+)\(helper[^;]*\);\s*\}", b)
            if d and d.group(1) != name:
                todo.append(d.group(1))
            for m in BARE.finditer(b):
                faults.append(f"{Path(f).relative_to(ROOT) if Path(f).is_absolute() else f}:{line0 + b[:m.start()].count(chr(10))}: {name}: bare message {m.group(1)}")
    if "--list" in sys.argv:
        print("\n".join(sorted(checked)))
        return 0
    if faults:
        print("Flaky tests must say why they fail: join the state to these messages (specs/quality.md, \"A failure says why\"):")
        print("\n".join(faults))
        return 1
    print(f"OK: {len(checked)} flaky-listed tests say why")
    return 0


if __name__ == "__main__":
    sys.exit(main())
