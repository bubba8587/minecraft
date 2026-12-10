#!/usr/bin/env python3
# dte:B17,A4
"""Flags mob AI and world code shaped like a known mistake: hand-rolled versions of vanilla systems and mob minds
without a way out (specs/mob-behavior.md, specs/vanilla-subsystems.md).

    python3 tools/vanilla-lint.py               every hit, then a count per rule
    python3 tools/vanilla-lint.py --check       exit 1 if any file has more hits of a rule than the baseline (CI)
    python3 tools/vanilla-lint.py --baseline    rewrite tools/vanilla-lint-baseline.txt from today's hits

The baseline is a ratchet: old hits are listed for fixing, new code can't add any; fixing one lowers the baseline
(run --baseline and commit it). A hit that is right on purpose is explained in its spec under a "Not vanilla, and why"
heading, in a bullet whose first code name in backticks is the code (`Class` or `Class.method`) and which names the rule
(`random-spot`); the lint then skips that rule there (spec_exceptions below).

Shapes that look like a hit but are not one are skipped, each for a stated reason (NOT_A_HIT below).
"""
import os
import re
import sys
from collections import Counter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BASELINE = os.path.join(ROOT, "tools", "vanilla-lint-baseline.txt")
SKIP_PATH = re.compile(r"/(client|worldgen|structure|datagen|mixin/client)/|Design|Piece|Builder\.java|Feature|Template")
SPAWN_PATH = re.compile(r"Spawning|Spawner|Gifts|Sites?\.java|Placement")

RULES = {
	"phases": "a state enum in a mind that doesn't use Phases (every state needs a limit and a fallback)",
	"life-flag": "a boolean that switches a behaviour off for the mob's life (use a timed state)",
	"instant-turn": "setYRot and setYHeadRot written together: turn through the look/move controls",
	"player-loop": "a loop over level.players() with a distance check: use getNearbyPlayers / getNearestPlayer with TargetingConditions",
	"player-filter": "creative/spectator checked by hand: use TargetingConditions or EntitySelector",
	"block-scan": "nested x/y/z loops: use BlockPos.withinManhattan/spiralAround or findBlocksInBoxByManhattanDistance",
	"random-spot": "a random angle or offset for a place to go: use LandRandomPos / DefaultRandomPos",
	"repath": "re-pathing whenever the path is done, with no give-up: use Attempts",
	"neg-coord": "a command coordinate written \"%d.5\": below 0 it lands a block off (-3 gives -3.5, not -2.5); format a double with %.2f",
	"render-distance": "renderDistance().set( with no broadcastOptions() after it in the same block: the server keeps sending chunks for the old distance",
	"late-attachment": "an AttachmentType its mod's registry/ModAttachments.java doesn't name: registered too late, saved worlds drop it on load",
	"jdk-random": "java.util.Random in mod code: use RandomSource (RandomSource.create(seed); Util.shuffle for shuffles)",
	"noise-column-block": "a NoiseColumn block used without a null check: since 26.4 getBlock returns null for solid ground; use isSolid/isEmpty, or check for null",
	"command-arg": "a Brigadier argument type or a bare lambda as a command suggestion: 26.4 refuses both when the server starts; use net.minecraft.commands.arguments.*Argument and SuggestLiteralString or ServerOnlyCustomSuggestion",
	"shadow-collection-mutate": "a mixin adds to or removes from a vanilla static collection it shadows: vanilla can make it immutable in any release (26.4's FogRenderer did); mark it @Mutable and assign a new copy",
	"test-walls": "a server game test builds a camp, trader post or crypt yard without checking it stays inside the test's barrier walls: wrap the build in TestWalls.inside (specs/quality/test-isolation.md)",
	"light-wait":"a game test reads light with no SettledLight.now in its file: the light thread can lag hundreds of ticks, so wait for it, not for a tick (specs/quality.md)",
}

