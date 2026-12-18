#!/usr/bin/env python3
# dte:A2,A4,B12,A1,B16
"""Create a new Fabric mod under mods/<modid>/, wired into the shared build with game tests.

  python3 tools/new-mod.py <modid> "<Display Name>" [--description "..."]

modid: lowercase letters, digits and underscores, 2-64 chars, starting with a letter.
Then: ./gradlew :<modid>:build
"""
import argparse, json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
AUTHOR = "bubba8587"            # specs/build.md
GROUP = "io.github.bubba8587"   # specs/build.md
LICENSE = "MIT"                 # B12 mitLicense
REPO = "https://github.com/bubba8587/minecraft"
CONTACT = {"homepage": REPO, "sources": REPO, "issues": f"{REPO}/issues"}
# Mod Menu: every mod of ours listed under one parent entry (checked by tools/mod-metadata.py).
MODMENU_PARENT = {
    "id": "bubbas_mods",
    "name": "Bubba's Mods",
    "description": "Mods by bubba8587: reworked mobs, beacons and mining, totems and artifacts, infused gems and more.",
}


def camel(modid):
    return "".join(p.capitalize() for p in modid.split("_"))


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def default_java_version():
    for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines():
        if line.startswith("java_version="):
            return line.split("=", 1)[1].strip()
    return "25"


def default_resource_pack_format():
    meta = ROOT / "resourcepacks" / "bubbas_32x" / "pack.mcmeta"
    if meta.is_file():
        p = json.loads(meta.read_text(encoding="utf-8")).get("pack", {})
        return p.get("min_format", 97), p.get("max_format", 97)
    return 97, 97


