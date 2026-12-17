// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.unending;

import java.util.List;
import java.util.Optional;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningTuning;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

/** Gem-armored Apparition mobs drawn to carriers of the Totem of Unending; they drop nothing and dissolve in particles. */
public final class Apparitions {
	public static final String TAG = BubbasTotemsArtifacts.MOD_ID + ".apparition";
	private static final ResourceKey<LootItemFunction> GEM_MOB_GEAR = ResourceKey.create(Registries.ITEM_MODIFIER,
			Identifier.fromNamespaceAndPath("bubbas_infused_gems", "mob_gear"));

	private static final Item[][] ARMOR_TIERS = {
			{ Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS },
			{ Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS },
			{ Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS }
	};
	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	private Apparitions() {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(Apparitions::tickServer);
	}

	public static boolean isApparition(LivingEntity entity) {
		return entity.entityTags().contains(TAG);
	}

	/** Plays the spectral dissolve effect when an Apparition dies (loot and XP are suppressed by mixin). */
	public static void onDeathDissolve(ServerLevel level, LivingEntity entity) {
		level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 1.0, entity.getZ(), 24, 0.35, 0.7, 0.35, 0.05);
		level.sendParticles(ParticleTypes.SCULK_SOUL, entity.getX(), entity.getY() + 1.0, entity.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
		level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.9F, 1.2F);
	}

	private static void tickServer(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		if (now % 20 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerLevel level = player.level();
			if (level.getDifficulty() == Difficulty.PEACEFUL || player.isCreative() || player.isSpectator()
					|| level.dimension().equals(BeginningTuning.THE_BEGINNING)) {
				continue;
			}
			// Ambient particles on live apparitions near this player.
			AABB box = player.getBoundingBox().inflate(BeginningTuning.APPARITION_CHECK_RANGE);
			List<Mob> near = level.getEntitiesOfClass(Mob.class, box, Apparitions::isApparition);
			for (Mob mob : near) {
				level.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY() + 1.1, mob.getZ(), 2, 0.25, 0.4, 0.25, 0.01);
			}
			if (now % BeginningTuning.APPARITION_INTERVAL_TICKS != 0) {
				continue;
			}
			if (Unending.findCarried(player) == null || near.size() >= BeginningTuning.APPARITION_MAX_NEAR) {
				continue;
			}
			trySpawnNear(level, player);
		}
	}

	private static void trySpawnNear(ServerLevel level, ServerPlayer player) {
		RandomSource random = level.getRandom();
		int max = BeginningTuning.APPARITION_MAX_DIST;
		int minSq = BeginningTuning.APPARITION_MIN_DIST * BeginningTuning.APPARITION_MIN_DIST;
		BlockPos origin = player.blockPosition();
		for (BlockPos candidate : BlockPos.randomInCube(random, 12, origin, max)) {
			int dx = candidate.getX() - origin.getX();
			int dz = candidate.getZ() - origin.getZ();
			if (dx * dx + dz * dz < minSq) {
				continue;
			}
			BlockPos spot = findStandingSpot(level, candidate.getX(), origin.getY(), candidate.getZ());
			if (spot == null) {
				continue;
			}
			Mob mob = createMob(level, random);
			if (mob == null) {
				return;
			}
			mob.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), EntitySpawnReason.EVENT, null);
			equipApparition(level, mob, random);
			mob.addTag(TAG);
			level.addFreshEntity(mob);
			level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 1.0, mob.getZ(), 18, 0.3, 0.6, 0.3, 0.04);
			return;
		}
	}

	private static BlockPos findStandingSpot(ServerLevel level, int x, int baseY, int z) {
		for (int dy = 4; dy >= -4; dy--) {
			BlockPos p = new BlockPos(x, baseY + dy, z);
			if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()
					&& level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
					&& !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()
					&& level.getFluidState(p).isEmpty()) {
				return p;
			}
		}
		return null;
	}

	private static Mob createMob(ServerLevel level, RandomSource random) {
		EntityType<? extends Mob> type;
		if (level.dimension().equals(Level.NETHER)) {
			type = random.nextBoolean() ? EntityTypes.WITHER_SKELETON : EntityTypes.SKELETON;
		} else {
			int roll = random.nextInt(3);
			type = roll == 0 ? EntityTypes.ZOMBIE : (roll == 1 ? EntityTypes.SKELETON : EntityTypes.STRAY);
		}
		return type.create(level, EntitySpawnReason.EVENT);
	}

	/** Equips an Apparition with gem-socketed armor and zeros all drop chances. */
	public static void equipApparition(ServerLevel level, Mob mob, RandomSource random) {
		int tier = random.nextFloat() < 0.25F ? 2 : (random.nextFloat() < 0.5F ? 1 : 0);
		Optional<? extends Holder<LootItemFunction>> gemMod = level.getServer().reloadableRegistries().lookup()
				.lookup(Registries.ITEM_MODIFIER).flatMap(r -> r.get(GEM_MOB_GEAR));
		LootContext ctx = null;
		for (int i = 0; i < ARMOR_SLOTS.length; i++) {
			if (random.nextFloat() >= BeginningTuning.APPARITION_ARMOR_CHANCE) {
				continue;
			}
			ItemStack piece = new ItemStack(ARMOR_TIERS[tier][i]);
			if (gemMod.isPresent()) {
				if (ctx == null) {
					LootParams params = new LootParams.Builder(level)
							.withParameter(LootContextParams.ORIGIN, mob.position())
							.withParameter(LootContextParams.THIS_ENTITY, mob)
							.create(LootContextParamSets.EQUIPMENT);
					ctx = new LootContext.Builder(params).withOptionalRandomSource(random).create(Optional.empty());
				}
				piece = gemMod.get().value().apply(piece, ctx);
			}
			mob.setItemSlot(ARMOR_SLOTS[i], piece);
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			mob.setDropChance(slot, 0.0F);
		}
	}
}