STATE_ENUM = re.compile(r"\benum \w*(State|Phase|Task|Job|Stage|Plan|Step)\b")
LIFE_FLAG = re.compile(r"\bprivate (static )?(final )?(boolean|Set<\w+>) (done|finished|gaveUp|givenUp|retired|exhausted)\b")
PLAYER_LOOP = re.compile(r"for \((final )?(Server)?Player \w+ : [^)]*players\(\)\)")
FOR_XYZ = re.compile(r"for \(int (d|o)?[xyz]\w* = -")
RANDOM_SPOT = re.compile(r"nextDouble\(\) \* (Math\.PI \* 2|Mth\.TWO_PI|2(\.0)? \* Math\.PI)|nextFloat\(\) \* (Math\.PI \* 2|Mth\.TWO_PI|2(\.0)?F? \* (float\) )?Math\.PI)")
REPATH = re.compile(r"getNavigation\(\)\.isDone\(\) \|\|")
NEG_COORD = re.compile(r"%d\.\d")
SHADOW_COLLECTION = re.compile(r"\bstatic (?:final )?(?:java\.util\.)?(?:List|Map|Set|Collection|Deque)<.*>\s+(\w+);")
RENDER_DISTANCE = re.compile(r"renderDistance\(\)\.set\(")
JDK_RANDOM = re.compile(r"new (java\.util\.)?Random\(|\bjava\.util\.Random\b|^import java\.util\.Random;")
NOISE_COLUMN_BLOCK = re.compile(r"\b\w*[cC]olumn\.getBlock\([^)]*\)\.")
COMMAND_ARG = re.compile(r"\b(Integer|Long|Double|Float|Bool|String)ArgumentType\.(integer|longArg|doubleArg|floatArg|bool|word|string|greedyString)\(|\.suggests\((\(\w+, \w+\) ->|[\w.]+::)")
TEST_BUILD = re.compile(r"\b(CampCommand|TraderPostCommand|GraveyardCommand|SpiderCommand)\.build\(")
LIGHT_READ = re.compile(r"\.(canSeeSky|getBrightness|getRawBrightness|getMaxLocalRawBrightness)\(|\binCave\(")

# Shapes the rules would flag that are not the mistake they describe, and why.
NOT_A_HIT = {
	"worldgen": "block-scan and random-spot in structure and world generation: nested loops there build a shape or sample a "
		"layout and a random heading lays out a piece; neither is a mob searching for or walking to a place",
	"new-entity": "random-spot placing a new entity (snapTo / addFreshEntity nearby): a summon or spawn offset, as vanilla's "
		"own summons pick theirs, not a place for a mob to go",
	"ray": "random-spot as a ray's direction (level.clip nearby): a cast, not a destination",
	"spawn-facing": "instant-turn right after a spawn: the facing a new entity starts with, not a turn",
	"result-enum": "phases for an enum no field holds: the answer a method returns (what a check did), not a state a mob stays in",
	"spec": "a hit its spec explains in a \"Not vanilla, and why\" bullet naming the code and the rule (spec_exceptions)",
	"polled-light": "light-wait for a read polled every tick (succeedWhen / onEachTick) or only printed in a message: "
		"polling is the wait, and a message decides nothing",
}
WORLDGEN = re.compile(r"\bWorldGenLevel\b|\bGenerationContext\b|\bextends (Structure|StructurePiece|\w*Feature)\b")
NEW_ENTITY = re.compile(r"\.snapTo\(|addFreshEntity\(")
RAY = re.compile(r"\.clip\(")
SPAWNED = re.compile(r"addFreshEntity\(|\.snapTo\(|\bspawn\w*\(", re.I)
POLL_CALL = re.compile(r"\b(succeedWhen|onEachTick|succeedOnTickWhen)\s*$")
IN_MESSAGE = re.compile(r"(^\s*\+|\"\s*\+)\s*[\w.()]*?\.(canSeeSky|getBrightness|getRawBrightness|getMaxLocalRawBrightness)\(")


