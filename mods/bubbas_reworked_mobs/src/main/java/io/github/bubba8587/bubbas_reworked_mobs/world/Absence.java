// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.world;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** A remembered entity gone for good, told from one whose chunk only unloaded (specs/vanilla-subsystems.md "Remembered entities"). */
public final class Absence {
	private Absence() {
	}

	/**
	 * Whether the entity {@code id}, last seen at {@code lastAt}, is surely gone: not loaded, while every chunk within one
	 * of that spot has its entities loaded (so it wasn't saved away with an unloading chunk).
	 */
	public static boolean surelyGone(ServerLevel level, UUID id, BlockPos lastAt) {
		if (level.getEntity(id) != null) {
			return false;
		}
		return aroundLoaded(level, ChunkPos.containing(lastAt));
	}

	/** Whether every chunk within one of {@code lastIn} has its entities loaded. */
	public static boolean aroundLoaded(ServerLevel level, ChunkPos lastIn) {
		return ChunkPos.rangeClosed(lastIn, 1).allMatch(c -> level.areEntitiesLoaded(c.pack()));
	}
}
