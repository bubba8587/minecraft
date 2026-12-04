// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.enderman;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * What endermen think belongs at a block, or null for no opinion (specs/endermen/how-its-built.md "The target world").
 */
public final class TargetWorld {
	/** A stand-in for natural terrain inside a box (game tests only: the test world's real terrain is superflat). */
	private record Override(ServerLevel level, BoundingBox box, Function<BlockPos, BlockState> terrain, java.util.function.IntBinaryOperator surface) {
	}

	private static final List<Override> OVERRIDES = new ArrayList<>();

	private TargetWorld() {
	}

	/** The target block here, or null when endermen leave this spot alone (for now). */
	public static @Nullable BlockState target(ServerLevel level, BlockPos pos) {
		return target(level, pos, false);
	}

	/** Target block for an explicit ripple or pulse: falls back to the oracle even on the test server. */
	static @Nullable BlockState rippleTarget(ServerLevel level, BlockPos pos) {
		return target(level, pos, true);
	}

	private static @Nullable BlockState target(ServerLevel level, BlockPos pos, boolean allowTestServer) {
		if (EndermanWards.isWarded(level, pos)) {
			return null;
		}
		CairnSite site = CairnSites.covering(level, pos);
		if (site != null) {
			BlockState cairn = site.at(pos);
			if (cairn != null) {
				return cairn;
			}
		}
		Override override = override(level, pos.getX(), pos.getY(), pos.getZ());
		if (override != null) {
			return override.terrain.apply(pos);
		}
		if (!allowTestServer && level.getServer() instanceof GameTestServer) {
			// The test world is a grid of test fields on superflat ground: endermen judge only where a test says.
			return null;
		}
		TerrainOracle.TerrainChunk chunk = TerrainOracle.get(level, pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null || chunk.inStructure(pos)) {
			return null;
		}
		return chunk.state(pos);
	}

	/** Y of the top solid block of the generated terrain in this column, or MIN_VALUE when not worked out yet. */
	public static int surface(ServerLevel level, int x, int z) {
		return surface(level, x, z, false);
	}

	/** Surface Y for an explicit ripple or pulse: falls back to the oracle even on the test server. */
	static int rippleSurface(ServerLevel level, int x, int z) {
		return surface(level, x, z, true);
	}

	private static int surface(ServerLevel level, int x, int z, boolean allowTestServer) {
		Override override = override(level, x, Integer.MIN_VALUE, z);
		if (override != null) {
			return override.surface.applyAsInt(x, z);
		}
		if (!allowTestServer && level.getServer() instanceof GameTestServer) {
			return Integer.MIN_VALUE;
		}
		TerrainOracle.TerrainChunk chunk = TerrainOracle.get(level, x >> 4, z >> 4);
		return chunk == null ? Integer.MIN_VALUE : chunk.surface(x, z);
	}

	/** Game tests: inside {@code box}, natural terrain is {@code terrain} with its top at {@code surface(x, z)}. */
	public static Runnable overrideTerrain(ServerLevel level, BoundingBox box, Function<BlockPos, BlockState> terrain, java.util.function.IntBinaryOperator surface) {
		Override override = new Override(level, box, terrain, surface);
		OVERRIDES.add(override);
		return () -> OVERRIDES.remove(override);
	}

	/** Drops any leftover test overrides (server stop). */
	public static void clearOverrides() {
		OVERRIDES.clear();
	}

	private static @Nullable Override override(ServerLevel level, int x, int y, int z) {
		if (OVERRIDES.isEmpty()) {
			return null;
		}
		for (Override override : OVERRIDES) {
			BoundingBox box = override.box;
			if (override.level == level && x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ()
					&& (y == Integer.MIN_VALUE || (y >= box.minY() && y <= box.maxY()))) {
				return override;
			}
		}
		return null;
	}
}