def main(argv):
    parser = argparse.ArgumentParser(description="Create a new Fabric mod under mods/<modid>/.")
    parser.add_argument("modid")
    parser.add_argument("name")
    parser.add_argument("--description", default="")
    args = parser.parse_args(argv)
    modid, name, desc = args.modid, args.name, args.description
    if not re.fullmatch(r"[a-z][a-z0-9_]{1,63}", modid):
        sys.exit("modid must be lowercase letters, digits, underscores; start with a letter; 2-64 chars")
    d = ROOT / "mods" / modid
    if d.exists():
        sys.exit(f"{d} already exists")
    pkg = f"{GROUP}.{modid}"
    pdir = pkg.replace(".", "/")
    cls = camel(modid)
    java_ver = default_java_version()
    min_fmt, max_fmt = default_resource_pack_format()

    write(d / "build.gradle", "plugins {\n\tid 'net.fabricmc.fabric-loom'\n}\napply from: rootProject.file('gradle/fabric-mod.gradle')\n\ndependencies {\n\t// Extra mod dependencies go here; see docs/knowledge/libraries/README.md.\n}\n")
    write(d / "gradle.properties", f"mod_id={modid}\nmod_version=0.1.0\nmaven_group={GROUP}\n"
          "# Modrinth (specs/releasing.md). modrinth_project stays unset until the owner clears this mod (B14).\n#modrinth_project=\n")
    # The Modrinth page body and the version notes (specs/releasing.md), written for players from the player docs.
    write(d / "MODRINTH.md", f"# {name}\n\n{desc}\n")
    write(d / "CHANGELOG.md", f"# Changelog\n\n## 0.1.0\n\n- First release.\n")

    fmj = {
        "schemaVersion": 1, "id": "${mod_id}", "version": "${version}", "name": name,
        "description": desc, "authors": [AUTHOR], "license": LICENSE, "contact": CONTACT,
        "icon": f"assets/{modid}/icon.png", "environment": "*",
        "entrypoints": {"main": [f"{pkg}.{cls}"], "client": [f"{pkg}.client.{cls}Client"]},
        "mixins": [f"{modid}.mixins.json", {"config": f"{modid}.client.mixins.json", "environment": "client"}],
        "depends": {"fabricloader": ">=${loader_version}", "minecraft": "${minecraft_dependency}",
                    "java": ">=${java_version}", "fabric-api": "*"},
        "custom": {"modmenu": {"parent": MODMENU_PARENT}},
    }
    write(d / "src/main/resources/fabric.mod.json", json.dumps(fmj, indent="\t") + "\n")
    for env, src in (("", "main"), (".client", "client")):
        mixin = {"required": True, "package": f"{pkg}{env}.mixin", "compatibilityLevel": f"JAVA_{java_ver}",
                 "mixins" if not env else "client": [], "injectors": {"defaultRequire": 1}}
        write(d / f"src/{src}/resources/{modid}{env}.mixins.json", json.dumps(mixin, indent="\t") + "\n")
    write(d / f"src/main/resources/assets/{modid}/lang/en_us.json", "{\n}\n")
    # B16 textures16and32: the 32x set's source folder; it ships in the combined pack resourcepacks/bubbas_32x, not
    # the jar, and test runs register it as a built-in pack (specs/textures.md).
    rp = {"pack": {"description": f"{name} 32x textures (Faithful style)", "min_format": min_fmt, "max_format": max_fmt}}
    write(d / f"src/main/resources/resourcepacks/{modid}_32x/pack.mcmeta", json.dumps(rp, indent=2) + "\n")
    (d / f"src/main/resources/resourcepacks/{modid}_32x/assets/{modid}/textures").mkdir(parents=True, exist_ok=True)
    (d / f"src/main/resources/assets/{modid}/textures").mkdir(parents=True, exist_ok=True)

    write(d / f"src/main/java/{pdir}/{cls}.java", f"""package {pkg};

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class {cls} implements ModInitializer {{
	public static final String MOD_ID = "{modid}";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {{
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}}

	@Override
	public void onInitialize() {{
	}}
}}
""")
    write(d / f"src/client/java/{pdir}/client/{cls}Client.java", f"""package {pkg}.client;

import net.fabricmc.api.ClientModInitializer;

public class {cls}Client implements ClientModInitializer {{
	@Override
	public void onInitializeClient() {{
	}}
}}
""")
    tpkg = f"{pkg}.test"
    tfmj = {"schemaVersion": 1, "id": f"{modid}-test", "version": "1.0.0", "name": f"{name} Tests",
            "environment": "*", "entrypoints": {
                # Test-lite (specs/quality.md, "Test suites"): core smoke tests run every build; milestone test
                # classes go in "bubba-milestone-gametest", run only with -PmilestoneTests.
                "fabric-gametest": [f"{tpkg}.{cls}CoreGameTest"],
                "bubba-milestone-gametest": [],
                "bubba-report-gametest": [f"{tpkg}.{cls}Reports"],
                "fabric-client-gametest": [f"{tpkg}.{cls}ClientGameTest"]}}
    write(d / "src/gametest/resources/fabric.mod.json", json.dumps(tfmj, indent="\t") + "\n")
    write(d / f"src/gametest/java/{pdir}/test/{cls}CoreGameTest.java", f"""package {tpkg};

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

// Core server game tests (test-lite, specs/quality.md "Test suites"): run by ./gradlew :{modid}:build. Keep this
// to a small smoke set, one test per main mechanic; everything else goes in milestone classes listed under
// "bubba-milestone-gametest" in fabric.mod.json, with one-line objectives in the mod's spec.
public class {cls}CoreGameTest {{
	@GameTest
	public void worldWorks(GameTestHelper helper) {{
		helper.setBlock(1, 1, 1, Blocks.STONE);
		helper.assertBlockPresent(Blocks.STONE, 1, 1, 1);
		helper.succeed();
	}}
}}
""")
    write(d / f"src/gametest/java/{pdir}/test/{cls}ClientGameTest.java", f"""package {tpkg};

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

// Client game test: ./gradlew :{modid}:runClientGameTest. Screenshots go to build/run/clientGameTest/screenshots/.
@SuppressWarnings("UnstableApiUsage")
public class {cls}ClientGameTest implements FabricClientGameTest {{
	@Override
	public void runTest(ClientGameTestContext context) {{
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {{
			singleplayer.getConnection().waitForChunksRender();
			context.takeScreenshot("{modid}-world");
		}}
	}}
}}
""")
    write(d / f"src/main/java/{pdir}/{cls}Tuning.java", f"""package {pkg};

/** Every number the owner tunes by playing. */
public final class {cls}Tuning {{
	private {cls}Tuning() {{
	}}
}}
""")
    write(d / f"src/gametest/java/{pdir}/test/{cls}Reports.java", f"""package {tpkg};

import java.util.List;

import io.github.bubba8587.shared.test.Report;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: numbers next to vanilla's, as text (python3 tools/report.py {modid}). */
public class {cls}Reports {{
	@GameTest
	public void tuning(GameTestHelper helper) {{
		Report.named("{modid}-tuning").line("What {name}'s numbers come to, next to vanilla's.").blank()
				.table(List.of("What", "Ours (vanilla, multiple)"), List.of()).write();
		helper.succeed();
	}}
}}
""")
    spec = ROOT / "specs" / (modid.removeprefix("bubbas_").replace("_", "-") + ".md")
    if not spec.exists():
        write(spec, f"""<!-- dte:B22 -->
<!-- covers: mods/{modid}/* -->
# {name} (spec)

**Status: started.** Mod id `{modid}`. One paragraph: what it adds for players and why.

## Owner's rules

The owner's words, quoted, each with what it fixes. Rules that are numbers become tests (`docs/process/tuning.md`).

## How it works

What the player sees, part by part. Every number lives in `{cls}Tuning`; tables come from `python3 tools/report.py {modid}` between report markers, never typed by hand.

## Not vanilla, and why

## Builder's choices

## Milestone test objectives

## Open
""")
    print(f"created mods/{modid}/ ({pkg}) and {spec}")
    print(f"next: add assets/{modid}/icon.png (made by a person, not AI), then ./gradlew :{modid}:build")


if __name__ == "__main__":
    main(sys.argv[1:])
