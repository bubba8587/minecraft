// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Vanilla's enchanting glyphs flying from a solved panel's lit runes into its vault (specs/totems-artifacts/chisel.md). */
public final class RuneParticles {
	/** How far below where it is aimed vanilla's glyph ends its flight (FlyTowardsPositionParticle). */
	private static final double DROP = 1.2;

	private RuneParticles() {
	}

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(RuneParticles::tick);
	}

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		BlockPos at = mc.player.blockPosition();
		RandomSource random = level.getRandom();
		int reach = (ChiselTuning.PARTICLE_RANGE >> 4) + 1;
		double max = (double) ChiselTuning.PARTICLE_RANGE * ChiselTuning.PARTICLE_RANGE;
		for (int cx = (at.getX() >> 4) - reach; cx <= (at.getX() >> 4) + reach; cx++) {
			for (int cz = (at.getZ() >> 4) - reach; cz <= (at.getZ() >> 4) + reach; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
				List<Runes.Carving> carvings = chunk == null ? null : chunk.getAttached(ModAttachments.RUNES);
				if (carvings == null) {
					continue;
				}
				for (Runes.Carving c : carvings) {
					if (c.lit() && c.toward().isPresent() && random.nextInt(ChiselTuning.PARTICLE_CHANCE) == 0 && c.pos().distSqr(at) <= max) {
						BlockPos target = c.toward().get();
						if (level.isLoaded(target) && !level.getBlockState(target).isAir()) {
							glyph(level, c, target, random);
						}
					}
				}
			}
		}
	}

	/** One glyph from somewhere over the rune to the middle of the vault, the way vanilla's fly from bookshelf to table. */
	private static void glyph(ClientLevel level, Runes.Carving c, BlockPos vault, RandomSource random) {
		Vec3 normal = Vec3.atLowerCornerOf(c.face().getUnitVec3i());
		Vec3 start = Vec3.atCenterOf(c.pos()).add(normal.scale(0.55))
				.add((random.nextFloat() - 0.5) * 0.4 * (1 - Math.abs(normal.x)), (random.nextFloat() - 0.5) * 0.4 * (1 - Math.abs(normal.y)),
						(random.nextFloat() - 0.5) * 0.4 * (1 - Math.abs(normal.z)));
		double tx = vault.getX() + 0.5;
		double ty = vault.getY() + 0.5 + DROP;
		double tz = vault.getZ() + 0.5;
		level.addParticle(ParticleTypes.ENCHANT, tx, ty, tz, start.x - tx, start.y - ty, start.z - tz);
	}
}
