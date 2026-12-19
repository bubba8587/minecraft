// dte:B17
package io.github.bubba8587.shared.world;

import java.util.Map;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Keeps features off structures by the chunks' own structure records, built yet or not (specs/build.md "Shared code"). */
public final class StructurePieces {
	private StructurePieces() {
	}

	/** Whether any structure, vanilla's or a mod's, has a piece in {@code box}; a record the level can't reach counts as one. */
	public static boolean touch(WorldGenLevel level, BoundingBox box) {
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				if (!level.hasChunk(cx, cz)) {
					return true;
				}
				for (Map.Entry<Structure, LongSet> entry : level.getChunk(cx, cz, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
					for (long ref : entry.getValue()) {
						if (!level.hasChunk(ChunkPos.getX(ref), ChunkPos.getZ(ref))) {
							return true;
						}
						StructureStart start = level.getChunk(ChunkPos.getX(ref), ChunkPos.getZ(ref), ChunkStatus.STRUCTURE_STARTS)
								.getStartForStructure(entry.getKey());
						if (start != null && start.getPieces().stream().anyMatch(piece -> piece.getBoundingBox().intersects(box))) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}
}
