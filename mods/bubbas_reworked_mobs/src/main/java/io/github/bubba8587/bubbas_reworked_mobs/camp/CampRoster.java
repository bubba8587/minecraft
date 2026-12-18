// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import io.github.bubba8587.bubbas_reworked_mobs.mixin.HoglinHuntInvoker;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.RangedZombie;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/** A camp's roster and leader (specs/monster-camps/camp-basics.md). */
public final class CampRoster {
	/** Entity tag on a camp's leader. */
	public static final String LEADER_TAG = CampTuning.CAMP_TAG + ".leader";

	private CampRoster() {
	}

	/** Spawns the camp's roster now; returns the mobs. */
	public static List<Mob> spawn(ServerLevel level, CampSite site) {
		List<Mob> mobs = new ArrayList<>();
		CampKind kind = site.kind;
		if (site.isOutpost()) {
			return spawnOutpost(level, site, level.getRandom());
		}
		if (kind == null || site.size == null) {
			return mobs;
		}
		RandomSource random = level.getRandom();
		if (site.planned > 0) {
			return spawnPosted(level, site, kind, random);
		}
		int count = site.size.roster;
		int ground = 0;
		int tower = 0;
		// The leader first, by the fire.
		Mob leader = one(level, site, kind, kind.nether() ? EntityTypes.PIGLIN_BRUTE : kind.mob(), groundSpot(level, site, ground++), random, true, false);
		if (leader != null) {
			mobs.add(leader);
		}
		for (int i = 0; i < count; i++) {
			boolean lookout = kind.lookouts() && tower < site.towers.size();
			BlockPos at = lookout ? site.towers.get(tower++) : groundSpot(level, site, ground++);
			EntityType<? extends Mob> type = kind.nether() ? EntityTypes.PIGLIN_BRUTE : kind.mob();
			Mob mob = one(level, site, kind, type, at, random, false, lookout);
			if (mob != null) {
				mobs.add(mob);
				if (lookout) {
					postLookout(mob, at);
				}
			}
		}
		site.spawned = true;
		site.rearmed = false;
		for (Mob mob : mobs) {
			site.members.add(mob.getUUID());
		}
		livestock(level, site, random);
		io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins.seat(level, site); // the outpost's boss, off the roster
		return mobs;
	}

	/** Tags a tower lookout, anchors its 2-block home, and widens its follow range to {@link CampTuning#LOOKOUT_RANGE}. */
	private static void postLookout(Mob mob, BlockPos at) {
		mob.addTag(CampTuning.LOOKOUT_TAG);
		mob.setHomeTo(at, 2);
		AttributeInstance follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
		if (follow != null && follow.getBaseValue() < CampTuning.LOOKOUT_RANGE) {
			follow.setBaseValue(CampTuning.LOOKOUT_RANGE);
		}
	}