NOT_VANILLA_HEADING = re.compile(r"^(#+)\s.*not vanilla, and why", re.I)
CODE_NAME = re.compile(r"^([A-Z]\w*)(?:\.(\w+))?(?:\(\))?$")


def spec_exceptions():
	"""(class, method or None, rule) for each "Not vanilla, and why" bullet in specs/: its first code name and the rules it names."""
	found = set()
	for dirpath, _, files in os.walk(os.path.join(ROOT, "specs")):
		for f in files:
			if not f.endswith(".md"):
				continue
			level = 0
			bullet = []
			for line in open(os.path.join(dirpath, f), encoding="utf-8").read().split("\n") + ["# end"]:
				heading = re.match(r"^(#+)\s", line)
				starts = heading or line.startswith("- ")
				if starts and bullet:
					ticks = re.findall(r"`([^`]+)`", " ".join(bullet))
					rules = [t for t in ticks if t in RULES]
					names = [m for m in map(CODE_NAME.match, ticks) if m]
					if names and rules:
						found.update((names[0].group(1), names[0].group(2), r) for r in rules)
					bullet = []
				if heading:
					if NOT_VANILLA_HEADING.match(line):
						level = len(heading.group(1))
					elif level and len(heading.group(1)) <= level:
						level = 0
				elif level and line.startswith("- "):
					bullet = [line]
				elif level and bullet and line.strip():
					bullet.append(line)
	return found


def enclosing_method(lines, i):
	"""The name of the method line i sits in, or None."""
	for line in reversed(lines[:i + 1]):
		m = re.match(r"^\t{1,2}(?:[\w<>\[\],.?@]+ )+(\w+)\(", line)
		if m and not line.strip().startswith(("return ", "new ", "else ", "throw ")):
			return m.group(1)
	return None


def polled_lines(lines):
	"""Per line, whether it sits inside the argument list of a polling call (succeedWhen, onEachTick)."""
	stack, out = [], []
	for line in lines:
		code = re.sub(r'"(\\.|[^"\\])*"', '""', line)
		inside = any(stack)
		for k, ch in enumerate(code):
			if ch == "(":
				stack.append(POLL_CALL.search(code[:k]) is not None)
				inside = inside or stack[-1]
			elif ch == ")" and stack:
				stack.pop()
		out.append(inside)
	return out


def broadcast_follows(lines, i):
	"""broadcastOptions() on line i or later in the same block (the lambda or method that set the distance)."""
	depth = 0
	for line in lines[i:]:
		if "broadcastOptions()" in line:
			return True
		depth += line.count("{") - line.count("}")
		if depth < 0 or (depth == 0 and line.rstrip().endswith(");") and "->" in line and "{" not in line):
			return False
	return False


def java_files():
	for mod in sorted(os.listdir(os.path.join(ROOT, "mods"))):
		for part in ("main", "client", "gametest"):
			src = os.path.join(ROOT, "mods", mod, "src", part, "java")
			for dirpath, _, files in os.walk(src):
				for f in files:
					if f.endswith(".java"):
						yield os.path.join(dirpath, f)


