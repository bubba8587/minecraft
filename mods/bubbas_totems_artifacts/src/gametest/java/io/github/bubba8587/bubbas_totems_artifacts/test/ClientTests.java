// dte:A4,C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.server.packs.repository.PackRepository;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Picks which client game tests (or parts of one) run: `./gradlew :bubbas_totems_artifacts:runClientGameTest
 * -PclientTests=talisman,warding` runs only those; without the property everything runs (CI). Names: talisman, warding, wardlinks, wardcastle, runes, totems, statues, crypts (needs -PwithMobs), relics, northwind, clearskies, beginning, beginningsky, gatesnatural, echo; beginningcinema only when named.
 * specs/quality.md, Speed.
 */
public final class ClientTests {
	private static final String PACK_32X = "bubbas_totems_artifacts:bubbas_totems_artifacts_32x";
	private static final Set<String> ONLY = Arrays.stream(System.getProperty("bubba.clientTests", "").split(","))
			.map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());

	private ClientTests() {
	}

	/** Whether the client test (or part) with this name should run. */
	public static boolean run(String name) {
		return ONLY.isEmpty() || ONLY.contains(name);
	}

	/** Whether this part was named in -PclientTests (parts that never run in the full suite). */
	public static boolean named(String name) {
		return ONLY.contains(name);
	}

	/** Turns the mod's built-in 32x pack on or off and waits for the reload. */
	public static void setPack32x(ClientGameTestContext context, boolean on) {
		setPack(context, PACK_32X, on);
	}

	/** Turns a resource pack on or off and waits for the reload. */
	@SuppressWarnings("UnstableApiUsage")
	public static void setPack(ClientGameTestContext context, String id, boolean on) {
		boolean changed = context.computeOnClient(mc -> {
			PackRepository repo = mc.getResourcePackRepository();
			if (!repo.getAvailableIds().contains(id)) {
				throw new AssertionError("no resource pack " + id + "; available: " + repo.getAvailableIds());
			}
			if (repo.getSelectedIds().contains(id) == on) {
				return false;
			}
			if (on) {
				repo.addPack(id);
			} else {
				repo.removePack(id);
			}
			mc.options.updateResourcePacks(repo);
			return true;
		});
		if (changed) {
			context.waitTicks(2);
			context.waitFor(mc -> mc.gui.overlay() == null, 1200);
			context.waitTicks(5);
		}
	}
}
