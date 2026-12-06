// dte:A4
package io.github.bubba8587.shared.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** A mob's timeline as text: sampled state rows plus scripted player actions (specs/mob-behavior.md "Tracing"). */
public final class MobTrace {
	private final Report report;
	private final List<List<String>> rows = new ArrayList<>();
	private final GameTestHelper helper;
	private final Mob mob;
	private final Player player;

	private MobTrace(GameTestHelper helper, String name, String scene, Mob mob, Player player) {
		this.helper = helper;
		this.mob = mob;
		this.player = player;
		this.report = Report.named(name).line(scene).blank();
	}

	/** Samples the mob every {@code every} ticks for the whole test; call {@link #write()} when the scene ends. */
	public static MobTrace start(GameTestHelper helper, String name, String scene, Mob mob, Player player, int every) {
		MobTrace trace = new MobTrace(helper, name, scene, mob, player);
		helper.onEachTick(() -> {
			if (helper.getTick() % every == 0) {
				trace.sample();
			}
		});
		return trace;
	}

	/** Runs a scripted player action at a test tick and marks it on the timeline. */
	public MobTrace at(long tick, String action, Runnable run) {
		helper.runAtTickTime(tick, () -> {
			run.run();
			rows.add(List.of(Long.toString(helper.getTick()), "**" + action + "**", "", "", "", "", ""));
		});
		return this;
	}

	/** Marks something that just happened on the timeline, at the current tick. */
	public void note(String what) {
		rows.add(List.of(Long.toString(helper.getTick()), "**" + what + "**", "", "", "", "", ""));
	}

	private void sample() {
		Vec3 at = helper.relativeVec(mob.position());
		LivingEntity target = mob.getTarget();
		rows.add(List.of(Long.toString(helper.getTick()),
				mob.isAlive() ? minds(mob).replace("\n", "<br>").replace("|", "/") : "dead",
				goals(mob),
				String.format(Locale.ROOT, "%.1f %.1f %.1f", at.x, at.y, at.z),
				target == null ? "-" : target.getType().toShortString(),
				player == null ? "-" : Report.num(mob.distanceTo(player)),
				mob.getNavigation().isDone() ? "done" : "moving"));
	}

	private static String goals(Mob mob) {
		return String.join(", ", ((io.github.bubba8587.shared.test.mixin.MobAccessor) mob).sharedTest$goals().getAvailableGoals().stream()
				.filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList());
	}

	/** Every tracked mind of the mob, from whichever of our mods made it. */
	public static String minds(Object mob) {
		StringBuilder out = new StringBuilder();
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			String id = mod.getMetadata().getId();
			if (!id.startsWith("bubbas_") || id.endsWith("-test")) {
				continue;
			}
			Object share = FabricLoader.getInstance().getObjectShare().get(id + ":minds");
			if (share instanceof Function<?, ?> f) {
				@SuppressWarnings("unchecked")
				String text = ((Function<Object, String>) f).apply(mob);
				if (!text.isEmpty()) {
					out.append(out.isEmpty() ? "" : "\n").append(text);
				}
			}
		}
		return out.isEmpty() ? "(no tracked mind)" : out.toString();
	}

	public void write() {
		report.table(List.of("Tick", "Mind", "Running goals", "Where (test coords)", "Target", "To player", "Path"), rows);
		report.write();
	}
}
