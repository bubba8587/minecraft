// dte:B15
package io.github.bubba8587.bubbas_wanderings.compat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
		List<RuneCarvings.Face> faces = panel(RuneCarvings.near(level, centre, WanderingsTuning.RUNE_ROW_MAX), centre, face);
		if (faces.isEmpty()) {
			return;
		}
		Map<BlockPos, BlockPos> lit = new HashMap<>();
		for (RuneCarvings.Face f : faces) {
			lit.put(f.pos(), toward);
		}
		RuneCarvings.lightAllToSpot(level, face, true, lit);
		pending.add(new Vanish(level, faces, level.getGameTime() + WanderingsTuning.RUNE_GLOW_TICKS));
	}

	@Override
	public void glowAndVanishColumns(ServerLevel level, List<BlockPos> pillars, int reach, BlockPos toward) {
		Map<RuneCarvings.Face, BlockPos> lit = new java.util.LinkedHashMap<>();
		for (BlockPos pillar : pillars) {
			for (RuneCarvings.Face f : RuneCarvings.near(level, pillar, reach)) {
				if (f.face().getAxis().isHorizontal() && f.pos().getX() == pillar.getX() && f.pos().getZ() == pillar.getZ()) {
					lit.put(f, toward);
				}
			}
		}
		if (lit.isEmpty()) {
			return;
		}
		RuneCarvings.lightFacesToSpot(level, true, lit);
		pending.add(new Vanish(level, List.copyOf(lit.keySet()), level.getGameTime() + WanderingsTuning.RUNE_GLOW_TICKS));
	}

	/** The site's own panel: carved faces on this side touching {@code centre} through each other on its plane. */
	static List<RuneCarvings.Face> panel(List<RuneCarvings.Face> near, BlockPos centre, Direction face) {
		Map<BlockPos, RuneCarvings.Face> onSide = new HashMap<>();
		for (RuneCarvings.Face f : near) {
			if (f.face() == face) {
				onSide.put(f.pos(), f);
			}
		}
		List<RuneCarvings.Face> panel = new ArrayList<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		open.add(centre);
		seen.add(centre);
		while (!open.isEmpty()) {
			BlockPos p = open.poll();
			RuneCarvings.Face f = onSide.get(p);
			if (f == null) {
				continue;
			}
			panel.add(f);
			for (Direction d : Direction.values()) {
				BlockPos n = p.relative(d);
				if (d.getAxis() != face.getAxis() && seen.add(n)) {
					open.add(n);
				}
			}
		}
		return panel;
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
		RuneCarvings.clearFaces(v.level(), v.faces());
		for (RuneCarvings.Face f : v.faces()) {
			BlockPos front = f.pos().relative(f.face());
			v.level().sendParticles(ParticleTypes.END_ROD, front.getX() + 0.5 - f.face().getStepX() * 0.45, front.getY() + 0.5, front.getZ() + 0.5 - f.face().getStepZ() * 0.45,
					WanderingsTuning.RUNE_VANISH_PARTICLES, 0.2, 0.2, 0.2, 0.01);
		}
	}
}