def scan(path):
	rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
	if "/src/gametest/" in rel:
		lines = open(path, encoding="utf-8").read().split("\n")
		hits = []
		waits_for_light = "SettledLight.now(" in "\n".join(lines) or "ClientGameTest" in rel
		polled = polled_lines(lines)
		for i, line in enumerate(lines):
			if line.strip().startswith("//"):
				continue
			if LIGHT_READ.search(line) and not waits_for_light and not polled[i] and not IN_MESSAGE.search(line):
				hits.append((rel, i + 1, "light-wait"))
			if NEG_COORD.search(line):
				hits.append((rel, i + 1, "neg-coord"))
			if TEST_BUILD.search(line) and "ClientGameTest" not in rel and not any("TestWalls." in l for l in lines[max(0, i - 1):i + 3]):
				hits.append((rel, i + 1, "test-walls"))
			if RENDER_DISTANCE.search(line) and not broadcast_follows(lines, i):
				hits.append((rel, i + 1, "render-distance"))
		return hits
	lines = open(path, encoding="utf-8").read().split("\n")
	jdk_random = [(rel, i + 1, "jdk-random") for i, line in enumerate(lines)
			if JDK_RANDOM.search(line) and not line.strip().startswith(("//", "*"))]
	jdk_random += [(rel, i + 1, "noise-column-block") for i, line in enumerate(lines)
			if NOISE_COLUMN_BLOCK.search(line) and not line.strip().startswith(("//", "*"))]
	jdk_random += [(rel, i + 1, "command-arg") for i, line in enumerate(lines)
			if COMMAND_ARG.search(line) and not line.strip().startswith(("//", "*"))]
	shadowed = set()
	for i, line in enumerate(lines):
		if line.strip() == "@Shadow":
			for l in lines[i + 1:i + 4]:
				m = SHADOW_COLLECTION.search(l)
				if m:
					shadowed.add(m.group(1))
	for name in shadowed:
		mutate = re.compile(r"\b" + re.escape(name) + r"\.(add|addFirst|addLast|addAll|put|putAll|remove|removeIf|clear|set)\(")
		jdk_random += [(rel, i + 1, "shadow-collection-mutate") for i, line in enumerate(lines)
				if mutate.search(line) and not line.strip().startswith(("//", "*"))]
	if SKIP_PATH.search(rel):
		return jdk_random
	text = "\n".join(lines)
	hits = list(jdk_random)
	ai_file = re.search(r"extends \w*Goal\b|Mind\b|class \w*(Goal|Mind|Lurk|Ai)\b", text) is not None
	worldgen = WORLDGEN.search(text) is not None

	def near(pattern, i, before, after):
		return any(pattern.search(l) for l in lines[max(0, i - before):i + after + 1])

	def hit(i, rule):
		hits.append((rel, i + 1, rule))

	uses_phases = "Phases" in text
	for i, line in enumerate(lines):
		s = line.strip()
		if s.startswith("//") or s.startswith("*"):
			continue
		if STATE_ENUM.search(line) and not uses_phases and not result_enum(text, line) \
				and (ai_file or re.search(r"/(creeper|drowned|spider|enderman|bogged|camp|captain|bosspiglin|golem|undead)/", rel)):
			hit(i, "phases")
		if ai_file and LIFE_FLAG.search(line):
			hit(i, "life-flag")
		if "setYRot(" in line and any("setYHeadRot(" in l for l in lines[max(0, i - 4):i + 5]) and not near(SPAWNED, i, 3, -1):
			hit(i, "instant-turn")
		if PLAYER_LOOP.search(line) and any("distanceTo" in l for l in lines[i:i + 5]):
			hit(i, "player-loop")
		if FOR_XYZ.search(line) and any(FOR_XYZ.search(l) for l in lines[i + 1:i + 3]) and not worldgen:
			hit(i, "block-scan")
		if RANDOM_SPOT.search(line) and not SPAWN_PATH.search(rel) and not worldgen \
				and not near(NEW_ENTITY, i, 6, 6) and not near(RAY, i, 0, 6):
			hit(i, "random-spot")
		if REPATH.search(line) and any("moveTo" in l for l in lines[i:i + 3]):
			hit(i, "repath")
	if ("isSpectator()" in text or "isCreative()" in text) and re.search(r"getNearestPlayer|getEntitiesOfClass\([^,]*Player|players\(\)", text) \
			and "TargetingConditions" not in text and "EntitySelector" not in text:
		for i, line in enumerate(lines):
			if "isSpectator()" in line or "isCreative()" in line:
				hit(i, "player-filter")
				break
	cls = os.path.basename(path)[:-5]
	excepted = [(m, r) for c, m, r in EXCEPTIONS if c == cls]
	return [h for h in hits if not any(r == h[2] and (m is None or m == enclosing_method(lines, h[1] - 1)) for m, r in excepted)]


