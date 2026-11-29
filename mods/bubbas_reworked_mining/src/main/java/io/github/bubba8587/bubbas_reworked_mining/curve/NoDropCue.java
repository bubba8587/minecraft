// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.curve;

import java.util.Optional;

import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;

/** The "won't drop" cue: a tink and a few sparks off a block the held tool can't harvest. */
public final class NoDropCue {
	private static volatile int played;

	private NoDropCue() {
	}

	/** Whether the cue plays on this tick of holding attack on the block. */
	public static boolean shouldCue(ServerPlayer player, BlockState state, int ticks) {
		if (ticks < MiningTuning.NO_DROP_CUE_FIRST_TICK || (ticks - MiningTuning.NO_DROP_CUE_FIRST_TICK) % MiningTuning.NO_DROP_CUE_INTERVAL != 0) {
			return false;
		}
		return applies(player, state);
	}

	/** Whether this player hitting this block gets the cue at all, timing aside. */
	public static boolean applies(ServerPlayer player, BlockState state) {
		if (player.isCreative() || player.isSpectator() || MiningCurve.isFist(player.getMainHandItem())) {
			return false;
		}
		return MiningCurve.hardness(state) > 0.0F && MiningCurve.wontDrop(player.getMainHandItem(), state);
	}

	/** Plays the tink and sends the sparks to everyone nearby. */
	public static void play(ServerLevel level, ServerPlayer player, BlockPos pos, Direction face) {
		played++;
		RandomSource random = level.getRandom();
		float pitch = Mth.lerp(random.nextFloat(), MiningTuning.NO_DROP_CUE_PITCH_MIN, MiningTuning.NO_DROP_CUE_PITCH_MAX);
		level.playSound(null, pos, SoundEvents.IRON_HIT, SoundSource.BLOCKS, MiningTuning.NO_DROP_CUE_VOLUME, pitch);

		Vec3 normal = face.getUnitVec3();
		Vec3 hit = hitPoint(player, pos, face);
		for (int i = 0; i < MiningTuning.NO_DROP_SPARKS; i++) {
			Vec3 jitter = across(face, random, MiningTuning.NO_DROP_SPARK_SPREAD);
			Vec3 at = hit.add(jitter).add(normal.scale(0.03));
			Vec3 fly = normal.add(across(face, random, 0.8)).add(0.0, 0.25, 0.0);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 0, fly.x, fly.y, fly.z, MiningTuning.NO_DROP_SPARK_SPEED);
		}
	}

	/** Times the cue has played since the server started; for tests. */
	public static int played() {
		return played;
	}

	/** Where the player's aim meets the face, or the face centre. */
	private static Vec3 hitPoint(ServerPlayer player, BlockPos pos, Direction face) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.blockInteractionRange() + 1.0));
		Optional<Vec3> clip = new AABB(pos).clip(eye, end);
		Vec3 centre = Vec3.atCenterOf(pos).add(face.getUnitVec3().scale(0.5));
		if (clip.isEmpty()) {
			return centre;
		}
		Vec3 p = clip.get();
		return switch (face.getAxis()) {
			case X -> new Vec3(centre.x, p.y, p.z);
			case Y -> new Vec3(p.x, centre.y, p.z);
			case Z -> new Vec3(p.x, p.y, centre.z);
		};
	}

	/** A random offset lying in the plane of the face. */
	private static Vec3 across(Direction face, RandomSource random, double spread) {
		double a = (random.nextDouble() * 2.0 - 1.0) * spread;
		double b = (random.nextDouble() * 2.0 - 1.0) * spread;
		return switch (face.getAxis()) {
			case X -> new Vec3(0.0, a, b);
			case Y -> new Vec3(a, 0.0, b);
			case Z -> new Vec3(a, b, 0.0);
		};
	}
}
