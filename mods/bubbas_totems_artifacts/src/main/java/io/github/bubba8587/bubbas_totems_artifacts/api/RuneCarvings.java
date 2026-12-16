// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.api;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/**
 * Public hook for other mods' chisel runes (specs/totems-artifacts/chisel.md, "For other mods"). Stable: add, don't change.
 * Runes are 0 to {@link #RUNES} - 1 (the enchanting letters a to z); -1 is blank.
 */
public final class RuneCarvings {
	/** How many runes there are. */
	public static final int RUNES = ChiselTuning.RUNES;

	/** A rune on one face of one block. */
	public record Face(BlockPos pos, Direction face, int rune, boolean lit) {
	}

	/** After a player's Chisel changes a face's rune, on the server. */
	@FunctionalInterface
	public interface Carved {
		void carved(ServerLevel level, @Nullable Player player, BlockPos pos, Direction face);
	}

	/** After a block's runes are cleared by breaking or replacing it, on the server. */
	@FunctionalInterface
	public interface Cleared {
		void cleared(ServerLevel level, BlockPos pos);
	}

	public static final Event<Carved> CARVED = EventFactory.createArrayBacked(Carved.class, listeners -> (level, player, pos, face) -> {
		for (Carved l : listeners) {
			l.carved(level, player, pos, face);
		}
	});

	public static final Event<Cleared> CLEARED = EventFactory.createArrayBacked(Cleared.class, listeners -> (level, pos) -> {
		for (Cleared l : listeners) {
			l.cleared(level, pos);
		}
	});

	private RuneCarvings() {
	}

	/** The rune on a face, or -1. */
	public static int at(Level level, BlockPos pos, Direction face) {
		return Runes.at(level, pos, face);
	}

	/** Whether a block takes runes (full cubes only). */
	public static boolean carvable(BlockGetter level, BlockPos pos) {
		return Runes.carvable(level, pos, level.getBlockState(pos));
	}

	/** Carves a rune on a face of a block in this chunk (worldgen), or clears it with -1. */
	public static void carve(ChunkAccess chunk, BlockPos pos, Direction face, int rune) {
		Runes.set(chunk, pos, face, rune);
	}

	/** Carves a rune on a face, or clears it with -1. */
	public static void carve(Level level, BlockPos pos, Direction face, int rune) {
		Runes.set(level, pos, face, rune);
	}

	/** Lights or puts out a face's rune; a lit one sends enchanting glyphs into the block at {@code toward}, if given, while one stands there. */
	public static void light(Level level, BlockPos pos, Direction face, boolean lit, @Nullable BlockPos toward) {
		Runes.light(level, pos, face, lit, toward, true);
	}

	/** Lights or puts out many runes on one face at once (a whole panel), each lit one into the block at its own target, if given: one sync per chunk. */
	public static void lightAll(Level level, Direction face, boolean lit, java.util.Map<BlockPos, @Nullable BlockPos> towardByCell) {
		Runes.lightAll(level, face, lit, towardByCell, true);
	}

	/** As {@link #lightAll(Level, Direction, boolean, java.util.Map)}, but the glyphs fly to each target spot itself, air or not (where a reward appears). */
	public static void lightAllToSpot(Level level, Direction face, boolean lit, java.util.Map<BlockPos, @Nullable BlockPos> towardByCell) {
		Runes.lightAll(level, face, lit, towardByCell, false);
	}

	/**
	 * Lights or puts out runes on many faces, on any sides (a monolith's columns), each lit one's glyphs flying to its own
	 * target spot itself, air or not: one sync per chunk for the lot.
	 */
	public static void lightFacesToSpot(Level level, boolean lit, java.util.Map<Face, @Nullable BlockPos> towardByFace) {
		java.util.Map<Runes.Cell, @Nullable BlockPos> cells = new java.util.LinkedHashMap<>();
		towardByFace.forEach((f, toward) -> cells.put(new Runes.Cell(f.pos(), f.face()), toward));
		Runes.lightFaces(level, lit, cells, false);
	}

	/** Clears the runes on many faces, on any sides: one sync per chunk for the lot. */
	public static void clearFaces(Level level, java.util.Collection<Face> faces) {
		Runes.clearFaces(level, faces.stream().map(f -> new Runes.Cell(f.pos(), f.face())).toList());
	}

	/** Where a face's enchanting glyphs fly now, or null: a lit rune's target, while a block stands there if they fly into one. */
	public static @Nullable BlockPos glyphsTo(Level level, BlockPos pos, Direction face) {
		for (Runes.Carving c : level.getChunkAt(pos).getAttachedOrElse(ModAttachments.RUNES, List.of())) {
			if (c.face() == face && c.pos().equals(pos)) {
				return c.glyphsTo(level).orElse(null);
			}
		}
		return null;
	}

	/** Clears many runes on one face at once (a whole panel): one sync per chunk. */
	public static void clearAll(Level level, Direction face, java.util.Collection<BlockPos> cells) {
		Runes.clearAll(level, face, cells);
	}

	/** Every rune within {@code radius} blocks of {@code centre} (a box). */
	public static List<Face> near(Level level, BlockPos centre, int radius) {
		List<Face> found = new ArrayList<>();
		for (int cx = (centre.getX() - radius) >> 4; cx <= (centre.getX() + radius) >> 4; cx++) {
			for (int cz = (centre.getZ() - radius) >> 4; cz <= (centre.getZ() + radius) >> 4; cz++) {
				ChunkAccess chunk = level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}
				for (Runes.Carving c : chunk.getAttachedOrElse(ModAttachments.RUNES, List.of())) {
					BlockPos p = c.pos();
					if (Math.abs(p.getX() - centre.getX()) <= radius && Math.abs(p.getY() - centre.getY()) <= radius && Math.abs(p.getZ() - centre.getZ()) <= radius) {
						found.add(new Face(p, c.face(), c.rune(), c.lit()));
					}
				}
			}
		}
		return found;
	}
}
