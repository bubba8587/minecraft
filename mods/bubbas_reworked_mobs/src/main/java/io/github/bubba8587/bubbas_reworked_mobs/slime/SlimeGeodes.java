// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Slime Geode population (specs/slimes.md): the weighted slime cap and when a Budding Slime may spawn. */
public final class SlimeGeodes {
	private SlimeGeodes() {
	}

	/** Cap weight of one slime: Small 1, Medium 2, Large 4, Largest 8. */
	public static int slimeWeight(int size) {
		if (size <= 1) {
			return 1;
		}
		if (size == 2) {
			return 2;
		}
		if (size <= 4) {
			return 4;
		}
		return SlimeTuning.LARGEST_SIZE;
	}

	/** Weighted count of slimes in a cube of half-size {@code radius} round {@code centre}. */
	public static int weightedSlimesNear(ServerLevel level, BlockPos centre, double radius) {
		AABB box = AABB.ofSize(Vec3.atCenterOf(centre), radius * 2.0, radius * 2.0, radius * 2.0);
		int total = 0;
		for (Slime slime : level.getEntitiesOfClass(Slime.class, box, s -> s.isAlive() && s.getType() == EntityTypes.SLIME)) {
			total += slimeWeight(slime.getSize());
		}
		return total;
	}

	/** Whether a Largest Slime lives within the exclusion radius of {@code pos}. */
	public static boolean largestNear(ServerLevel level, Vec3 pos) {
		AABB box = AABB.ofSize(pos, SlimeTuning.LARGEST_EXCLUSION_RADIUS * 2.0,
				SlimeTuning.LARGEST_EXCLUSION_RADIUS * 2.0, SlimeTuning.LARGEST_EXCLUSION_RADIUS * 2.0);
		return !level.getEntitiesOfClass(Slime.class, box,
				s -> s.isAlive() && s.getSize() >= SlimeTuning.LARGEST_SIZE).isEmpty();
	}

	/** Credits every near player who can see the Budding Slime at {@code bud} with finding its geode. */
	public static void awardFinders(ServerLevel level, BlockPos bud) {
		Vec3 centre = Vec3.atCenterOf(bud);
		for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && p.position().closerThan(centre, SlimeTuning.FIND_RADIUS))) {
			ClipContext sight = new ClipContext(player.getEyePosition(), centre, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player);
			if (level.clip(sight).getBlockPos().equals(bud)) {
				EventTrigger.award(player, "slime_geode_found");
			}
		}
	}

	/** Whether the Budding Slime at {@code bud} may spawn now: mobs allowed, a player near, the geode under its cap. */
	public static boolean budMaySpawn(ServerLevel level, BlockPos bud) {
		if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
			return false;
		}
		if (!level.hasNearbyAlivePlayer(bud.getX() + 0.5, bud.getY() + 0.5, bud.getZ() + 0.5, SlimeTuning.BUD_PLAYER_RADIUS)) {
			return false;
		}
		return weightedSlimesNear(level, bud, SlimeTuning.BUD_COUNT_RADIUS) < SlimeTuning.MAX_WEIGHTED_SLIMES
				&& !largestNear(level, Vec3.atCenterOf(bud));
	}
}
