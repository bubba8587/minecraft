// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.List;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Look-throughs: a player scoping at the pumpkin through the arch's opening solves it (vanilla's Spyglass state and a block raycast). */
public final class Lookouts {
	private Lookouts() {
	}

	/** Once a second per player, from vanilla's location check: a scoping player near an unsolved look-through may solve it. */
	public static void playerChecked(ServerPlayer player) {
		if (!player.isScoping() || !EntitySelector.NO_SPECTATORS.test(player)) {
			return;
		}
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0F);
		int cx = player.chunkPosition().x();
		int cz = player.chunkPosition().z();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
				List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
				if (sites == null) {
					continue;
				}
				for (int i = 0; i < sites.size(); i++) {
					Site site = sites.get(i);
					if (site.kind() == Site.Kind.LOOK_THROUGH && !site.doneFor(player) && seesThrough(level, site, eye, look, player)) {
						Sites.solveForPlayer(level, chunk, i, player);
						return;
					}
				}
			}
		}
	}

	/** Whether an eye looking along {@code look} sees the site's pumpkin through its opening, unblocked. */
	public static boolean seesThrough(ServerLevel level, Site site, Vec3 eye, Vec3 look, ServerPlayer player) {
		Vec3 opening = Vec3.atCenterOf(site.pos());
		Vec3 pumpkin = Vec3.atCenterOf(site.ref());
		if (eye.distanceTo(opening) > WanderingsTuning.LOOK_REACH) {
			return false;
		}
		Vec3 line = pumpkin.subtract(eye);
		double len = line.length();
		if (len < 1e-6) {
			return false;
		}
		Vec3 dir = line.scale(1 / len);
		if (look.dot(dir) < Math.cos(Math.toRadians(WanderingsTuning.LOOK_ANGLE))) {
			return false;
		}
		double along = opening.subtract(eye).dot(dir);
		if (along <= 0 || along >= len || eye.add(dir.scale(along)).distanceTo(opening) > WanderingsTuning.LOOK_OPENING_RADIUS) {
			return false;
		}
		if (!rayLoaded(level, eye, dir, len)) {
			return false;
		}
		BlockHitResult hit = level.clip(new ClipContext(eye, pumpkin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().closerThan(site.ref(), 1.8);
	}

	/** Whether every chunk along the sightline is already loaded, avoiding synchronous chunk loads during clip. */
	private static boolean rayLoaded(ServerLevel level, Vec3 start, Vec3 dir, double len) {
		int lastCx = Integer.MIN_VALUE;
		int lastCz = Integer.MIN_VALUE;
		for (double d = 0; ; d += 8.0) {
			double t = Math.min(d, len);
			int cx = ((int) Math.floor(start.x + dir.x * t)) >> 4;
			int cz = ((int) Math.floor(start.z + dir.z * t)) >> 4;
			if (cx != lastCx || cz != lastCz) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					return false;
				}
				lastCx = cx;
				lastCz = cz;
			}
			if (t >= len) {
				return true;
			}
		}
	}
}
