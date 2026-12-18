#!/usr/bin/env python3
# dte:B16
"""Vanilla's textures for the texture scripts, read from the Minecraft client jar Loom already downloaded.

  import vanilla_jar; img = vanilla_jar.open_image("textures/item/lead.png")   # RGBA image; the path may be a suffix

Jars, first that has the file: Loom's global cache `$GRADLE_USER_HOME/caches/fabric-loom/<minecraft_version>/
minecraft-client.jar` (GRADLE_USER_HOME defaults to ~/.gradle), then any `minecraft-clientOnly-*.jar` in this
checkout's `.gradle/loom-cache/` (absent in a fresh worktree). Any mod build (`./gradlew :<mod>:build`) fills them.
"""
import functools
import io
import os
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent


def minecraft_version():
	for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines():
		key, sep, value = line.partition("=")
		if sep and key.strip() == "minecraft_version":
			return value.strip()
	raise RuntimeError("no minecraft_version in gradle.properties")


def client_jars():
	gradle_home = Path(os.environ.get("GRADLE_USER_HOME") or Path.home() / ".gradle")
	jar = gradle_home / "caches" / "fabric-loom" / minecraft_version() / "minecraft-client.jar"
	if jar.is_file():
		yield jar
	yield from sorted((ROOT / ".gradle" / "loom-cache").rglob("minecraft-clientOnly-*.jar"))


@functools.lru_cache(maxsize=None)
def _open(jar):
	"""A jar opened once per process (reading the central directory of a client jar takes about 0.3 s)."""
	zf = zipfile.ZipFile(jar)
	return zf, zf.namelist()


def read_bytes(suffix):
	"""The bytes of the first jar entry ending in suffix ("textures/item/lead.png")."""
	searched = []
	for jar in client_jars():
		searched.append(str(jar))
		zf, names = _open(jar)
		for name in names:
			if name.endswith(suffix):
				return zf.read(name)
	raise FileNotFoundError(f"vanilla {suffix} not found in {searched or 'any Minecraft client jar'}; build any mod once")


def open_image(suffix):
	return Image.open(io.BytesIO(read_bytes(suffix))).convert("RGBA")