	/** A mini dungeon's roster (specs/monster-camps/dungeons.md "Roster and AI"). */
	private static List<Mob> spawnPosted(ServerLevel level, CampSite site, CampKind kind, RandomSource random) {
		List<Mob> mobs = new ArrayList<>();
		int built = site.floors.size();
		int[] planned = CampTuning.posts(site.size, site.planned);
		int[] count = new int[4];
		for (int f = 0; f < planned.length; f++) {
			count[f == 0 ? 0 : Math.min(f, built)] += planned[f];
		}
		List<List<BlockPos>> rooms = new ArrayList<>();
		for (CampSite.Floor floor : site.floors) {
			rooms.add(roomSpots(level, floor, random));
		}
		BlockPos leaderAt = site.leader != null && built > 0 ? site.leader : groundSpot(level, site, 0);
		Mob leader = one(level, site, kind, kind.mob(), leaderAt, random, true, false);
		if (leader != null) {
			CampPosts.post(leader, site, built);
			mobs.add(leader);
		}
		for (int f = 1; f <= built; f++) {
			List<BlockPos> spots = rooms.get(f - 1);
			for (int i = 0; i < count[f]; i++) {
				BlockPos at = spots.isEmpty() ? site.floors.get(f - 1).spot() : spots.get(i % spots.size());
				Mob mob = one(level, site, kind, kind.mob(), at, random, false, false);
				if (mob != null) {
					CampPosts.post(mob, site, f);
					mobs.add(mob);
				}
			}
		}
		List<BlockPos> shade = dayShade(level, site, rooms.isEmpty() ? List.of() : rooms.getFirst());
		List<List<BlockPos>> shelters = shade == null ? List.of() : shelterSpots(level, site);
		int[] taken = new int[shelters.size()];
		int tower = 0;
		int ground = 1;
		int next = 0;
		for (int i = 0; i < count[0]; i++) {
			boolean lookout = kind.lookouts() && tower < site.towers.size();
			BlockPos at;
			int shelter = -1;
			for (int k = 0; k < shelters.size() && !lookout && shelter < 0; k++) {
				int s = (next + k) % shelters.size();
				if (taken[s] < shelters.get(s).size()) {
					shelter = s;
					next = s + 1;
				}
			}
			if (lookout) {
				at = site.towers.get(tower++);
			} else if (shelter >= 0) {
				at = shelters.get(shelter).get(taken[shelter]++);
			} else if (shade != null) {
				at = shade.isEmpty() ? groundSpot(level, site, ground++) : shade.get(Math.min(ground++ - 1, shade.size() - 1));
			} else {
				at = groundSpot(level, site, ground++);
			}
			Mob mob = one(level, site, kind, kind.mob(), at, random, false, lookout);
			if (mob != null) {
				if (lookout) {
					postLookout(mob, at);
				} else if (shelter >= 0) {
					CampPosts.postShelter(mob, site, shelter);
				} else {
					CampPosts.post(mob, site, 0);
				}
				mobs.add(mob);
			}
		}
		site.spawned = true;
		site.rearmed = false;
		for (Mob mob : mobs) {
			site.members.add(mob.getUUID());
		}
		livestock(level, site, random);
		return mobs;
	}

	/** Whether every chunk of a pillager outpost's watchtower is loaded (its lookouts' spots are read from the world). */
	public static boolean outpostLoaded(ServerLevel level, CampSite site) {
		BoundingBox tower = site.tower;
		if (tower == null) {
			return true;
		}
		for (int cx = tower.minX() >> 4; cx <= tower.maxX() >> 4; cx++) {
			for (int cz = tower.minZ() >> 4; cz <= tower.maxZ() >> 4; cz++) {
				if (level.getChunkSource().getChunkNow(cx, cz) == null) {
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * A pillager outpost's roster (specs/monster-camps/banners-and-resets.md): a captain on the ground,
	 * {@link CampTuning#OUTPOST_LOOKOUTS} on its top floor, the rest about the outpost's ground.
	 */
	private static List<Mob> spawnOutpost(ServerLevel level, CampSite site, RandomSource random) {
		List<Mob> mobs = new ArrayList<>();
		List<BlockPos> top = towerTop(level, site);
		BlockPos foot = towerFoot(level, site);
		Mob captain = pillager(level, site, outpostGround(level, site, foot, random), random, true);
		if (captain != null) {
			mobs.add(captain);
		}
		for (int i = 0; i < CampTuning.OUTPOST_ROSTER; i++) {
			boolean lookout = i < Math.min(CampTuning.OUTPOST_LOOKOUTS, top.size());
			Mob mob = pillager(level, site, lookout ? top.get(i) : outpostGround(level, site, foot, random), random, false);
			if (mob != null) {
				if (lookout) {
					postLookout(mob, top.get(i));
				}
				mobs.add(mob);
			}
		}
		site.spawned = true;
		site.rearmed = false;
		for (Mob mob : mobs) {
			site.members.add(mob.getUUID());
		}
		return mobs;
	}

	/** A pillager outpost with no banner gets an ominous one on its tower top; true once its box was read. */
	static boolean bannerOutpost(ServerLevel level, CampSite site) {
		Boolean stands = CampBanners.standsIn(level, site.box, null);
		if (stands == null || !outpostLoaded(level, site)) {
			return false;
		}
		if (!stands) {
			List<BlockPos> top = towerTop(level, site);
			BlockPos foot = towerFoot(level, site);
			BlockPos at = !top.isEmpty() ? top.getFirst() : site.box.isInside(foot) ? foot
					: site.centre.atY(Math.clamp(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.centre.getX(), site.centre.getZ()), site.box.minY(), site.box.maxY()));
			level.setBlock(at, net.minecraft.world.level.block.Blocks.BANNER.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState(), 3);
			if (level.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity banner) {
				banner.applyComponentsFromItemStack(net.minecraft.world.entity.raid.Raid.getOminousBannerInstance(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)));
				banner.setChanged();
			}
			site.armed = true;
		}
		site.tidied = true;
		return true;
	}

	/** The watchtower's top floor: the highest floor of standing cells with a roof over them, shuffled; empty with no tower. */
	static List<BlockPos> towerTop(ServerLevel level, CampSite site) {
		List<BlockPos> spots = new ArrayList<>();
		BoundingBox tower = site.tower;
		if (tower == null) {
			return spots;
		}
		for (int y = tower.maxY(); y > tower.minY() && spots.isEmpty(); y--) {
			for (int x = tower.minX(); x <= tower.maxX(); x++) {
				for (int z = tower.minZ(); z <= tower.maxZ(); z++) {
					BlockPos at = new BlockPos(x, y, z);
					if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && free(level, at) && free(level, at.above())
							&& roofed(level, at.above(2), tower.maxY())) {
						spots.add(at);
					}
				}
			}
		}
		net.minecraft.util.Util.shuffle(spots, level.getRandom());
		return spots;
	}

	/** A solid block within {@link CampTuning#OUTPOST_ROOF_REACH} over {@code from}, no higher than {@code maxY}. */
	private static boolean roofed(ServerLevel level, BlockPos from, int maxY) {
		for (int dy = 0; dy < CampTuning.OUTPOST_ROOF_REACH && from.getY() + dy <= maxY; dy++) {
			if (!free(level, from.above(dy))) {
				return true;
			}
		}
		return false;
	}

	/** The ground just west of the watchtower (the outpost's centre with none): where a pillager stands when no ground spot is found. */
	private static BlockPos towerFoot(ServerLevel level, CampSite site) {
		BlockPos column = site.tower == null ? site.centre : new BlockPos(site.tower.minX() - 1, 0, site.tower.getCenter().getZ());
		return column.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()));
	}

