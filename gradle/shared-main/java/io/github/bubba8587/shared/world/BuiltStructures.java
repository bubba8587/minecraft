// dte:B17
package io.github.bubba8587.shared.world;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

/** A command-built structure recorded as worldgen records one: its start and chunk references (specs/build.md "Shared code"). */
public final class BuiltStructures {
	private BuiltStructures() {
	}

	/** Records {@code pieces} as one start of {@code structure} in {@code startChunk}. */
	public static void record(ServerLevel level, ResourceKey<Structure> structure, ChunkPos startChunk, List<? extends StructurePiece> pieces) {
		if (pieces.isEmpty()) {
			return;
		}
		Structure value = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(structure);
		if (value == null) {
			return;
		}
		StructureStart start = new StructureStart(value, startChunk, 0, new PiecesContainer(List.copyOf(pieces)));
		ChunkAccess home = level.getChunk(startChunk.x(), startChunk.z());
		level.structureManager().setStartForStructure(value, start, home);
		home.markUnsaved();
		BoundingBox box = start.getBoundingBox();
		long key = startChunk.pack();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				ChunkAccess chunk = level.getChunk(cx, cz);
				level.structureManager().addReferenceForStructure(value, key, chunk);
				chunk.markUnsaved();
			}
		}
	}
}
