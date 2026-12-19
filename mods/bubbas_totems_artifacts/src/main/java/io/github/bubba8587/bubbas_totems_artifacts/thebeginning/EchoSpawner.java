// dte:C6,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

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
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/**
 * Echoes round players carrying the Totem of Unending outside The Beginning, and the Finality Echo
 * (specs/totems-artifacts/echoes.md).
 */
public final class EchoSpawner {
	/** The Echo: a player-sized monster, never saved (it lives only while its carrier is near). */
	public static final EntityType<EchoEntity> ECHO = register("echo",
			EntityType.Builder.of(EchoEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8)
					.noSave().notInPeaceful());

	private static final Map<UUID, Long> NEXT_SPAWN_TICK = new HashMap<>();
	/**
	 * Finality Echoes in The Beginning, each with whether it was fighting when last checked (references: the level finds
	 * entities by UUID only where they are loaded). In play there is one at a time.
	 */
	private static final Map<EchoEntity, Boolean> FINALITY_ECHOES = new java.util.LinkedHashMap<>();

	private EchoSpawner() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, BubbasTotemsArtifacts.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(ECHO, EchoEntity.createAttributes());
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				NEXT_SPAWN_TICK.remove(handler.player.getUUID()));
		// A ghostly mob that isn't an Echo (a haunted camp's) slain by a player charges their Totem of Unending
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity instanceof EchoEntity) && SleeperHook.get().isGhostly(entity)) {
				ServerPlayer player = source.getEntity() instanceof ServerPlayer direct ? direct
						: entity.getLastHurtByPlayer() instanceof ServerPlayer credited ? credited : null;
				if (player != null) {
					UnendingCharge.add(player, EchoTuning.CHARGE_PER_CAMP_MOB);
				}
			}
		});
	}

	/** Each tick on levels other than The Beginning: carriers get Echoes on their rhythm; a player who stops carrying loses their timer. */
	public static void tick(ServerLevel level) {
		if (BeginningTuning.isBeginning(level) || level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		long now = level.getGameTime();
		if (now % 20 != 0) {
			return;
		}
		List<ServerPlayer> carriers = new java.util.ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (isCarrier(player)) {
				carriers.add(player);
			} else {
				NEXT_SPAWN_TICK.remove(player.getUUID());
			}
		}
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

	/** The carrier's live Echoes within the range an Echo of theirs lives in. */
	public static List<EchoEntity> echoesOf(ServerLevel level, ServerPlayer player) {
		AABB box = player.getBoundingBox().inflate(EchoTuning.LOSE_RANGE);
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
		level.sendParticles(UnendingParticles.GLINT, x, pos.getY() + 1.0, z, 24, 0.4, 0.8, 0.4, 0.05);
		level.sendParticles(ParticleTypes.WHITE_ASH, x, pos.getY() + 1.0, z, 30, 0.4, 0.8, 0.4, 0.02);
		level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.9F, 0.8F);
		return echo;
	}

	// --- the Finality Echo ---

	/** In The Beginning: the fighting Finality Echo kept by its carrier, and a carrier by the pedestal meets it. */
	public static void tickFinality(ServerLevel beginning) {
		if (beginning.getGameTime() % EchoTuning.STEP_IN_CHECK_TICKS == 0) {
			keepFinalityClose(beginning);
		}
		if (beginning.getGameTime() % 10 != 0 || beginning.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		trySpawnFinality(beginning);
	}

	/**
	 * The fighting Finality Echo steps back in behind a far-off carrier whether or not its chunk is ticking; one unloaded
	 * with its chunk mid-fight comes back behind its carrier, fighting.
	 */
	static void keepFinalityClose(ServerLevel beginning) {
		if (FINALITY_ECHOES.isEmpty()) {
			return;
		}
		List<EchoEntity> unloadedMidFight = new java.util.ArrayList<>();
		var it = FINALITY_ECHOES.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			EchoEntity echo = entry.getKey();
			if (echo.level() != beginning) {
				continue;
			}
			if (!echo.isRemoved()) {
				entry.setValue(echo.fighting());
				echo.stepBackInIfFar();
				continue;
			}
			it.remove();
			Entity.RemovalReason reason = echo.getRemovalReason();
			if (entry.getValue() && (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER)) {
				unloadedMidFight.add(echo);
			}
		}
		for (EchoEntity echo : unloadedMidFight) {
			UUID carrierId = echo.carrierId();
			if (carrierId == null || !finalityOpen(beginning) || !(beginning.getPlayerByUUID(carrierId) instanceof ServerPlayer carrier) || !isCarrier(carrier)) {
				continue;
			}
			EchoEntity back = spawnWaiting(beginning, carrier);
			if (back != null) {
				back.mind().resumeFight("back in the fight after its chunk unloaded");
				FINALITY_ECHOES.put(back, true);
				back.stepBackInIfFar();
			}
		}
	}

	/** Spawns the Finality Echo if Finality is unlocked, it has not yet been defeated, none is already alive, and a carrier stands by the pedestal. */
	public static @Nullable EchoEntity trySpawnFinality(ServerLevel beginning) {
		if (!finalityOpen(beginning)) {
			return null;
		}
		if (FINALITY_ECHOES.keySet().stream().anyMatch(e -> !e.isRemoved()) || !beginning.getEntities(ECHO, EchoEntity::isFinality).isEmpty()) {
			return null;
		}
		Vec3 pedestal = Vec3.atBottomCenterOf(BeginningSanctuaryBuilder.FINALITY_PEDESTAL);
		for (ServerPlayer player : beginning.players()) {
			if (isCarrier(player) && player.position().closerThan(pedestal, EchoTuning.FINALITY_SPAWN_RANGE)) {
				EchoEntity echo = spawnWaiting(beginning, player);
				if (echo != null) {
					return echo;
				}
			}
		}
		return null;
	}

	/** Finality unlocked and its Echo not yet defeated in this world. */
	private static boolean finalityOpen(ServerLevel beginning) {
		return !Boolean.TRUE.equals(beginning.getServer().overworld().getAttached(ModAttachments.FINALITY_ECHO_MET))
				&& BeginningState.get(beginning.getServer()).isFinalityUnlocked();
	}

	private static boolean isCarrier(ServerPlayer player) {
		return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive() && TotemOfUnendingItem.carries(player);
	}

	/** The Finality Echo: in front of {@code player}, facing them, waiting until they move off the spot. */
	public static @Nullable EchoEntity spawnWaiting(ServerLevel level, ServerPlayer player) {
		BlockPos spot = inFront(level, player);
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
		if (BeginningTuning.isBeginning(level)) {
			FINALITY_ECHOES.put(echo, false);
		}
		level.sendParticles(UnendingParticles.GLINT, x, spot.getY() + 1.0, z, 40, 0.4, 0.9, 0.4, 0.04);
		level.sendParticles(ParticleTypes.WHITE_ASH, x, spot.getY() + 1.0, z, 50, 0.5, 0.9, 0.5, 0.02);
		level.playSound(null, spot, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.2F, 0.6F);
		return echo;
	}

	/** Where the Finality Echo stands to face the player: straight ahead first, then fanning out and nearer or farther; never in the player. */
	private static BlockPos inFront(ServerLevel level, ServerPlayer player) {
		BlockPos own = player.blockPosition();
		for (double distance : new double[] {EchoTuning.WAIT_SPAWN_DISTANCE, EchoTuning.WAIT_SPAWN_DISTANCE + 1.0, EchoTuning.WAIT_SPAWN_DISTANCE - 1.0,
				EchoTuning.WAIT_SPAWN_DISTANCE + 2.0}) {
			for (float turn : new float[] {0.0F, 30.0F, -30.0F, 60.0F, -60.0F, 90.0F, -90.0F}) {
				Vec3 at = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot() + turn).scale(distance));
				BlockPos spot = findGround(level, Mth.floor(at.x), own.getY(), Mth.floor(at.z));
				if (spot != null && !(spot.getX() == own.getX() && spot.getZ() == own.getZ())) {
					return spot;
				}
			}
		}
		return own.relative(player.getDirection(), 2);
	}

	private static @Nullable BlockPos findGround(ServerLevel level, int x, int refY, int z) {
		for (int dy = 4; dy >= -6; dy--) {
			BlockPos feet = new BlockPos(x, refY + dy, z);
			BlockPos below = feet.below();
			if (!level.isLoaded(feet)) {
				return null;
			}
			if (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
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
		FINALITY_ECHOES.clear();
	}
}
