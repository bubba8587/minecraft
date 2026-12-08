// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.compat.TotemsRunes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jspecify.annotations.Nullable;

/** The link to Totems & Artifacts' chisel runes, for rune patterns (compat/TotemsRunes). */
public final class RuneLink {
	public static final String TOTEMS = "bubbas_totems_artifacts";

	/** What rune patterns need from Totems & Artifacts. */
	public interface Carvings {
		/** Listens for the Chisel's carvings and ticks the glows. */
		void register();

		int runes();

		int at(Level level, BlockPos pos, Direction face);

		boolean carvable(BlockGetter level, BlockPos pos);

		void carve(ChunkAccess chunk, BlockPos pos, Direction face, int rune);

		/** A solved pattern: its runes on this face around {@code centre} light up, glyphs flying to {@code toward}, then vanish. */
		void glowAndVanish(ServerLevel level, BlockPos centre, Direction face, BlockPos toward);
	}

	private static final @Nullable Carvings LINK = new TotemsRunes();

	private RuneLink() {
	}

	/** Hooks the Chisel's carvings into the site check. */
	public static void initialize() {
		if (LINK != null) {
			LINK.register();
		}
	}

	public static @Nullable Carvings get() {
		return LINK;
	}

	/** The side a ref cell carries a rune, or null: the wall face of a rune pattern saved before sites stored it. */
	public static @Nullable Direction face(Level level, BlockPos ref) {
		if (LINK == null) {
			return null;
		}
		for (Direction d : Direction.values()) {
			if (LINK.at(level, ref, d) >= 0) {
				return d;
			}
		}
		return null;
	}

	/** Whether the blank cell now carries its ref cell's rune on this face. */
	public static boolean solved(Level level, BlockPos pos, BlockPos ref, @Nullable Direction face) {
		return solved(level, pos, face, ref, face);
	}

	/** Whether the blank cell on {@code face} carries the rune carved on {@code ref}'s {@code refFace}. */
	public static boolean solved(Level level, BlockPos pos, @Nullable Direction face, BlockPos ref, @Nullable Direction refFace) {
		if (LINK == null || face == null || refFace == null) {
			return false;
		}
		int target = LINK.at(level, ref, refFace);
		return target >= 0 && LINK.at(level, pos, face) == target;
	}

	/** The open block in front of the blank cell. */
	public static BlockPos front(BlockPos pos, @Nullable Direction face) {
		return face == null ? pos.above() : pos.relative(face);
	}

	/** After a rune pattern or monolith pays: its runes glow and vanish. */
	static void solved(ServerLevel level, Site site, BlockPos payAt) {
		if (LINK == null) {
			return;
		}
		if (site.kind() == Site.Kind.RUNE_MONOLITH) {
			for (BlockPos pillar : new BlockPos[] {site.pos(), site.ref()}) {
				for (Direction d : Direction.Plane.HORIZONTAL) {
					monolithSide(level, pillar, d, payAt);
				}
			}
			return;
		}
		Direction face = site.runeFace(level);
		if (face != null) {
			LINK.glowAndVanish(level, site.pos(), face, payAt);
		}
	}

	/** One side of a monolith pillar: each unbroken run of carved faces up its column lights and vanishes (a rune scraped off splits a run). */
	private static void monolithSide(ServerLevel level, BlockPos cell, Direction face, BlockPos payAt) {
		boolean inRun = false;
		int reach = WanderingsTuning.MONOLITH_HEIGHT;
		for (int dy = -reach; dy <= reach; dy++) {
			BlockPos p = cell.above(dy);
			boolean carved = LINK.at(level, p, face) >= 0;
			if (carved && !inRun) {
				LINK.glowAndVanish(level, p, face, payAt);
			}
			inRun = carved;
		}
	}
}
