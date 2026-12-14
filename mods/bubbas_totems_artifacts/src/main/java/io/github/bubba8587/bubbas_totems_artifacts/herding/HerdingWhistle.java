// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.herding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Herding whistle: a used Totem of Herding plays a tune and brings the player's mounts to a spot behind them. */
public final class HerdingWhistle {
	/** A whistle in progress. */
	private record Whistle(ServerPlayer player, long start) {
	}

	private static final List<Whistle> WHISTLES = new ArrayList<>();

	private HerdingWhistle() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(HerdingWhistle::tick);
	}

	/** Use: true when mounts are on their way (the long cooldown), false when none answered. */
	public static boolean whistle(ServerLevel level, ServerPlayer player) {
		if (mounts(level, player).isEmpty()) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_none"));
			note(level, player, 6);
			return false;
		}
		WHISTLES.add(new Whistle(player, level.getGameTime()));
		return true;
	}

	/** Player's mounts in whistle range, nearest first, at most WHISTLE_MAX_MOUNTS. */
	public static List<Mob> mounts(ServerLevel level, ServerPlayer player) {
		AABB range = player.getBoundingBox().inflate(TotemsTuning.WHISTLE_RANGE, TotemsTuning.WHISTLE_RANGE_Y, TotemsTuning.WHISTLE_RANGE);
		List<Mob> found = level.getEntitiesOfClass(Mob.class, range, m -> isMountOf(m, player));
		found.sort(Comparator.comparingDouble(m -> m.distanceToSqr(player)));
		return found.size() > TotemsTuning.WHISTLE_MAX_MOUNTS ? found.subList(0, TotemsTuning.WHISTLE_MAX_MOUNTS) : found;
	}

	/** A saddleable mount the player owns, grown, free to come (not leashed, ridden, carried or told to sit). */
	public static boolean isMountOf(Mob mob, ServerPlayer player) {
		if (!(mob instanceof Saddleable) || !(mob instanceof OwnableEntity owned) || !mob.isAlive() || mob.isBaby()
				|| mob.isLeashed() || mob.isVehicle() || mob.isPassenger()) {
			return false;
		}
		if (mob instanceof TamableAnimal pet && pet.isOrderedToSit()) {
			return false;
		}
		EntityReference<LivingEntity> owner = owned.getOwnerReference();
		return owner != null && owner.matches(player);
	}

	private static void tick(ServerLevel level) {
		if (WHISTLES.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		WHISTLES.removeIf(w -> {
			if (w.player().level() != level) {
				return w.player().isRemoved();
			}
			if (w.player().isRemoved() || !w.player().isAlive()) {
				return true;
			}
			long t = now - w.start();
			for (int i = 0; i < TotemsTuning.WHISTLE_NOTES.length; i++) {
				if (t == TotemsTuning.WHISTLE_NOTE_TICKS[i]) {
					note(level, w.player(), TotemsTuning.WHISTLE_NOTES[i]);
				}
			}
			if (t >= TotemsTuning.WHISTLE_ARRIVE_TICK) {
				arrive(level, w.player());
				return true;
			}
			return false;
		});
	}

	private static void note(ServerLevel level, ServerPlayer player, int note) {
		level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE, SoundSource.PLAYERS,
				3.0F, NoteBlock.getPitchFromNote(note));
	}

	/** Each mount lands on its own free spot behind the player, facing them; one with no room stays where it is. */
	static int arrive(ServerLevel level, ServerPlayer player) {
		List<BlockPos> taken = new ArrayList<>();
		int came = 0;
		for (Mob mount : mounts(level, player)) {
			BlockPos spot = spotBehind(level, player, mount, taken);
			if (spot == null) {
				continue;
			}
			taken.add(spot);
			float yaw = (float) (Mth.atan2(player.getZ() - (spot.getZ() + 0.5), player.getX() - (spot.getX() + 0.5)) * Mth.RAD_TO_DEG) - 90.0F;
			mount.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, yaw, 0.0F);
			mount.setYHeadRot(yaw);
			mount.setYBodyRot(yaw);
			mount.getNavigation().stop();
			mount.resetFallDistance();
			level.sendParticles(ParticleTypes.POOF, mount.getX(), mount.getY() + mount.getBbHeight() * 0.5, mount.getZ(), 8,
					mount.getBbWidth() * 0.4, mount.getBbHeight() * 0.3, mount.getBbWidth() * 0.4, 0.02);
			mount.playAmbientSound();
			came++;
		}
		if (came == 0) {
			player.sendOverlayMessage(Component.translatable("message.bubbas_totems_artifacts.whistle_no_room"));
		}
		return came;
	}

	/** Nearest free spot behind the player's facing: straight back first, then swinging out to either side, then up or down a few blocks. */
	static BlockPos spotBehind(ServerLevel level, ServerPlayer player, Mob mount, List<BlockPos> taken) {
		float back = player.getYRot() + 180.0F;
		BlockPos feet = player.blockPosition();
		for (int dist : TotemsTuning.WHISTLE_DISTANCES) {
			for (int swing = 0; swing <= TotemsTuning.WHISTLE_MAX_ANGLE; swing += 25) {
				for (int side = swing == 0 ? 1 : -1; side <= 1; side += 2) {
					Vec3 dir = Vec3.directionFromRotation(0.0F, back + side * swing);
					int x = Mth.floor(player.getX() + dir.x * dist);
					int z = Mth.floor(player.getZ() + dir.z * dist);
					for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
						BlockPos pos = new BlockPos(x, feet.getY() + dy, z);
						if (free(taken, pos, mount) && canStand(level, mount, pos)) {
							return pos;
						}
					}
				}
			}
		}
		return null;
	}

	private static boolean free(List<BlockPos> taken, BlockPos pos, Mob mount) {
		double gap = Math.max(2.0, mount.getBbWidth() + 0.5);
		for (BlockPos other : taken) {
			if (other.distSqr(pos) < gap * gap) {
				return false;
			}
		}
		return true;
	}

	/** As vanilla's pet teleport (TamableAnimal.canTeleportTo): a walkable, unblocked spot, not on leaves; a swimmer needs water. */
	private static boolean canStand(ServerLevel level, Mob mount, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		if (mount.getNavigation() instanceof WaterBoundPathNavigation) {
			if (!level.getFluidState(pos).is(FluidTags.WATER)) {
				return false;
			}
		} else {
			if (WalkNodeEvaluator.getPathTypeStatic(mount, pos) != PathType.WALKABLE) {
				return false;
			}
			if (level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
				return false;
			}
		}
		BlockPos delta = pos.subtract(mount.blockPosition());
		return level.noCollision(mount, mount.getBoundingBox().move(delta));
	}
}
