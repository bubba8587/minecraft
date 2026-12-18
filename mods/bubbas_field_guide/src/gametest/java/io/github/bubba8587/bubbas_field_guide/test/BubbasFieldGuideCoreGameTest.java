package io.github.bubba8587.bubbas_field_guide.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_field_guide.book.PageIndex;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerAdvancementManager;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

// Core server game tests (test-lite, specs/quality.md "Test suites"): run by ./gradlew :bubbas_field_guide:build. Keep this
// to a small smoke set, one test per main mechanic; everything else goes in milestone classes listed under
// "bubba-milestone-gametest" in fabric.mod.json, with one-line objectives in the mod's spec.
public class BubbasFieldGuideCoreGameTest {
	/** Unlocks: every advancement a page names is on the server, ours and the other mods' alike. */
	@GameTest
	public void everyUnlockAdvancementExists(GameTestHelper helper) {
		ServerAdvancementManager advancements = helper.getLevel().getServer().getAdvancements();
		List<String> missing = new ArrayList<>();
		for (PageIndex.Page page : PageIndex.load().pages().values()) {
			for (Identifier id : page.unlock().any()) {
				if (advancements.get(id) == null) {
					missing.add("p." + page.number() + " " + id);
				}
			}
		}
		helper.assertTrue(missing.isEmpty(), "unlock advancements that don't exist: " + missing);
		helper.succeed();
	}

	@GameTest
	public void grantingAnAdvancementUnlocksItsPage(GameTestHelper helper) {
		new UnlockGameTest().grantingAnAdvancementUnlocksItsPage(helper);
	}
}
