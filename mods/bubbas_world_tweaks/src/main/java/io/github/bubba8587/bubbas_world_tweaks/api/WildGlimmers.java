// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.api;

import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

/** Wild Glimmers: ownerless Glimmers that settle by themselves and ignore players (Totems & Artifacts' Beginning). */
public final class WildGlimmers {
	private WildGlimmers() {
	}

	/** Spawns a wild Glimmer at {@code pos}. */
	public static void spawn(ServerLevel level, BlockPos pos) {
		GlimmerEntity glimmer = Glimmers.GLIMMER.create(level, EntitySpawnReason.EVENT);
		if (glimmer != null) {
			glimmer.snapTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
			glimmer.makeWild();
			level.addFreshEntity(glimmer);
		}
	}

	/** How many wild Glimmers are inside {@code box}. */
	public static int count(ServerLevel level, AABB box) {
		return level.getEntitiesOfClass(GlimmerEntity.class, box, g -> g.isAlive() && g.isWild()).size();
	}
}
