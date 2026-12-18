#!/usr/bin/env bash
# dte:A2
# CI's quick checks in one place (.github/workflows/build.yml and the wrap-up skill both run this): every
# generated-file and lint check that runs before the Gradle build, and the decision tree's validate (docs/dte.md).
# Fails on the first one that fails.
set -e
cd "$(dirname "$0")/.."
run() { echo "== $*"; "$@"; }
run python3 tools/texcheck.py
run python3 tools/texgen-check.py
run python3 tools/vanilla-lint.py --check
run python3 tools/flaky-messages.py
run python3 tools/one-mod-set.py
run python3 tools/mod-metadata.py
run python3 tools/recipe-unlocks.py --check
run python3 tools/advancements.py --check
run python3 tools/gem-balance.py --check
run python3 tools/posters/copytext.py
run python3 tools/posters/guides.py --links
run python3 tools/docs-check.py
DTE_RING=B run python3 tools/dte.py validate --as B
# Every file cites a leaf, is built to a spec's covers:, or sits under a reason in .dtecoverage (docs/dte.md)
run python3 tools/dte.py coverage --check
