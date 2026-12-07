// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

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

	/** The face a pattern's runes are on: the side its ref cell carries a rune, or null. */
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
	public static boolean solved(Level level, BlockPos pos, BlockPos ref, Direction face) {
		if (LINK == null || face == null) {
			return false;
		}
		int target = LINK.at(level, ref, face);
		return target >= 0 && LINK.at(level, pos, face) == target;
	}

	/** Whether the blank cell now carries its ref cell's rune. */
	public static boolean solved(Level level, BlockPos pos, BlockPos ref) {
		return solved(level, pos, ref, face(level, ref));
	}

	/** The open block in front of the blank cell. */
	public static BlockPos front(Level level, BlockPos pos, BlockPos ref) {
		Direction face = face(level, ref);
		return face == null ? pos.above() : pos.relative(face);
	}

	/** After a rune pattern pays: its runes glow and vanish. */
	static void solved(ServerLevel level, Site site, BlockPos payAt, @Nullable Direction knownFace) {
		Direction face = knownFace != null ? knownFace : face(level, site.ref());
		if (LINK != null && face != null) {
			LINK.glowAndVanish(level, site.pos(), face, payAt);
		}
	}
}
