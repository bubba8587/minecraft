// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.api;

import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Hook for chiselled runes used by Scuttler Golem stations; Totems & Artifacts registers its implementation on init. */
public final class ScuttlerRunes {
	public static final int BLANK = -1;

	/** A carved rune on one face of one block. */
	public record Face(BlockPos pos, Direction face, int rune, boolean lit) {
	}

	/** Backend supplied by Totems & Artifacts (or a test stub). */
	public interface Provider {
		/** How many different runes the Chisel carves (runes are 0 to this - 1). */
		int runeCount();

		int at(Level level, BlockPos pos, Direction face);

		void set(Level level, BlockPos pos, Direction face, int rune);

		List<Face> near(Level level, BlockPos centre, int radius);

		void lightAll(Level level, Direction face, boolean lit, Map<BlockPos, @Nullable BlockPos> towardByCell, boolean intoBlock);
	}

	private static Provider provider = NoOp.INSTANCE;

	private ScuttlerRunes() {
	}

	public static void register(Provider impl) {
		provider = impl != null ? impl : NoOp.INSTANCE;
	}

	public static Provider provider() {
		return provider;
	}

	public static int runeCount() {
		return provider.runeCount();
	}

	public static int at(Level level, BlockPos pos, Direction face) {
		return provider.at(level, pos, face);
	}

	/** Writes a rune directly onto a block face without firing the player-carve hook. */
	public static void set(Level level, BlockPos pos, Direction face, int rune) {
		provider.set(level, pos, face, rune);
	}

	public static List<Face> near(Level level, BlockPos centre, int radius) {
		return provider.near(level, centre, radius);
	}

	/** Lights or dims runes on one face direction, optionally sending glyphs toward a target spot (air or block). */
	public static void lightAll(Level level, Direction face, boolean lit, Map<BlockPos, @Nullable BlockPos> towardByCell, boolean intoBlock) {
		if (!towardByCell.isEmpty()) {
			provider.lightAll(level, face, lit, towardByCell, intoBlock);
		}
	}

	/** Called by Totems & Artifacts after a player's Chisel changes a face's rune. */
	public static void onCarved(ServerLevel level, @Nullable Player player, BlockPos pos, Direction face) {
		ScuttlerNetwork.onCarved(level, player, pos, face);
	}

	/** Called by Totems & Artifacts when a block's runes are cleared by breaking or replacing the block. */
	public static void onCleared(ServerLevel level, BlockPos pos) {
		ScuttlerNetwork.onCleared(level, pos);
	}

	/** Blank runes until Totems & Artifacts registers its backend. */
	private enum NoOp implements Provider {
		INSTANCE;

		@Override
		public int runeCount() {
			return 0;
		}

		@Override
		public int at(Level level, BlockPos pos, Direction face) {
			return BLANK;
		}

		@Override
		public void set(Level level, BlockPos pos, Direction face, int rune) {
		}

		@Override
		public List<Face> near(Level level, BlockPos centre, int radius) {
			return List.of();
		}

		@Override
		public void lightAll(Level level, Direction face, boolean lit, Map<BlockPos, @Nullable BlockPos> towardByCell, boolean intoBlock) {
		}
	}
}