	/** A random spawnable ground spot in the outpost's box, off the watchtower; else {@code fallback}. */
	private static BlockPos outpostGround(ServerLevel level, CampSite site, BlockPos fallback, RandomSource random) {
		BoundingBox box = site.box;
		BoundingBox tower = site.tower;
		for (int i = 0; i < CampTuning.OUTPOST_SPOT_TRIES; i++) {
			int x = box.minX() + random.nextInt(box.getXSpan());
			int z = box.minZ() + random.nextInt(box.getZSpan());
			if (tower != null && x >= tower.minX() && x <= tower.maxX() && z >= tower.minZ() && z <= tower.maxZ()
					|| level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				continue;
			}
			BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (box.inflatedBy(2).isInside(at) && net.minecraft.world.entity.SpawnPlacements.isSpawnPositionOk(EntityTypes.PILLAGER, level, at)
					&& level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) {
				return at;
			}
		}
		return fallback;
	}

	/** One outpost pillager, or its captain (vanilla's patrol leader, toughened and geared like a camp leader). */
	private static @Nullable Mob pillager(ServerLevel level, CampSite site, BlockPos at, RandomSource random, boolean captain) {
		Pillager mob = EntityTypes.PILLAGER.create(level, EntitySpawnReason.STRUCTURE);
		if (mob == null) {
			return null;
		}
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		if (captain) {
			mob.setPatrolLeader(true); // finalizeSpawn puts the ominous banner on its head
		}
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
		mob.setPersistenceRequired();
		mob.addTag(CampTuning.CAMP_TAG);
		mob.addTag(CampTuning.CAMP_TAG + ":" + site.id);
		mob.setHomeTo(site.tower == null ? site.centre : site.tower.getCenter(), site.outpostRadius());
		if (captain) {
			mob.addTag(LEADER_TAG);
			toughen(mob, false);
			mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
			mob.setDropChance(EquipmentSlot.CHEST, CampTuning.LEADER_ARMOR_DROP);
			ItemStack crossbow = new ItemStack(Items.CROSSBOW);
			crossbow.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.QUICK_CHARGE), 1);
			mob.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
			mob.setDropChance(EquipmentSlot.MAINHAND, CampTuning.LEADER_WEAPON_DROP);
		}
		if (site.haunted) {
			CampHaunting.mark(mob);
		}
		return level.addFreshEntity(mob) ? mob : null;
	}

	/** A room's standing cells (two free above, three where the room is that high), shuffled. */
	private static List<BlockPos> roomSpots(ServerLevel level, CampSite.Floor floor, RandomSource random) {
		List<BlockPos> spots = new ArrayList<>();
		var box = floor.room();
		int y = box.minY();
		for (int x = box.minX(); x <= box.maxX(); x++) {
			for (int z = box.minZ(); z <= box.maxZ(); z++) {
				BlockPos at = new BlockPos(x, y, z);
				if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && free(level, at) && free(level, at.above())) {
					spots.add(at);
				}
			}
		}
		net.minecraft.util.Util.shuffle(spots, random);
		return spots;
	}

	/** Each shelter's standable, covered cells (the ground under a tower's platform, its platform, the skull's inside); a lookout's cell left out. */
	private static List<List<BlockPos>> shelterSpots(ServerLevel level, CampSite site) {
		List<List<BlockPos>> out = new ArrayList<>();
		for (List<BlockPos> cells : site.shelters) {
			List<BlockPos> spots = new ArrayList<>();
			for (BlockPos cell : cells) {
				BlockPos at = CampShade.resolve(level, cell);
				if (at != null && !spots.contains(at) && !site.towers.contains(at)) {
					spots.add(at);
				}
			}
			out.add(spots);
		}
		return out;
	}

	/** By day (burning kinds): the surface shade spots, then room 1's cells; null by night. */
	private static @Nullable List<BlockPos> dayShade(ServerLevel level, CampSite site, List<BlockPos> room1) {
		if (!CampShade.sunBurns(level, site.centre) || !site.kind.burns()) {
			return null;
		}
		List<BlockPos> out = new ArrayList<>();
		for (BlockPos spot : site.shade) {
			boolean below = false;
			for (CampSite.Floor floor : site.floors) {
				below |= floor.room().inflatedBy(1).isInside(spot);
			}
			if (below) {
				continue;
			}
			BlockPos at = CampShade.resolve(level, spot);
			if (at != null && !out.contains(at)) {
				out.add(at);
			}
		}
		out.addAll(room1);
		return out;
	}

	/** Entity tag on an outpost's hoglins (not on its roster: they are livestock, not counted). */
	public static final String LIVESTOCK_TAG = CampTuning.CAMP_TAG + ".livestock";

	/** Tethered livestock for each empty pen or stable whose post stands (specs/monster-camps/stables.md). */
	private static void livestock(ServerLevel level, CampSite site, RandomSource random) {
		for (BlockPos post : site.pens) {
			if (!(level.getBlockState(post).getBlock() instanceof net.minecraft.world.level.block.FenceBlock)) {
				continue; // the pen was taken down
			}
			var box = new net.minecraft.world.phys.AABB(post).inflate(4.0, 2.0, 4.0);
			if (!level.getEntitiesOfClass(Mob.class, box, h -> h.entityTags().contains(LIVESTOCK_TAG)).isEmpty()) {
				continue;
			}
			if (site.kind != null && !site.kind.nether()) {
				mounts(level, site, site.kind, post, random);
				continue;
			}
			int count = site.size == null ? 1 : CampTuning.OUTPOST_HOGLINS[site.size.ordinal()];
			for (int i = 0; i < count; i++) {
				Hoglin hoglin = EntityTypes.HOGLIN.create(level, EntitySpawnReason.STRUCTURE);
				if (hoglin == null) {
					continue;
				}
				int dx = i == 1 ? 1 : i == 2 ? -1 : 0;
				int dz = i == 0 ? 1 : i == 2 ? -1 : -1;
				hoglin.snapTo(post.getX() + dx + 0.5, post.getY(), post.getZ() + dz + 0.5, random.nextFloat() * 360.0F, 0.0F);
				hoglin.finalizeSpawn(level, level.getCurrentDifficultyAt(post), EntitySpawnReason.STRUCTURE, null);
				hoglin.setAge(0);
				hoglin.setPersistenceRequired();
				hoglin.addTag(LIVESTOCK_TAG);
				((HoglinHuntInvoker) hoglin).bubbas_reworked_mobs$setCannotBeHunted(true);
				if (level.environmentAttributes().getValue(EnvironmentAttributes.PIGLINS_ZOMBIFY, hoglin.position())) {
					hoglin.setImmuneToZombification(true);
				}
				if (level.addFreshEntity(hoglin) && i == 0) {
					hoglin.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(level, post), true);
				}
			}
		}
	}

	/**
	 * A camp stable's mounts: 1 to {@link CampTuning#STABLE_MOUNTS_MAX}, each the kind's undead mount or a captive horse
	 * or donkey, all leashed to the post (a player takes the leads at the knot). Persistent; not on the roster.
	 */
	private static void mounts(ServerLevel level, CampSite site, CampKind kind, BlockPos post, RandomSource random) {
		net.minecraft.core.Direction front = net.minecraft.core.Direction.getApproximateNearest(site.centre.getX() - post.getX(), 0.0,
				site.centre.getZ() - post.getZ());
		int count = 1 + random.nextInt(CampTuning.STABLE_MOUNTS_MAX);
		LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(level, post);
		for (int i = 0; i < count; i++) {
			EntityType<? extends Mob> type = random.nextFloat() < CampTuning.STABLE_UNDEAD ? kind.undeadMount()
					: random.nextFloat() < CampTuning.STABLE_DONKEY ? EntityTypes.DONKEY : EntityTypes.HORSE;
			Mob mount = type.create(level, EntitySpawnReason.STRUCTURE);
			if (mount == null) {
				continue;
			}
			BlockPos at = post.relative(front, 2).relative(i == 0 ? front.getClockWise() : front.getCounterClockWise());
			mount.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			mount.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
			if (mount instanceof net.minecraft.world.entity.AgeableMob young) {
				young.setAge(0);
			}
			mount.setPersistenceRequired();
			mount.addTag(LIVESTOCK_TAG);
			if (level.addFreshEntity(mount)) {
				mount.setLeashedTo(knot, true);
			}
		}
	}

	private static BlockPos groundSpot(ServerLevel level, CampSite site, int i) {
		// By day, the shade instead (in order: the room first, then the lean-to and under the towers).
		if (CampShade.sunBurns(level, site.centre) && site.kind.burns()) {
			int seen = 0;
			for (BlockPos spot : site.shade) {
				BlockPos at = CampShade.resolve(level, spot);
				if (at != null && seen++ == i) {
					return at;
				}
			}
		}
		BlockPos column = site.ground.isEmpty() ? site.centre : site.ground.get(i % site.ground.size());
		if (site.kind != null && site.kind.nether()) {
			return standNear(level, column.atY(site.centre.getY() + 1));
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
		return new BlockPos(column.getX(), y, column.getZ());
	}

	/** Under a ceiling: the nearest height to {@code spot} (up to 6 away) with ground below and three free blocks; else the spot. */
	private static BlockPos standNear(ServerLevel level, BlockPos spot) {
		for (int i = 0; i <= 12; i++) {
			BlockPos at = spot.above((i % 2 == 0 ? 1 : -1) * ((i + 1) / 2));
			if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) && free(level, at) && free(level, at.above())
					&& free(level, at.above(2))) {
				return at;
			}
		}
		return spot;
	}

	private static boolean free(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
	}

	/** Vanilla's spawn setup for a camp or patrol member, as a grown mob on foot: no baby, no chicken jockey. */
	public static void finalizeGrownOnFoot(ServerLevel level, Mob mob, BlockPos at, EntitySpawnReason reason) {
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), reason, mob instanceof Zombie ? new Zombie.ZombieGroupData(false, false) : null);
	}

	private static @Nullable Mob one(ServerLevel level, CampSite site, CampKind kind, EntityType<? extends Mob> type, BlockPos at, RandomSource random,
			boolean leader, boolean lookout) {
		Mob mob = type.create(level, EntitySpawnReason.STRUCTURE);
		if (mob == null) {
			return null;
		}
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		finalizeGrownOnFoot(level, mob, at, EntitySpawnReason.STRUCTURE);
		mob.setPersistenceRequired();
		mob.addTag(CampTuning.CAMP_TAG);
		mob.addTag(CampTuning.CAMP_TAG + ":" + site.id);
		mob.setHomeTo(site.centre, site.size == null ? 8 : site.size.radius + 2);
		if (mob instanceof AbstractPiglin piglin && level.environmentAttributes().getValue(EnvironmentAttributes.PIGLINS_ZOMBIFY, piglin.position())) {
			piglin.setImmuneToZombification(true); // an outpost built outside the Nether (the command, tests)
		}
		if (kind.nether()) {
			arm(level, mob, random, leader, lookout);
		} else if (leader) {
			lead(level, mob, kind);
		} else {
			gear(mob, kind, random, lookout);
		}
		if (site.haunted) {
			CampHaunting.mark(mob);
		}
		if (!level.addFreshEntity(mob)) {
			return null;
		}
		return mob;
	}

	private static void gear(Mob mob, CampKind kind, RandomSource random, boolean lookout) {
		if (lookout && mob instanceof RangedZombie thrower) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(thrower.getRangedWeaponType()));
			return;
		}
		if (!kind.archers() && mob.getMainHandItem().isEmpty() && random.nextFloat() < CampTuning.MEMBER_WEAPON) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(random.nextBoolean() ? Items.STONE_SWORD : Items.STONE_AXE));
		}
	}

	/**
	 * A Nether outpost's piglin brutes, each with a golden axe.
	 * The leader is a brute in enchanted gold armour with a Sharpness III golden axe, scaled and toughened like any leader.
	 */
	private static void arm(ServerLevel level, Mob mob, RandomSource random, boolean leader, boolean lookout) {
		if (leader) {
			mob.addTag(LEADER_TAG);
			toughen(mob, true);
			var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS }) {
				ItemStack armour = new ItemStack(slot == EquipmentSlot.HEAD ? Items.GOLDEN_HELMET : slot == EquipmentSlot.CHEST ? Items.GOLDEN_CHESTPLATE
						: Items.GOLDEN_LEGGINGS);
				armour.enchant(enchantments.getOrThrow(Enchantments.PROTECTION), 2);
				mob.setItemSlot(slot, armour);
				mob.setDropChance(slot, CampTuning.LEADER_ARMOR_DROP);
			}
			ItemStack axe = new ItemStack(Items.GOLDEN_AXE);
			axe.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 3);
			mob.setItemSlot(EquipmentSlot.MAINHAND, axe);
			mob.setDropChance(EquipmentSlot.MAINHAND, CampTuning.LEADER_WEAPON_DROP);
			return;
		}
		if (mob.getType() == EntityTypes.PIGLIN_BRUTE) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
		} else {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(lookout || random.nextBoolean() ? Items.CROSSBOW : Items.GOLDEN_SWORD));
		}
	}

	private static void toughen(Mob mob, boolean melee) {
		set(mob, Attributes.SCALE, CampTuning.LEADER_SCALE);
		AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(health.getBaseValue() * CampTuning.LEADER_HEALTH);
			mob.setHealth(mob.getMaxHealth());
		}
		AttributeInstance damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
		if (damage != null && melee) {
			damage.setBaseValue(damage.getBaseValue() + CampTuning.LEADER_DAMAGE);
		}
		set(mob, Attributes.KNOCKBACK_RESISTANCE, CampTuning.LEADER_KNOCKBACK_RESISTANCE);
	}

	private static void lead(ServerLevel level, Mob mob, CampKind kind) {
		mob.addTag(LEADER_TAG);
		toughen(mob, !kind.archers());
		mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		ItemStack weapon;
		if (kind.archers()) {
			weapon = new ItemStack(Items.BOW);
			weapon.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER), 2);
		} else {
			weapon = new ItemStack(Items.IRON_AXE);
		}
		mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
		mob.setDropChance(EquipmentSlot.MAINHAND, CampTuning.LEADER_WEAPON_DROP);
		mob.setDropChance(EquipmentSlot.HEAD, CampTuning.LEADER_ARMOR_DROP);
		mob.setDropChance(EquipmentSlot.CHEST, CampTuning.LEADER_ARMOR_DROP);
	}

	private static void set(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.setBaseValue(value);
		}
	}

	/** Whether this mob is a camp's leader. */
	public static boolean isLeader(Mob mob) {
		return mob.entityTags().contains(LEADER_TAG);
	}
}
