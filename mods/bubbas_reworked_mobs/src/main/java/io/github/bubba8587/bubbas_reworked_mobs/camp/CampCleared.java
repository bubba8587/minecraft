// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;

/** The cue when a camp's last banner goes: a sound and souls rising (specs/monster-camps/banners-and-resets.md). */
public final class CampCleared {
	private CampCleared() {
	}

	/** Plays the cue at the camp's centre and at each underground floor's banner. */
	public static void play(ServerLevel level, CampSite site) {
		BlockPos centre = site.isOutpost() && site.tower != null ? site.tower.getCenter() : site.centre;
		BlockPos at = site.kind != null && site.kind.nether() ? centre.above()
				: centre.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ()));
		level.playSound(null, at, SoundEvents.VAULT_DEACTIVATE, SoundSource.HOSTILE, CampTuning.CLEARED_VOLUME, 0.8F);
		level.playSound(null, at, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, CampTuning.CLEARED_VOLUME, 0.6F);
		burst(level, at, CampTuning.CLEARED_SOULS);
		for (CampSite.Floor floor : site.floors) {
			burst(level, floor.banner(), CampTuning.CLEARED_SOULS / 2);
		}
	}

	/** Tall signal smoke (seen from afar), a rising ring of soul flames and loose souls. */
	private static void burst(ServerLevel level, BlockPos at, int souls) {
		double x = at.getX() + 0.5;
		double y = at.getY() + 0.5;
		double z = at.getZ() + 0.5;
		var random = level.getRandom();
		for (int i = 0; i < Math.max(2, souls / 3); i++) {
			level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, x + random.nextGaussian() * 0.5, y + random.nextDouble(), z + random.nextGaussian() * 0.5,
					0, 0.0, 1.0, 0.0, 0.07);
		}
		for (int i = 0; i < souls; i++) {
			double a = Math.PI * 2.0 * i / souls;
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, true, true, x + Math.cos(a) * CampTuning.CLEARED_RING, y, z + Math.sin(a) * CampTuning.CLEARED_RING,
					0, 0.0, 1.0, 0.0, 0.12);
		}
		level.sendParticles(ParticleTypes.SOUL, true, true, x, y + 1.0, z, souls, 1.5, 1.0, 1.5, 0.05);
	}
}
