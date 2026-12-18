package io.github.bubba8587.bubbas_field_guide.test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import io.github.bubba8587.bubbas_field_guide.book.PageIndex;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports (python3 tools/report.py bubbas_field_guide). */
public class BubbasFieldGuideReports {
	/** Every page with what unlocks it: the running order's words beside the advancements that do it. */
	@GameTest
	public void pages(GameTestHelper helper) {
		var server = helper.getLevel().getServer().getAdvancements();
		List<List<String>> rows = new ArrayList<>();
		for (PageIndex.Page page : PageIndex.load().pages().values()) {
			String by;
			if (page.unlock().always()) {
				by = "always";
			} else {
				String names = page.unlock().any().stream().map(id -> name(server.get(id), id)).collect(Collectors.joining(", "));
				by = page.unlock().count() > 1 ? page.unlock().count() + " of: " + names : names;
			}
			rows.add(List.of(Integer.toString(page.number()), page.what(), page.unlockText(), by));
		}
		Report.named("bubbas_field_guide-pages").line("Each page of the in-game book and what opens it (any one listed, unless a count is given).")
				.blank().table(List.of("Page", "What", "Running order says", "Opened by"), rows).write();
		helper.succeed();
	}

	/** An advancement as a player knows it: its title, or for one with no display its id. */
	private static String name(AdvancementHolder holder, Identifier id) {
		if (holder == null) {
			return "MISSING " + id;
		}
		return holder.value().display().map(d -> "\"" + d.title().getString() + "\"").orElse("`" + id + "`");
	}
}
