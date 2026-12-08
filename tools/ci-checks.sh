#!/usr/bin/env bash
# dte:A2
# CI's quick checks in one place (.github/workflows/build.yml and the wrap-up skill both run this): every
# generated-file and lint check that runs before the Gradle build. Fails on the first one that fails.
set -e
cd "$(dirname "$0")/.."
run() { echo "== $*"; "$@"; }
run python3 tools/texcheck.py
run python3 tools/vanilla-lint.py --check
run python3 tools/one-mod-set.py
run python3 tools/recipe-unlocks.py --check
run python3 tools/advancements.py --check
run python3 tools/gem-balance.py --check
run python3 tools/posters/copytext.py
run python3 tools/docs-check.py
