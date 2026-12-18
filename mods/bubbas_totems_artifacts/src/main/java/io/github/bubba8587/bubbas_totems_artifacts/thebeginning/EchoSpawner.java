// dte:C6,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/**
 * Echoes round players carrying the Totem of Unending outside The Beginning, the Finality Echo, and the old
 * Apparitions dissolving (specs/totems-artifacts/echoes.md).
 */
public final class EchoSpawner {
	/** The Echo: a player-sized monster, never saved (it lives only while its carrier is near). */
	public static final EntityType<EchoEntity> ECHO = register("echo",
			EntityType.Builder.of(EchoEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8)
					.noSave().notInPeaceful());

	private static final Map<UUID, Long> NEXT_SPAWN_TICK = new HashMap<>();
	private static final List<Entity> OLD_APPARITIONS = new ArrayList<>();

	private EchoSpawner() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, BubbasTotemsArtifacts.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(ECHO, EchoEntity.createAttributes());
		// Old worlds: an Apparition that loads dissolves on the next tick (removing it while it is being added is unsafe)
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LivingEntity living && isOldApparition(living)) {
				OLD_APPARITIONS.add(entity);
			}
		});
		// A ghostly mob that isn't an Echo (a haunted camp's) slain by a player charges their Totem of Unending
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity instanceof EchoEntity) && SleeperHook.get().isGhostly(entity) && source.getEntity() instanceof ServerPlayer player) {
				UnendingCharge.add(player, EchoTuning.CHARGE_PER_CAMP_MOB);
			}
		});
	}

	/** An Apparition from before Echoes (the mark on a vanilla undead). */
	public static boolean isOldApparition(LivingEntity entity) {
		return Boolean.TRUE.equals(entity.getAttached(ModAttachments.APPARITION));
	}

	/** Each tick on levels other than The Beginning: old Apparitions dissolve; carriers get Echoes on their rhythm. */
	public static void tick(ServerLevel level) {
		if (!OLD_APPARITIONS.isEmpty()) {
			for (Entity old : List.copyOf(OLD_APPARITIONS)) {
				if (old.level() == level) {
					OLD_APPARITIONS.remove(old);
					if (!old.isRemoved()) {
						SleeperHook.get().ghostlyBurst(level, old);
						old.discard();
					}
				}
			}
		}
		if (BeginningTuning.isBeginning(level) || level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		long now = level.getGameTime();
		if (now % 20 != 0) {
			return;
		}
		List<ServerPlayer> carriers = level.getPlayers(p -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p) && p.isAlive()
				&& TotemOfUnendingItem.findInInventory(p) != null);
		for (ServerPlayer player : carriers) {
			long due = NEXT_SPAWN_TICK.getOrDefault(player.getUUID(), 0L);
			if (due == 0L) {
				NEXT_SPAWN_TICK.put(player.getUUID(), now + nextInterval(level.getRandom()));
				continue;
			}
			if (now < due) {
				continue;
			}
			NEXT_SPAWN_TICK.put(player.getUUID(), now + nextInterval(level.getRandom()));
			if (echoesOf(level, player).size() >= EchoTuning.MAX_NEARBY) {
				continue;
			}
			spawnNear(level, player);
		}
	}

	/** The carrier's live Echoes within the check range. */
	public static List<EchoEntity> echoesOf(ServerLevel level, ServerPlayer player) {
		AABB box = player.getBoundingBox().inflate(EchoTuning.CHECK_RANGE);
		return level.getEntitiesOfClass(EchoEntity.class, box, echo -> player.getUUID().equals(echo.carrierId()));
	}

	/** One Echo of {@code player} on clear ground in the ring round them, or null if none was found. */
	public static @Nullable EchoEntity spawnNear(ServerLevel level, ServerPlayer player) {
		RandomSource random = level.getRandom();
		BlockPos origin = player.blockPosition();
		for (int attempt = 0; attempt < EchoTuning.SPAWN_TRIES; attempt++) {
			int dist = EchoTuning.SPAWN_MIN_DIST + random.nextInt(EchoTuning.SPAWN_MAX_DIST - EchoTuning.SPAWN_MIN_DIST + 1);
			double angle = random.nextDouble() * Math.PI * 2.0;
			int x = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
			int z = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
			BlockPos spot = findGround(level, x, origin.getY(), z);
			if (spot != null) {
				return spawnAt(level, spot, player);
			}
		}
		return null;
	}

	/** An Echo of {@code carrier} at {@code pos}, facing them, stalking. */
	public static @Nullable EchoEntity spawnAt(ServerLevel level, BlockPos pos, ServerPlayer carrier) {
		EchoEntity echo = ECHO.create(level, EntitySpawnReason.EVENT);
		if (echo == null) {
			return null;
		}
		double x = pos.getX() + 0.5;
		double z = pos.getZ() + 0.5;
		float yaw = (float) (Mth.atan2(carrier.getZ() - z, carrier.getX() - x) * Mth.RAD_TO_DEG) - 90.0F;
		echo.snapTo(x, pos.getY(), z, yaw, 0.0F);
		echo.setYHeadRot(yaw);
		echo.setYBodyRot(yaw);
		echo.mirror(carrier);
		echo.setTarget(carrier);
		if (!level.addFreshEntity(echo)) {
			return null;
		}
		level.sendParticles(ParticleTypes.END_ROD, x, pos.getY() + 1.0, z, 24, 0.4, 0.8, 0.4, 0.05);
		level.sendParticles(ParticleTypes.WHITE_ASH, x, pos.getY() + 1.0, z, 30, 0.4, 0.8, 0.4, 0.02);
		level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.9F, 0.8F);
		return echo;
	}

	// --- the Finality Echo ---

	/**
	 * In The Beginning, after Finality: the first player found carrying a Totem of Unending (the one they took off the
	 * pedestal) meets their own Echo, once per world. It stands in front of them and waits.
	 */
	public static void tickFinality(ServerLevel beginning) {
		if (beginning.getGameTime() % 10 != 0 || beginning.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		ServerLevel overworld = beginning.getServer().overworld();
		if (Boolean.TRUE.equals(overworld.getAttached(ModAttachments.FINALITY_ECHO_MET))
				|| !BeginningState.get(beginning.getServer()).isFinalityUnlocked()) {
			return;
		}
		for (ServerPlayer player : beginning.players()) {
			if (EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive() && TotemOfUnendingItem.findInInventory(player) != null
					&& spawnWaiting(beginning, player) != null) {
				overworld.setAttached(ModAttachments.FINALITY_ECHO_MET, true);
				return;
			}
		}
	}

	/** The Finality Echo: in front of {@code player}, facing them, waiting until they move off the spot. */
	public static @Nullable EchoEntity spawnWaiting(ServerLevel level, ServerPlayer player) {
		Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
		Vec3 front = player.position().add(look.scale(EchoTuning.WAIT_SPAWN_DISTANCE));
		BlockPos spot = findGround(level, Mth.floor(front.x), player.blockPosition().getY(), Mth.floor(front.z));
		if (spot == null) {
			spot = player.blockPosition();
		}
		EchoEntity echo = ECHO.create(level, EntitySpawnReason.EVENT);
		if (echo == null) {
			return null;
		}
		echo.waitAt(player.position());
		double x = spot.getX() + 0.5;
		double z = spot.getZ() + 0.5;
		float yaw = (float) (Mth.atan2(player.getZ() - z, player.getX() - x) * Mth.RAD_TO_DEG) - 90.0F;
		echo.snapTo(x, spot.getY(), z, yaw, 0.0F);
		echo.setYHeadRot(yaw);
		echo.setYBodyRot(yaw);
		echo.mirror(player);
		echo.setTarget(player);
		if (!level.addFreshEntity(echo)) {
			return null;
		}
		level.sendParticles(ParticleTypes.END_ROD, x, spot.getY() + 1.0, z, 40, 0.4, 0.9, 0.4, 0.04);
		level.sendParticles(ParticleTypes.WHITE_ASH, x, spot.getY() + 1.0, z, 50, 0.5, 0.9, 0.5, 0.02);
		level.playSound(null, spot, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.2F, 0.6F);
		return echo;
	}

	private static @Nullable BlockPos findGround(ServerLevel level, int x, int refY, int z) {
		for (int dy = 4; dy >= -6; dy--) {
			BlockPos feet = new BlockPos(x, refY + dy, z);
			BlockPos below = feet.below();
			if (!level.isLoaded(feet)) {
				return null;
			}
			if (level.getBlockState(below).isSolidRender()
					&& level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
					&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
				return feet;
			}
		}
		return null;
	}

	private static int nextInterval(RandomSource random) {
		return EchoTuning.INTERVAL_MIN_TICKS + random.nextInt(EchoTuning.INTERVAL_MAX_TICKS - EchoTuning.INTERVAL_MIN_TICKS + 1);
	}

	public static void clear() {
		NEXT_SPAWN_TICK.clear();
		OLD_APPARITIONS.clear();
	}
}
