// dte:B17
package io.github.bubba8587.shared.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/** A structure piece built now, chunk by chunk as worldgen builds it (commands, tests) (specs/build.md "Shared code"). */
public final class CommandBuilds {
	private CommandBuilds() {
	}

	/**
	 * A piece's block writes: as worldgen's region makes them, without neighbour shape updates, so a piece built now
	 * comes out as worldgen builds it, whatever order its chunks go in.
	 */
	public static final int PIECE_FLAGS = net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE;

	/** Builds {@code piece} over every chunk it touches, each chunk's pending block entities made real first. */
	public static void buildNow(ServerLevel level, StructurePiece piece, BlockPos pivot) {
		BoundingBox box = piece.getBoundingBox();
		promotePending(level, box);
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				ChunkPos chunk = new ChunkPos(cx, cz);
				BoundingBox chunkBox = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(),
						chunk.getMaxBlockZ());
				piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), chunkBox, chunk, pivot);
			}
		}
	}

	/** Loads the chunks under {@code box} and makes worldgen's pending block entities real, as vanilla's own lookup does. */
	public static void promotePending(Level level, BoundingBox box) {
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				if (level.getChunk(cx, cz) instanceof LevelChunk loaded) {
					promotePending(loaded);
				}
			}
		}
	}

	/** Makes {@code chunk}'s pending block entities real (vanilla's {@code LevelChunk.getBlockEntity} promotion). */
	public static void promotePending(LevelChunk chunk) {
		if (chunk.getBlockEntitiesPos().size() != chunk.getBlockEntities().size()) {
			for (BlockPos pos : chunk.getBlockEntitiesPos()) {
				chunk.getBlockEntity(pos);
			}
		}
	}
}
