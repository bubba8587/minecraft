// dte:B15
package io.github.bubba8587.bubbas_wanderings.compat;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.site.RuneLink;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Rune patterns through Totems & Artifacts' api/RuneCarvings. */
public final class TotemsRunes implements RuneLink.Carvings {
	/** Lit runes still to vanish. */
	private record Vanish(ServerLevel level, List<RuneCarvings.Face> faces, long due) {
	}

	private final List<Vanish> pending = new ArrayList<>();

	@Override
	public void register() {
		RuneCarvings.CARVED.register((level, player, pos, face) -> Sites.runeCarved(level, pos, face));
		ServerTickEvents.END_LEVEL_TICK.register(this::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			pending.forEach(TotemsRunes::vanish);
			pending.clear();
		});
	}

	@Override
	public int runes() {
		return RuneCarvings.RUNES;
	}

	@Override
	public int at(Level level, BlockPos pos, Direction face) {
		return RuneCarvings.at(level, pos, face);
	}

	@Override
	public boolean carvable(BlockGetter level, BlockPos pos) {
		return RuneCarvings.carvable(level, pos);
	}

	@Override
	public void carve(ChunkAccess chunk, BlockPos pos, Direction face, int rune) {
		RuneCarvings.carve(chunk, pos, face, rune);
	}

	@Override
	public void glowAndVanish(ServerLevel level, BlockPos centre, Direction face, BlockPos toward) {
		List<RuneCarvings.Face> faces = new ArrayList<>();
		for (RuneCarvings.Face f : RuneCarvings.near(level, centre, WanderingsTuning.RUNE_ROW_MAX)) {
			if (f.face() == face) {
				RuneCarvings.light(level, f.pos(), face, true, toward);
				faces.add(f);
			}
		}
		pending.add(new Vanish(level, faces, level.getGameTime() + WanderingsTuning.RUNE_GLOW_TICKS));
	}

	private void tick(ServerLevel level) {
		if (pending.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		pending.removeIf(v -> {
			if (v.level() != level || v.due() > now) {
				return false;
			}
			vanish(v);
			return true;
		});
	}

	private static void vanish(Vanish v) {
		for (RuneCarvings.Face f : v.faces()) {
			RuneCarvings.carve(v.level(), f.pos(), f.face(), -1);
			BlockPos front = f.pos().relative(f.face());
			v.level().sendParticles(ParticleTypes.END_ROD, front.getX() + 0.5 - f.face().getStepX() * 0.45, front.getY() + 0.5, front.getZ() + 0.5 - f.face().getStepZ() * 0.45,
					WanderingsTuning.RUNE_VANISH_PARTICLES, 0.2, 0.2, 0.2, 0.01);
		}
	}
}
