// dte:C6,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import io.github.bubba8587.bubbas_infused_gems.loot.GemRollSpec;
import io.github.bubba8587.bubbas_infused_gems.registry.ModComponents;
import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Spawns and manages Gem-Armored Apparitions around players carrying the Totem of Unending
 * outside The Beginning (specs/totems-artifacts/the-beginning.md).
 */
public final class ApparitionSpawner {
	private static final Map<UUID, Long> NEXT_SPAWN_TICK = new HashMap<>();
	private static final GemRollSpec APPARITION_GEMS = new GemRollSpec(
			Optional.empty(), List.of(2, 3, 4), List.of(1, 2), "normal", 0.0F, Optional.empty());
	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	private ApparitionSpawner() {
	}

	/** Whether an entity is a Totem of Unending Apparition (drops nothing, dissolves on death). */
	public static boolean isApparition(LivingEntity entity) {
		return Boolean.TRUE.equals(entity.getAttached(ModAttachments.APPARITION));
	}

	/** Periodic check on non-Beginning levels: spawns Apparitions near players carrying Totem of Unending. */
	public static void tick(ServerLevel level) {
		if (BeginningTuning.isBeginning(level) || level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		long now = level.getGameTime();
		if (now % 20 != 0) {
			return;
		}

		// Spawn check and ambient soul wisps for live Apparitions near eligible holders
		List<ServerPlayer> holders = level.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
				&& TotemOfUnendingItem.findInInventory(p) != null);
		for (ServerPlayer player : holders) {
			AABB box = player.getBoundingBox().inflate(BeginningTuning.APPARITION_CHECK_RANGE);
			List<Mob> nearby = level.getEntitiesOfClass(Mob.class, box, ApparitionSpawner::isApparition);
			for (Mob mob : nearby) {
				level.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY() + 1.1, mob.getZ(), 2, 0.25, 0.4, 0.25, 0.01);
			}
			long due = NEXT_SPAWN_TICK.getOrDefault(player.getUUID(), 0L);
			if (due == 0L) {
				NEXT_SPAWN_TICK.put(player.getUUID(), now + nextInterval(level.getRandom()));
				continue;
			}
			if (now < due) {
				continue;
			}
			NEXT_SPAWN_TICK.put(player.getUUID(), now + nextInterval(level.getRandom()));

			if (nearby.size() >= BeginningTuning.APPARITION_MAX_NEARBY) {
				continue;
			}
			spawnNear(level, player);
		}
	}

	/** Spawns one Gem-Armored Apparition near {@code player}, or returns null if no clear ground was found. */
	public static @Nullable Mob spawnNear(ServerLevel level, ServerPlayer player) {
		RandomSource random = level.getRandom();
		BlockPos origin = player.blockPosition();
		for (int attempt = 0; attempt < 16; attempt++) {
			int dist = BeginningTuning.APPARITION_MIN_DIST
					+ random.nextInt(BeginningTuning.APPARITION_MAX_DIST - BeginningTuning.APPARITION_MIN_DIST + 1);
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

	/** Spawns a Gem-Armored Apparition directly at {@code pos}, targeting {@code target} if given. */
	public static @Nullable Mob spawnAt(ServerLevel level, BlockPos pos, @Nullable LivingEntity target) {
		RandomSource random = level.getRandom();
		Mob mob;
		if (level.dimension().equals(net.minecraft.world.level.Level.NETHER)) {
			mob = random.nextBoolean()
					? EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT)
					: EntityTypes.SKELETON.create(level, EntitySpawnReason.EVENT);
		} else {
			mob = switch (random.nextInt(3)) {
				case 0 -> EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
				case 1 -> EntityTypes.STRAY.create(level, EntitySpawnReason.EVENT);
				default -> EntityTypes.SKELETON.create(level, EntitySpawnReason.EVENT);
			};
		}
		if (mob == null) {
			return null;
		}
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		mob.setAttached(ModAttachments.APPARITION, true);
		mob.setCustomName(Component.translatable("entity.bubbas_totems_artifacts.apparition"));
		equipGemArmor(mob, random);
		if (target != null) {
			mob.setTarget(target);
		}
		if (!level.addFreshEntity(mob)) {
			return null;
		}

		level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
				24, 0.4, 0.8, 0.4, 0.05);
		level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
				18, 0.4, 0.8, 0.4, 0.04);
		level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.9F, 0.8F);
		return mob;
	}

	private static void equipGemArmor(Mob mob, RandomSource random) {
		int tier = random.nextInt(3); // 0 = iron, 1 = diamond, 2 = netherite
		Item[] pieces = switch (tier) {
			case 0 -> new Item[] {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
			case 1 -> new Item[] {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
			default -> new Item[] {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
		};
		for (int i = 0; i < ARMOR_SLOTS.length; i++) {
			// Always equip helmet (sunlight immunity) + chestplate; 70% chance for legs/boots
			if (i >= 2 && random.nextFloat() >= 0.7F) {
				continue;
			}
			ItemStack armor = new ItemStack(pieces[i]);
			int free = Sockets.slots(armor);
			int count = Math.min(free, 1 + random.nextInt(2));
			if (count > 0) {
				var gems = Sockets.gems(armor);
				for (int g = 0; g < count; g++) {
					gems = gems.with(APPARITION_GEMS.roll(random));
				}
				armor.set(ModComponents.SOCKETED_GEMS, gems);
			}
			mob.setItemSlot(ARMOR_SLOTS[i], armor);
		}
		ItemStack weapon = new ItemStack(tier == 2 ? Items.NETHERITE_SWORD : (tier == 1 ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
		mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
		// Zero drops across every equipment slot
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			mob.setDropChance(slot, 0.0F);
		}
	}

	/** Dissolves a slain Apparition in white and soul particles. */
	public static void onDeath(LivingEntity entity) {
		if (!isApparition(entity) || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 1.0, entity.getZ(),
				30, 0.5, 0.8, 0.5, 0.08);
		level.sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + 1.0, entity.getZ(),
				24, 0.4, 0.7, 0.4, 0.05);
		level.playSound(null, entity.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.8F, 1.3F);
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
		return BeginningTuning.APPARITION_INTERVAL_MIN_TICKS
				+ random.nextInt(BeginningTuning.APPARITION_INTERVAL_MAX_TICKS - BeginningTuning.APPARITION_INTERVAL_MIN_TICKS + 1);
	}

	public static void clear() {
		NEXT_SPAWN_TICK.clear();
	}
}
