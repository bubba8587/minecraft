// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.skies;

import io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Totem of Clear Skies ending a storm: the holder or the statue takes the lightning; a beacon does it by chance. */
public final class StormEnding {
	private StormEnding() {
	}

	/** Whether rain or a storm is on and not already ending. */
	public static boolean storming(ServerLevel level) {
		return level.isRaining() && level.getServer().getWeatherData().isRaining();
	}

	/** Used from the hand: the lightning hits the player. */
	public static boolean byHand(ServerLevel level, ServerPlayer player) {
		if (!storming(level)) {
			return false;
		}
		end(level);
		LightningBolt bolt = strike(level, player.position());
		EventTrigger.award(player, "clear_skies_used");
		if (bolt != null) {
			player.thunderHit(level, bolt);
		}
		return true;
	}

	/** A click on the statue: the lightning hits the statue and nothing else. */
	public static boolean byStatue(ServerLevel level, BlockPos pos, ServerPlayer player) {
		if (!storming(level)) {
			return false;
		}
		end(level);
		strike(level, Vec3.atBottomCenterOf(pos.above()));
		EventTrigger.award(player, "clear_skies_used");
		return true;
	}

	/** One beacon pulse: a chance per pyramid layer. */
	public static boolean byBeacon(ServerLevel level, int layers, RandomSource random) {
		if (!storming(level) || random.nextFloat() >= beaconChance(layers)) {
			return false;
		}
		end(level);
		return true;
	}

	public static float beaconChance(int layers) {
		return layers * TotemsTuning.CLEAR_SKIES_BEACON_CHANCE;
	}

	private static void end(ServerLevel level) {
		level.getServer().setWeatherParameters(ServerLevel.RAIN_DELAY.sample(level.getRandom()), 0, false, false);
	}

	private static @Nullable LightningBolt strike(ServerLevel level, Vec3 at) {
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.setVisualOnly(true);
			bolt.snapTo(at);
			level.addFreshEntity(bolt);
		}
		return bolt;
	}
}
