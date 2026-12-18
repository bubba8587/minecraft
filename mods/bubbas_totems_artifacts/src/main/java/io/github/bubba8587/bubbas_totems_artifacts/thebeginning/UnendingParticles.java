// dte:C6,B19
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;

/** The Totem of Unending's particle (a pale cyan glint, client/UnendingParticle) and where it shows. */
public final class UnendingParticles {
	/** A glint in the charge bar's pale cyan, rising and fading to white. */
	public static final SimpleParticleType GLINT = Registry.register(BuiltInRegistries.PARTICLE_TYPE, BubbasTotemsArtifacts.id("unending_glint"),
			FabricParticleTypes.simple());

	private UnendingParticles() {
	}

	public static void initialize() {
	}

	/** A burst of glints round a point. */
	public static void burst(ServerLevel level, double x, double y, double z, int count, double spread, double speed) {
		level.sendParticles(GLINT, x, y, z, count, spread, spread, spread, speed);
	}

	/** A block placed with charge: glints over its faces, more for a dearer block, and a chime from a valuable one up. */
	public static void placed(ServerLevel level, BlockPos pos, int cost) {
		int count = EchoTuning.GLINTS_PER_PLACE + (int) Math.round(EchoTuning.GLINTS_PER_COST_DOUBLING * Math.log(cost) / Math.log(2));
		burst(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, count, 0.45, 0.01);
		if (cost >= EchoTuning.COST_VALUABLE) {
			float share = (float) cost / EchoTuning.CHARGE_CAPACITY;
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.5F + 0.5F * share, 1.4F - 0.5F * share);
		}
	}
}
