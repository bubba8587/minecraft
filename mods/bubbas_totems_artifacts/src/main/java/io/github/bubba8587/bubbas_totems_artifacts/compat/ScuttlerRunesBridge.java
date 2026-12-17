// dte:C6,C8,B22
package io.github.bubba8587.bubbas_totems_artifacts.compat;

import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Connects Totems & Artifacts' Chisel runes to World Tweaks' Scuttler Golem stations. */
public final class ScuttlerRunesBridge {
	/** The Chisel's runes as the Scuttler stations' rune backend. */
	public static final ScuttlerRunes.Provider PROVIDER = new ScuttlerRunes.Provider() {
		@Override
		public int runeCount() {
			return RuneCarvings.RUNES;
		}

		@Override
		public int at(Level level, BlockPos pos, Direction face) {
			return RuneCarvings.at(level, pos, face);
		}

		@Override
		public void set(Level level, BlockPos pos, Direction face, int rune) {
			Runes.set(level, pos, face, rune);
		}

		@Override
		public List<ScuttlerRunes.Face> near(Level level, BlockPos centre, int radius) {
			return RuneCarvings.near(level, centre, radius).stream()
					.map(f -> new ScuttlerRunes.Face(f.pos(), f.face(), f.rune(), f.lit()))
					.toList();
		}

		@Override
		public void lightAll(Level level, Direction face, boolean lit, Map<BlockPos, @Nullable BlockPos> towardByCell, boolean intoBlock) {
			Runes.lightAll(level, face, lit, towardByCell, intoBlock);
		}
	};

	private ScuttlerRunesBridge() {
	}

	public static void initialize() {
		ScuttlerRunes.register(PROVIDER);
		RuneCarvings.CARVED.register(ScuttlerRunes::onCarved);
		RuneCarvings.CLEARED.register(ScuttlerRunes::onCleared);
	}
}
