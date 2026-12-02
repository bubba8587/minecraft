---
name: look
description: See what something looks like in Minecraft (a block, model, mob pose, item icon, GUI, particle, texture at 16x and 32x) with a client game test screenshot, or compare texture variants on one contact sheet without starting the game. Use after any visible change, and before telling the owner something looks right.
---

# Look at it

A client boot costs 25-60 s, so look only at what changed, and never boot a client to learn a number (that's a report: `specs/quality.md`, "Which test").

## Textures and icons: no game needed

`python3 tools/art-sheet.py <out.png> variant1.png variant2.png ... --ref vanilla=<path> --bg grass` puts every candidate side by side with its references at 1x, 2x and enlarged, on light, dark and grass backgrounds. Vanilla textures are under `build/mcsrc/26.3/assets/minecraft/textures/` (`python3 tools/mcsrc.py` unpacks them). `--pairs` shows each `X_16.png` beside its `X_32.png` (B16: every texture ships at both). Read the PNG. When the owner is choosing art, give them one sheet with 3-4 variants and your pick, not one candidate per round.

## In the game: one client part

1. Find the part: each mod's `ClientTests` helper lists the names its client tests answer to (`grep -rn "ClientTests.wants\|clientTests" mods/<mod>/src/gametest`); `specs/quality.md` ("Client test parts") lists them too.
2. Run only that part. In the cloud:
   `xvfb-run -a -s "-screen 0 1280x720x24 +extension GLX +render -noreset" ./gradlew :<mod>:runClientGameTest -PclientTests=<part>`
   (needs `tools/container-setup.sh` once: Xvfb and software Vulkan). On the owner's PC, the same without `xvfb-run`.
3. Screenshots land in `mods/<mod>/build/run/clientGameTest/screenshots/`. Read each PNG. Check: floating or sinking, clipping, wrong facing, missing or purple-black textures, offsets, and the 32x shot as well as the 16x.
4. Need another angle or a closer shot? Add it to that part's test (more than one angle when shape matters), not a new part.
5. Delete your copies of screenshots once you've looked (the folder is wiped each run anyway); list what you looked at in your report so the orchestrator can look too.
