// dte:B15,B17,B21,C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.bubba8587.bubbas_reworked_mobs.api.Endermen;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampBanners;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPatrols;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadTuning;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Camp patrols (specs/monster-camps/patrols.md "Camp patrols", milestone test objectives). Milestone.
 * Patrols here spawn 6-10 blocks from the player so they stay on the test's field.
 */
public class CampPatrolsGameTest {
	private static final BlockPos CENTRE = new BlockPos(16, 8, 16);
	private static final int NEAR = 6;
	private static final int FAR = 10;

	private static CampSite camp(GameTestHelper helper, CampKind kind, long seed) {
		CampPiece piece = CampsGameTest.build(helper, helper.absolutePos(CENTRE), kind, CampTuning.Size.SMALL, seed);
		for (CampSite site : CampSites.all(helper.getLevel())) {
			if (site.centre().equals(piece.centre())) {
				return site;
			}
		}
		throw helper.assertionException("camp not registered");
	}

	/**
	 * A creative player (no roster appears for it) at the far end of the field, and the chunks a patrol spot near it
	 * reads (its column and 10 blocks round it) loaded: they reach past the field.
	 */
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.connected(helper, GameType.CREATIVE);
		Vec3 at = helper.absoluteVec(new Vec3(16.5, 8.0, 35.5));
		io.github.bubba8587.shared.test.TickingChunks.force(helper, io.github.bubba8587.shared.test.TickingChunks.of(new AABB(at, at).inflate(FAR + 11.0)));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		return player;
	}

	private static String tag(CampSite site) {
		return CampTuning.PATROL_TAG + ":" + site.id();
	}

	private static void discard(GameTestHelper helper, List<Mob> mobs) {
		for (Mob mob : mobs) {
			Entity root = mob.getRootVehicle();
			root.getPassengers().forEach(Entity::discard);
			root.discard();
			mob.discard();
		}
	}

	private static List<Mob> tryUntil(GameTestHelper helper, ServerPlayer player) {
		RandomSource random = RandomSource.create(5);
		for (int i = 0; i < 6; i++) {
			List<Mob> mobs = CampPatrols.trySpawn(helper.getLevel(), player, random, NEAR, FAR);
			if (!mobs.isEmpty()) {
				return mobs;
			}
		}
		return List.of();
	}

	/** At night a player in an armed camp's territory gets a patrol of its kind, size-scaled, led by one banner carrier. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void patrolSpawnsFromAnArmedCamp(GameTestHelper helper) {
		CampSite site = camp(helper, CampKind.SKELETON, 21L);
		ServerPlayer player = player(helper);
		List<Mob> patrol = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, patrol));
		helper.assertTrue(!patrol.isEmpty(), "a patrol should appear for a player in an armed camp's territory");
		helper.assertTrue(patrol.size() >= CampTuning.PATROL_SIZE_MIN && patrol.size() <= CampTuning.PATROL_SIZE_MIN + 1, "small camp patrol of " + patrol.size());
		int leaders = 0;
		for (Mob mob : patrol) {
			helper.assertTrue(mob.getType() == EntityTypes.SKELETON && mob.entityTags().contains(tag(site)), "a member of this camp's kind: " + mob);
			helper.assertTrue(!mob.entityTags().contains(CampTuning.CAMP_TAG), "not on the camp's roster");
			if (mob.entityTags().contains(CampTuning.PATROL_LEADER_TAG)) {
				leaders++;
				ItemStack head = mob.getItemBySlot(EquipmentSlot.OFFHAND);
				helper.assertTrue(head.is(CampBanners.standing(CampKind.SKELETON).asItem())
						&& head.get(DataComponents.BANNER_PATTERNS).equals(CampBanners.item(CampKind.SKELETON, helper.getLevel().registryAccess())
								.get(DataComponents.BANNER_PATTERNS)), "the leader wears the camp's banner: " + head);
			}
		}
		helper.assertTrue(leaders == 1, "one leader, found " + leaders);
		helper.succeed();
	}

	/** No patrol from a disarmed camp (banners broken) or one quieted by a lit fire. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void noPatrolFromADisarmedOrQuietCamp(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = camp(helper, CampKind.ZOMBIE, 23L);
		ServerPlayer player = player(helper);
		BlockPos fire = site.centre().offset(-4, 1, 3);
		level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
		CampSites.recheck(level, site);
		helper.assertTrue(site.quiet() && !CampPatrols.ownsTerritory(site), "a quiet camp owns no territory");
		List<Mob> quiet = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, quiet));
		helper.assertTrue(quiet.stream().noneMatch(m -> m.entityTags().contains(tag(site))), "no patrol from a quiet camp");
		level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false), 3);
		var box = site.box();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (level.getBlockEntity(pos) instanceof BannerBlockEntity) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			}
		}
		CampSites.recheck(level, site);
		helper.assertTrue(!site.armed() && !site.quiet() && !CampPatrols.ownsTerritory(site), "a disarmed camp owns no territory");
		List<Mob> disarmed = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, disarmed));
		helper.assertTrue(disarmed.stream().noneMatch(m -> m.entityTags().contains(tag(site))), "no patrol from a disarmed camp");
		helper.succeed();
	}

	/** Outside every territory there is no camp to send one, and a ward round the player stops the spawn. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void noPatrolOutsideTerritoryOrInAWard(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = camp(helper, CampKind.SKELETON, 25L);
		BlockPos outside = site.centre().offset(CampTuning.PATROL_TERRITORY + 40, 0, 0);
		CampSite other = CampPatrols.campFor(level, outside);
		helper.assertTrue(other != site, "a point beyond the territory isn't this camp's");
		helper.assertTrue(other == null || Math.hypot(other.centre().getX() - outside.getX(), other.centre().getZ() - outside.getZ()) <= CampTuning.PATROL_TERRITORY,
				"a camp found for a point holds it in its territory");
		ServerPlayer player = player(helper);
		Object ward = new Object();
		Endermen.keepOut(level, ward, new AABB(player.blockPosition()).inflate(FAR + 4), 100);
		List<Mob> warded = tryUntil(helper, player);
		Endermen.release(level, ward);
		TestCleanup.whenDone(helper, () -> discard(helper, warded));
		helper.assertTrue(warded.isEmpty(), "no patrol for a warded player");
		helper.succeed();
	}

	/** The leader's map (its drop chance aside) is a filled map centred on its camp with the camp marked; it never drops its banner. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 20)
	public void leaderDropsAMapNotItsBanner(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = camp(helper, CampKind.ZOMBIE, 27L);
		List<Mob> patrol = CampPatrols.spawn(level, site, helper.absolutePos(new BlockPos(16, 8, 34)), helper.absolutePos(new BlockPos(16, 8, 38)), false,
				RandomSource.create(3));
		TestCleanup.whenDone(helper, () -> discard(helper, patrol));
		Mob leader = patrol.stream().filter(m -> m.entityTags().contains(CampTuning.PATROL_LEADER_TAG)).findFirst().orElseThrow();
		Vec3 at = leader.position();
		leader.kill(level);
		CampPatrols.dropMap(level, leader);
		helper.runAfterDelay(2, () -> {
			List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(3.0));
			TestCleanup.whenDone(helper, () -> drops.forEach(Entity::discard));
			ItemStack map = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(Items.FILLED_MAP)).findFirst().orElse(null);
			helper.assertTrue(map != null, "the leader drops a filled map: " + drops);
			MapItemSavedData data = level.getMapData(map.get(DataComponents.MAP_ID));
			helper.assertTrue(data != null && data.centerX == site.centre().getX() && data.centerZ == site.centre().getZ() && data.scale == CampPatrols.mapZoom(),
					"the map is centred on the camp at the territory's zoom");
			helper.assertTrue((128 << data.scale) >= 2 * CampTuning.PATROL_TERRITORY, "the territory fits on the map");
			var decorations = map.get(DataComponents.MAP_DECORATIONS);
			helper.assertTrue(decorations != null && !decorations.decorations().isEmpty(), "the camp is marked");
			helper.assertTrue(drops.stream().noneMatch(d -> d.getItem().getItem() instanceof net.minecraft.world.item.BannerItem), "no banner drops");
			helper.succeed();
		});
	}

	/** On the move, the members keep within reach of the leader (its own batch: no other test's players to chase). */
	@GameTest(environment = "bubbas_reworked_mobs-test:patrol_walk", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 600)
	public void membersStayNearTheLeader(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = camp(helper, CampKind.ZOMBIE, 29L);
		BlockPos from = helper.absolutePos(new BlockPos(5, 8, 40));
		BlockPos to = helper.absolutePos(new BlockPos(28, 8, 40));
		List<Mob> patrol = CampPatrols.spawn(level, site, from, to, false, RandomSource.create(9));
		TestCleanup.whenDone(helper, () -> discard(helper, patrol));
		helper.assertTrue(patrol.size() >= 2, "a patrol of " + patrol.size());
		patrol.forEach(Mob::setPersistenceRequired); // players in other tests would despawn them
		Mob leader = patrol.stream().filter(m -> m.entityTags().contains(CampTuning.PATROL_LEADER_TAG)).findFirst().orElseThrow();
		Vec3 start = leader.position();
		List<Double> spread = new ArrayList<>();
		helper.onEachTick(() -> {
			for (Mob mob : patrol) {
				mob.setTarget(null); // players in neighbouring tests are no part of this one
				spread.add((double) mob.distanceTo(leader));
			}
		});
		helper.succeedWhen(() -> {
			double worst = spread.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
			helper.assertTrue(worst <= CampTuning.PATROL_COMPANION_RANGE, "members stay within reach, worst " + worst + "; leader " + io.github.bubba8587.shared.test.Explain.entity(helper, leader) + "; members " + patrol.stream().map(m -> io.github.bubba8587.shared.test.Explain.entity(helper, m)).toList());
			helper.assertTrue(leader.isAlive(), "the leader is still there: " + leader.getRemovalReason());
			helper.assertTrue(leader.position().distanceTo(start) > 8.0, "the leader walks: moved " + leader.position().distanceTo(start) + "; " + io.github.bubba8587.shared.test.Explain.entity(helper, leader));
		});
	}

	/** A mounted patrol has riders: zombies on zombie horses, skeletons on skeleton horses, husks on camel husks with a parched. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void mountedPatrolHasRiders(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = camp(helper, CampKind.HUSK, 31L);
		helper.assertTrue(!CampPatrols.campHasStable(site), "a small camp has no stable: " + site.id() + " stable " + site.hasStable());
		Object[][] cases = { { CampKind.ZOMBIE, EntityTypes.ZOMBIE_HORSE }, { CampKind.SKELETON, EntityTypes.SKELETON_HORSE },
				{ CampKind.HUSK, EntityTypes.CAMEL_HUSK } };
		int x = 6;
		for (Object[] c : cases) {
			CampKind kind = (CampKind) c[0];
			CampSite kindSite = kind == CampKind.HUSK ? site : registerOff(helper, new CampPiece(1L, site.centre().offset(x * 100, 0, 0), kind,
					CampTuning.Size.LARGE));
			helper.assertTrue(kind == CampKind.HUSK || CampPatrols.campHasStable(kindSite), "a large camp has a stable: " + kind.id() + " " + kindSite.id() + " stable " + kindSite.hasStable());
			List<Mob> patrol = CampPatrols.spawn(level, kindSite, helper.absolutePos(new BlockPos(x, 8, 38)), helper.absolutePos(new BlockPos(x, 8, 30)), true,
					RandomSource.create(4));
			TestCleanup.whenDone(helper, () -> discard(helper, patrol));
			Mob leader = patrol.stream().filter(m -> m.entityTags().contains(CampTuning.PATROL_LEADER_TAG)).findFirst().orElseThrow();
			helper.assertTrue(leader.getType() == kind.mob() && leader.getVehicle() != null && leader.getVehicle().getType() == c[1],
					kind.id() + " leader rides " + c[1] + ": " + leader.getVehicle());
			helper.assertTrue(leader.getVehicle().entityTags().contains(CampTuning.PATROL_MOUNT_TAG), "the mount is tagged: " + leader.getVehicle().entityTags());
			if (kind == CampKind.HUSK) {
				helper.assertTrue(leader.getVehicle().getPassengers().stream().anyMatch(p -> p.getType() == EntityTypes.PARCHED), "a parched rides behind: passengers " + leader.getVehicle().getPassengers().stream().map(p -> p.getType().toShortString()).toList());
			}
			x += 10;
		}
		helper.succeed();
	}

	/** A camp registered (not built) far off the field, its territory over it. */
	private static CampSite farCamp(GameTestHelper helper, CampKind kind, int dz) {
		return registerOff(helper, new CampPiece(1L, helper.absolutePos(CENTRE).offset(0, 0, dz), kind, CampTuning.Size.SMALL));
	}

	/** Registers a camp centred off the test's area, forgotten when the test is done (the area wipe misses it). */
	private static CampSite registerOff(GameTestHelper helper, CampPiece piece) {
		ServerLevel level = helper.getLevel();
		CampSite site = CampSites.register(level, piece);
		TestCleanup.whenDone(helper, () -> CampSites.forgetIn(level, new net.minecraft.world.level.levelgen.structure.BoundingBox(site.centre())));
		return site;
	}

	private static Mob leaderOf(List<Mob> patrol) {
		return patrol.stream().filter(m -> m.entityTags().contains(CampTuning.PATROL_LEADER_TAG)).findFirst().orElseThrow();
	}

	/**
	 * A camp's patrol is saved with it: after a reload its cooldown still runs, and with the cooldown over its live
	 * patrol is still the camp's; once that patrol is gone it sends another. An old save (no patrol field) reads as no
	 * patrol. Own environment: the reload swaps every camp of the level for its saved copy.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:patrol_save", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void patrolStateSurvivesAReload(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = camp(helper, CampKind.SKELETON, 35L);
		ServerPlayer player = player(helper);
		List<Mob> patrol = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, patrol));
		helper.assertTrue(!patrol.isEmpty() && site.patrol() != null, "a first patrol from camp " + site.id() + ": " + (patrol.isEmpty() ? "none" : patrol.getFirst().entityTags()));
		Tag saved = CampSites.SAVED.persistenceCodec().encodeStart(NbtOps.INSTANCE, level.getAttached(CampSites.SAVED)).getOrThrow();

		reload(level, saved);
		CampSite back = CampSites.get(level, site.id());
		helper.assertTrue(back != null && back != site, "the camp is read back from its save: got " + back + ", camps " + CampSites.all(level).size());
		helper.assertTrue(back.patrol() != null && back.patrol().members().equals(patrol.stream().map(Entity::getUUID).toList())
				&& back.patrol().spawnedAt() == site.patrol().spawnedAt(), "its patrol is saved: " + back.patrol() + " vs " + site.patrol());
		List<Mob> second = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, second));
		helper.assertTrue(second.isEmpty(), "no second patrol while the cooldown runs, after a reload: " + patrolOf(second) + ", camp patrol " + back.patrol());

		reload(level, withPatrol(saved, site.id(), level.getGameTime() - CampTuning.PATROL_COOLDOWN - 1));
		List<Mob> held = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, held));
		helper.assertTrue(held.isEmpty(), "cooldown over: the live patrol, reloaded, still holds the camp's next one back: " + patrolOf(held)
				+ ", live " + patrol.stream().filter(Entity::isAlive).count() + " of " + patrol.size());
		discard(helper, patrol);
		List<Mob> next = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, next));
		helper.assertTrue(!next.isEmpty(), "cooldown over and the patrol gone: the camp sends another; camp patrol " + CampSites.get(level, site.id()).patrol());

		reload(level, withPatrol(saved, site.id(), null));
		helper.assertTrue(CampSites.get(level, site.id()).patrol() == null, "an old save has no patrol: " + CampSites.get(level, site.id()).patrol());
		List<Mob> old = tryUntil(helper, player);
		TestCleanup.whenDone(helper, () -> discard(helper, old));
		helper.assertTrue(!old.isEmpty(), "an old save reads as no patrol, cooldown over; camp patrol " + CampSites.get(level, site.id()).patrol());
		helper.succeed();
	}

	/** Which camp a patrol came from, for a failure message. */
	private static String patrolOf(List<Mob> patrol) {
		return patrol.isEmpty() ? "none" : patrol.size() + " sent, tags " + patrol.getFirst().entityTags() + " at " + patrol.getFirst().blockPosition().toShortString();
	}

	private static void reload(ServerLevel level, Tag saved) {
		level.setAttached(CampSites.SAVED, CampSites.SAVED.persistenceCodec().parse(NbtOps.INSTANCE, saved).getOrThrow());
		CampSites.reloadFromSaved(level);
	}

	/** The saved camps with one camp's patrol appearing at {@code spawnedAt}, or (null) its patrol field removed. */
	private static Tag withPatrol(Tag saved, long id, Long spawnedAt) {
		ListTag list = ((ListTag) saved).copy();
		for (int i = 0; i < list.size(); i++) {
			CompoundTag site = list.getCompound(i).orElseThrow();
			if (site.getLong("id").orElse(0L) == id) {
				if (spawnedAt == null) {
					site.remove("patrol");
				} else {
					site.getCompound("patrol").orElseThrow().putLong("spawned_at", spawnedAt);
				}
			}
		}
		return list;
	}

	/**
	 * No patrol member spawns inside a lit campfire's or soul campfire's fire ward. The fires are buried a block under
	 * the ground, so no light reaches the spawn spots (patrols also need block light 8 or less): the ward alone keeps
	 * them off. With two of the four spawn squares warded patrols still come, on the other side; with all four, none.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void noPatrolSpawnsInAFireWard(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper);
		CampPiece piece = new CampPiece(1L, helper.absolutePos(CENTRE), CampKind.ZOMBIE, CampTuning.Size.SMALL);
		BlockPos at = player.blockPosition();
		int[][] squares = { { 1, 1 }, { -1, 1 }, { 1, -1 }, { -1, -1 } };
		List<BlockPos> fires = new ArrayList<>();
		for (int i = 0; i < squares.length; i++) {
			BlockPos fire = at.offset(squares[i][0] * 8, -2, squares[i][1] * 8);
			level.setBlock(fire, (i % 2 == 0 ? Blocks.CAMPFIRE : Blocks.SOUL_CAMPFIRE).defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
			helper.assertTrue(FireWard.repels(level.getBlockState(fire)), "a lit fire at " + fire);
			fires.add(fire);
			if (i == 1) {
				int spawned = 0;
				for (int n = 0; n < 24; n++) {
					CampSites.register(level, piece);
					List<Mob> patrol = CampPatrols.trySpawn(level, player, RandomSource.create(n), NEAR, FAR);
					TestCleanup.whenDone(helper, () -> discard(helper, patrol));
					for (Mob mob : patrol) {
						helper.assertTrue(warding(mob.blockPosition(), fires) == null, "a member spawned at " + mob.blockPosition() + " in the ward of "
								+ warding(mob.blockPosition(), fires));
					}
					spawned += patrol.isEmpty() ? 0 : 1;
					discard(helper, patrol);
				}
				helper.assertTrue(spawned >= 20, "patrols still come on the side with no fire: " + spawned + " of 24 (camp for the player at " + java.util.Optional.ofNullable(CampPatrols.campFor(level, at)).map(CampSite::centre).orElse(null) + ", ours at " + piece.centre() + ")");
			}
		}
		for (int n = 0; n < 24; n++) {
			CampSite site = CampSites.register(level, piece);
			helper.assertTrue(CampPatrols.ownsTerritory(site), "the camp owns its territory");
			List<Mob> patrol = CampPatrols.trySpawn(level, player, RandomSource.create(100 + n), NEAR, FAR);
			TestCleanup.whenDone(helper, () -> discard(helper, patrol));
			helper.assertTrue(patrol.isEmpty(), "every spawn spot warded, but a patrol came at " + (patrol.isEmpty() ? null : patrol.getFirst().blockPosition()));
		}
		helper.succeed();
	}

	/** The fire whose ward holds {@code pos}, or null. */
	private static BlockPos warding(BlockPos pos, List<BlockPos> fires) {
		for (BlockPos fire : fires) {
			if (Math.abs(pos.getX() - fire.getX()) <= UndeadTuning.FIRE_WARD_RADIUS && Math.abs(pos.getZ() - fire.getZ()) <= UndeadTuning.FIRE_WARD_RADIUS
					&& Math.abs(pos.getY() - fire.getY()) <= UndeadTuning.FIRE_WARD_VERTICAL) {
				return fire;
			}
		}
		return null;
	}

	/** A dying patrol leader can drop its camp map. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 5)
	public void leadersCanDropAMap(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = farCamp(helper, CampKind.ZOMBIE, -90);
		Vec3 spot = helper.absoluteVec(new Vec3(16.5, 8.0, 24.5));
		int deaths = 100;
		for (int i = 0; i < deaths; i++) {
			Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
			helper.assertTrue(zombie != null, "a zombie");
			zombie.snapTo(spot.x, spot.y, spot.z, 0.0F, 0.0F);
			zombie.addTag(CampTuning.PATROL_TAG);
			zombie.addTag(tag(site));
			zombie.addTag(CampTuning.PATROL_LEADER_TAG);
			level.addFreshEntity(zombie);
			zombie.kill(level);
			zombie.discard();
		}
		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(spot, spot).inflate(3.0));
		drops.forEach(Entity::discard);
		long maps = drops.stream().filter(d -> d.getItem().is(Items.FILLED_MAP)).count();
		helper.assertTrue(maps > 0, "no map from " + deaths + " leader deaths");
		helper.succeed();
	}

	/** A patrol walking a strip of land between two lakes for 300 ticks never steps into the water (its steps are vanilla land spots). */
	@GameTest(environment = "bubbas_reworked_mobs-test:patrol_walk", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 600)
	public void patrolBesideALakeStaysDry(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 1; x <= 30; x++) {
			for (int z = 9; z <= 39; z++) {
				if (z >= 20 && z <= 28) {
					continue;
				}
				for (int y = 5; y <= 7; y++) {
					level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.WATER.defaultBlockState(), 2);
				}
			}
		}
		CampSite site = farCamp(helper, CampKind.ZOMBIE, 110);
		List<Mob> patrol = CampPatrols.spawn(level, site, helper.absolutePos(new BlockPos(3, 8, 24)), helper.absolutePos(new BlockPos(29, 8, 24)), false,
				RandomSource.create(11));
		TestCleanup.whenDone(helper, () -> discard(helper, patrol));
		helper.assertTrue(patrol.size() >= 2, "a patrol of " + patrol.size());
		patrol.forEach(Mob::setPersistenceRequired);
		Mob leader = leaderOf(patrol);
		Vec3 start = leader.position();
		List<String> wet = new ArrayList<>();
		helper.onEachTick(() -> {
			for (Mob mob : patrol) {
				mob.setTarget(null);
				if (wet.isEmpty() && (mob.isInWater() || level.getFluidState(mob.blockPosition()).is(FluidTags.WATER))) {
					wet.add((mob == leader ? "the leader" : "a member") + " in the water at " + helper.relativeVec(mob.position()));
				}
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(wet.isEmpty(), wet.isEmpty() ? "" : wet.getFirst());
			helper.assertTrue(leader.isAlive(), "the leader is still there: " + leader.getRemovalReason());
			helper.assertTrue(helper.getTick() >= 300, "still walking, tick " + helper.getTick());
			helper.assertTrue(leader.position().distanceTo(start) > 5.0, "the leader walks the strip (a failed step waits 200 ticks): moved " + leader.position().distanceTo(start));
		});
	}

	/** A skeleton patrol's leader burns in full daylight like its followers: its banner is in its off-hand, not on its head. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_noon", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void skeletonLeaderBurnsInDaylight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampSite site = farCamp(helper, CampKind.SKELETON, -100);
		List<Mob> patrol = CampPatrols.spawn(level, site, helper.absolutePos(new BlockPos(16, 8, 24)), helper.absolutePos(new BlockPos(16, 8, 40)), false,
				RandomSource.create(13));
		TestCleanup.whenDone(helper, () -> discard(helper, patrol));
		helper.assertTrue(patrol.size() >= 2, "a patrol of " + patrol.size());
		Mob leader = leaderOf(patrol);
		helper.assertTrue(leader.getItemBySlot(EquipmentSlot.OFFHAND).getItem() instanceof BannerItem, "the leader holds its banner");
		helper.assertTrue(!(leader.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof BannerItem), "no banner on the leader's head");
		for (Mob mob : patrol) {
			helper.assertTrue(mob.getType() == EntityTypes.SKELETON, "a skeleton: " + mob);
			mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); // vanilla's random helmets keep the sun off
			mob.setPersistenceRequired();
		}
		Set<Mob> burned = new HashSet<>();
		helper.onEachTick(() -> patrol.stream().filter(Entity::isOnFire).forEach(burned::add));
		helper.succeedWhen(() -> {
			helper.assertTrue(burned.contains(leader), "the leader burns in the sun");
			helper.assertTrue(burned.size() == patrol.size(), "every follower burns too: " + burned.size() + " of " + patrol.size());
		});
	}
}