def result_enum(text, line):
	"""An enum no field holds (no member declared with it, no generic over it): a method's answer, not a state."""
	name = re.search(r"\benum (\w+)", line).group(1)
	field = re.compile(r"^(\t(?:\w+ )*|\s*(?:(?:private|protected|public|static) )+(?:\w+ )*)" + name + r" \w+\s*[;=]", re.M)
	return not field.search(text) and not re.search(r"<[\w<, ?.]*\b" + name + r"\b[\w<>, ?.]*>", text)


EXCEPTIONS = spec_exceptions()

ATTACHMENT = re.compile(r"AttachmentType<.*> (\w+)\s*=\s*AttachmentRegistry\.")


def late_attachments():
	"""Attachment types declared outside registry/ModAttachments.java and not named there as Class.FIELD."""
	hits = []
	homes = {}
	for path in java_files():
		rel = os.path.relpath(path, ROOT).replace(os.sep, "/")
		if rel.endswith("/registry/ModAttachments.java"):
			continue
		mod = rel.split("/")[1]
		for i, line in enumerate(open(path, encoding="utf-8").read().splitlines()):
			m = ATTACHMENT.search(line)
			if not m:
				continue
			if mod not in homes:
				found = [p for p in java_files() if p.replace(os.sep, "/").endswith("/registry/ModAttachments.java")
						and os.path.relpath(p, ROOT).replace(os.sep, "/").split("/")[1] == mod]
				homes[mod] = open(found[0], encoding="utf-8").read() if found else ""
			name = os.path.basename(path)[:-5] + "." + m.group(1)
			if name not in re.split("[^A-Za-z0-9_.]+", homes[mod]):
				hits.append((rel, i + 1, "late-attachment"))
	return hits


def counts(hits):
	return Counter((rel, rule) for rel, _, rule in hits)


def read_baseline():
	base = Counter()
	if os.path.exists(BASELINE):
		for line in open(BASELINE, encoding="utf-8"):
			line = line.strip()
			if line and not line.startswith("#"):
				n, rule, rel = line.split(" ", 2)
				base[(rel, rule)] = int(n)
	return base


def main():
	hits = [h for p in java_files() for h in scan(p)] + late_attachments()
	now = counts(hits)
	if "--baseline" in sys.argv:
		with open(BASELINE, "w", encoding="utf-8") as f:
			f.write("# tools/vanilla-lint.py --baseline: known hits per file and rule (count rule path). Lower it, never raise it.\n")
			for (rel, rule), n in sorted(now.items()):
				f.write(f"{n} {rule} {rel}\n")
		print(f"baseline: {sum(now.values())} hits in {len({r for r, _ in now})} files")
		return 0
	if "--check" in sys.argv:
		base = read_baseline()
		worse = [(k, n, base.get(k, 0)) for k, n in now.items() if n > base.get(k, 0)]
		for (rel, rule), n, b in sorted(worse):
			print(f"{rel}: {rule} {b} -> {n}: {RULES[rule]}")
			for h in hits:
				if h[0] == rel and h[2] == rule:
					print(f"  {h[0]}:{h[1]}")
		better = sum(1 for k, n in base.items() if now.get(k, 0) < n)
		if better:
			print(f"({better} baseline entries are now lower: run --baseline and commit it)")
		print("OK" if not worse else f"{len(worse)} new hit group(s): fix them (specs/mob-behavior.md, specs/vanilla-subsystems.md)")
		return 1 if worse else 0
	for rel, line, rule in hits:
		print(f"{rel}:{line}: {rule}: {RULES[rule]}")
	print()
	for rule, n in Counter(r for _, _, r in hits).most_common():
		print(f"{n:4d} {rule}")
	return 0


if __name__ == "__main__":
	sys.exit(main())
