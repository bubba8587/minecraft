// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.shared.test.TestWalls;
import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampBanners;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Monster camps (specs/monster-camps/tests.md "Milestone test objectives"). Milestone; the roster test is core (through
 * ReworkedMobsCoreGameTest).
 */
public class CampsGameTest {
	/** A deep 32 x 48 field (crypt yards fit too): camps (box out to 10 from the centre, room 5 down) stay inside it, away from other tests. */
	static final String FIELD = "bubbas_reworked_mobs-test:camp_field";
	/** Room for a large camp moved through all 16 offsets to the chunk grid. */
	static final String WIDE_FIELD = "bubbas_reworked_mobs-test:camp_field_wide";

	/** Builds a camp in a test, failing it unless the camp stays inside the test's barrier walls (specs/quality/test-isolation.md). */
	static CampPiece build(GameTestHelper helper, BlockPos at, CampKind kind, CampTuning.Size size, long seed) {
		int top = helper.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
		helper.assertFalse(helper.getLevel().getBlockState(new BlockPos(at.getX(), top, at.getZ())).is(net.minecraft.world.level.block.Blocks.BARRIER),
				"the camp would stand on the test's barrier roof: give its @GameTest skyAccess = true");
		CampPiece piece = CampCommand.build(helper.getLevel(), at, kind, size, seed);
		TestWalls.assertInside(helper, piece.getBoundingBox(), "a " + size.id() + " " + kind.id() + " camp");
		return piece;
	}
	private static final BlockPos CENTRE = new BlockPos(16, 8, 16);

	private static CampPiece camp(GameTestHelper helper, CampKind kind, long seed) {
		return CampsGameTest.build(helper, helper.absolutePos(CENTRE), kind, CampTuning.Size.SMALL, seed);
	}

	private static CampSite site(GameTestHelper helper, CampPiece piece) {
		for (CampSite site : CampSites.all(helper.getLevel())) {
			if (site.centre().equals(piece.centre())) {
				return site;
			}
		}
		throw helper.assertionException("camp not registered");
	}

	private static List<BlockPos> banners(ServerLevel level, BoundingBox box) {
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (level.getBlockEntity(pos) instanceof BannerBlockEntity) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	/** Every camp biome gives its kind: husks in desert and badlands, bogged in swamps, strays in every snowy one, else skeleton or zombie. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 1)
	public void campKindFollowsTheBiome(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Object[][] cases = {
				{ Biomes.DESERT, CampKind.HUSK }, { Biomes.BADLANDS, CampKind.HUSK }, { Biomes.WOODED_BADLANDS, CampKind.HUSK },
				{ Biomes.ERODED_BADLANDS, CampKind.HUSK }, { Biomes.SWAMP, CampKind.BOGGED }, { Biomes.MANGROVE_SWAMP, CampKind.BOGGED },
				{ Biomes.SNOWY_PLAINS, CampKind.STRAY /* or FROSTBITE */ }, { Biomes.SNOWY_TAIGA, CampKind.STRAY }, { Biomes.ICE_SPIKES, CampKind.STRAY },
				{ Biomes.GROVE, CampKind.STRAY }, { Biomes.SNOWY_SLOPES, CampKind.STRAY }, { Biomes.JAGGED_PEAKS, CampKind.STRAY },
				{ Biomes.FROZEN_PEAKS, CampKind.STRAY }, { Biomes.PLAINS, null }, { Biomes.FOREST, null }, { Biomes.TAIGA, null },
				{ Biomes.SAVANNA, null }, { Biomes.WINDSWEPT_HILLS, null }, { Biomes.STONY_PEAKS, null }, { Biomes.CHERRY_GROVE, null } };
		RandomSource random = RandomSource.create(1);
		java.util.Set<CampKind> cold = java.util.EnumSet.noneOf(CampKind.class);
		for (Object[] c : cases) {
			@SuppressWarnings("unchecked")
			var key = (ResourceKey<Biome>) c[0];
			for (int i = 0; i < 8; i++) {
				CampKind kind = CampKind.forBiome(biomes.getOrThrow(key), random);
				boolean ok;
				if (c[1] == null) {
					ok = kind == CampKind.SKELETON || kind == CampKind.ZOMBIE;
				} else if (c[1] == CampKind.STRAY) {
					ok = kind == CampKind.STRAY || kind == CampKind.FROSTBITE;
					cold.add(kind);
				} else {
					ok = kind == c[1];
				}
				helper.assertTrue(ok, "%s gave a %s camp".formatted(key.identifier(), kind.id()));
			}
		}
		helper.assertTrue(cold.size() == 2, "snowy biomes should give both Stray and Frostbite camps, got " + cold);
		helper.succeed();
	}

	/** Core. A survival player within range makes the roster appear: a small camp's five and one larger, tougher, better-geared leader (the floors this shallow field can't fit send their guards to the ones it can). */
	public void rosterAppearsWithALeader(GameTestHelper helper) {
		CampPiece piece = camp(helper, CampKind.SKELETON, 7L);
		CampSite site = site(helper, piece);
		helper.assertTrue(site.armed() && !site.spawned(), "a new camp is armed and waiting");
		helper.assertTrue(!banners(helper.getLevel(), piece.getBoundingBox()).isEmpty(), "the camp should fly at least one banner");
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 8.0, 2.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		helper.succeedWhen(() -> {
			helper.assertTrue(site.spawned(), "the roster should appear with a player near");
			helper.assertTrue(site.planned() == 2 && site.members().size() == CampTuning.rosterTotal(CampTuning.Size.SMALL, 2), "a small camp's roster of 6, found " + site.members().size());
			int leaders = 0;
			for (var uuid : site.members()) {
				Entity e = helper.getLevel().getEntity(uuid);
				helper.assertTrue(e instanceof Mob && e.getType() == CampKind.SKELETON.mob(), "a camp member is a skeleton: " + e);
				Mob mob = (Mob) e;
				if (CampRoster.isLeader(mob)) {
					leaders++;
					helper.assertTrue(mob.getAttributeValue(Attributes.SCALE) > 1.0 && mob.getMaxHealth() > 20.0F
							&& mob.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "the leader is larger, tougher, geared");
					helper.assertTrue(!(mob.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem() instanceof net.minecraft.world.item.BannerItem), "no banner on the leader");
				}
			}
			helper.assertTrue(leaders == 1, "one leader, found " + leaders + "; members: " + site.members().stream().map(helper.getLevel()::getEntity).map(e -> e == null ? "(not loaded)" : io.github.bubba8587.shared.test.Explain.entity(helper, e)).toList());
			helper.getLevel().getServer().getPlayerList().remove(player);
			for (var uuid : site.members()) {
				Entity e = helper.getLevel().getEntity(uuid);
				if (e != null) {
					e.discard();
				}
			}
		});
	}

	/**
	 * Breaking every banner stops a cleared camp for good (it never resets); a banner of another kind put in the area
	 * doesn't arm it, but putting one of its own banners back re-arms it, and it resets at the next check.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 40)
	public void bannersAreTheKey(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.ZOMBIE, 11L);
		CampSite site = site(helper, piece);
		List<Mob> roster = CampRoster.spawn(level, site);
		helper.assertTrue(!roster.isEmpty(), "roster spawned");
		for (BlockPos banner : banners(level, piece.getBoundingBox())) {
			level.setBlock(banner, Blocks.AIR.defaultBlockState(), 3);
		}
		helper.assertTrue(Boolean.FALSE.equals(CampSites.recheck(level, site)) && !site.armed(), "no banner standing: disarmed");
		roster.forEach(Entity::discard);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(site.members().isEmpty(), "the roster's removal is counted: " + site.members().size());
			CampSites.resetCheck(level, site, true);
			helper.assertTrue(site.spawned(), "a camp with no banner never resets");
			// A skeleton camp's banner at the edge of this zombie camp doesn't count.
			BlockPos edge = piece.centre().offset(4, 1, 0);
			level.setBlock(edge, CampBanners.standing(CampKind.SKELETON).defaultBlockState(), 3);
			CampBanners.paint(level.getBlockEntity(edge), CampKind.SKELETON, level.registryAccess());
			helper.assertTrue(Boolean.FALSE.equals(CampSites.recheck(level, site)) && !site.armed(), "another kind's banner doesn't arm it");
			// Its own kind's banner put back there does.
			level.setBlock(edge, CampBanners.standing(CampKind.ZOMBIE).defaultBlockState().setValue(BannerBlock.ROTATION, 0), 3);
			CampBanners.paint(level.getBlockEntity(edge), CampKind.ZOMBIE, level.registryAccess());
			helper.assertTrue(Boolean.TRUE.equals(CampSites.recheck(level, site)) && site.armed(), "a banner put back re-arms it");
			CampSites.resetCheck(level, site, false);
			helper.assertTrue(!site.spawned(), "re-armed, it resets at the next check");
			helper.succeed();
		});
	}

	/**
	 * A pillager outpost is a camp: vanilla's watchtower spawns no pillagers of its own; a survival player near makes
	 * the roster appear once (captain plus {@link CampTuning#OUTPOST_ROSTER}, lookouts on the top floor); its banners
	 * are the key (all gone: disarmed, no reset; one back: re-armed, sure to reset); one with no banner gets one.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = FIELD, skyAccess = true, maxTicks = 120)
	public void outpostIsACampOfPillagers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(new BlockPos(8, 7, 16));
		var template = level.getStructureTemplateManager().getOrEmpty(net.minecraft.resources.Identifier.withDefaultNamespace("pillager_outpost/watchtower"));
		var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
		template.placeInWorld(level, corner, corner, settings, RandomSource.create(1L), 2);
		BoundingBox tower = template.getBoundingBox(settings, corner);
		BoundingBox box = tower.inflatedBy(8).encapsulate(helper.absolutePos(new BlockPos(0, 4, 0)));
		List<BlockPos> banners = banners(level, tower);
		helper.assertTrue(banners.size() == 8, "the watchtower has its 8 banners, found " + banners.size());
		CampSite outpost = CampSites.registerOutpost(level, box, tower);
		BlockPos inside = helper.absolutePos(new BlockPos(4, 8, 4));
		var spawns = level.getChunkSource().getGenerator().getMobsAt(level, level.structureManager(), net.minecraft.world.entity.MobCategory.MONSTER, inside);
		helper.assertTrue(spawns.unwrap().stream().noneMatch(d -> d.value().type() == net.minecraft.world.entity.EntityTypes.PILLAGER), "no vanilla pillager spawns");
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 8.0, 2.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(outpost.spawned(), "the roster appears");
			List<Mob> roster = new ArrayList<>();
			for (var id : outpost.members()) {
				if (level.getEntity(id) instanceof Mob mob) {
					roster.add(mob);
				}
			}
			helper.assertTrue(roster.size() == CampTuning.OUTPOST_ROSTER + 1, "captain plus roster, got " + roster.size());
			long captains = roster.stream().filter(m -> m instanceof net.minecraft.world.entity.raid.Raider r && r.isCaptain()).count();
			helper.assertTrue(captains == 1, "exactly one captain (ominous banner), got " + captains);
			helper.assertTrue(roster.stream().allMatch(m -> m.getType() == net.minecraft.world.entity.EntityTypes.PILLAGER), "all pillagers");
			int topY = tower.minY() + 14;
			long lookouts = roster.stream().filter(m -> m.getBlockY() == topY && tower.isInside(m.blockPosition())).count();
			helper.assertTrue(lookouts == CampTuning.OUTPOST_LOOKOUTS, "lookouts on the top floor (y " + topY + "), got " + lookouts);
			long nearby = level.getEntitiesOfClass(net.minecraft.world.entity.monster.illager.Pillager.class, net.minecraft.world.phys.AABB.of(box).inflate(16)).size();
			helper.assertTrue(nearby == CampTuning.OUTPOST_ROSTER + 1, "no other pillagers, got " + nearby);
			// Banners are the key.
			for (BlockPos banner : banners) {
				level.setBlock(banner, Blocks.AIR.defaultBlockState(), 3);
			}
			helper.assertTrue(Boolean.FALSE.equals(CampSites.recheck(level, outpost)) && !outpost.armed(), "every banner gone: disarmed");
			for (Mob mob : roster) {
				mob.discard();
			}
		});
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(outpost.members().isEmpty(), "roster cleared");
			CampSites.resetCheck(level, outpost, true);
			helper.assertTrue(outpost.spawned(), "disarmed, it never resets");
			level.setBlock(banners.getFirst(), Blocks.BANNER.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState(), 3);
			helper.assertTrue(Boolean.TRUE.equals(CampSites.recheck(level, outpost)) && outpost.armed(), "a banner put back re-arms it");
			CampSites.resetCheck(level, outpost, false);
			helper.assertTrue(!outpost.spawned(), "re-armed, it resets at the next check");
			// An outpost with no banner at all gets one on first sight.
			level.setBlock(banners.getFirst(), Blocks.AIR.defaultBlockState(), 3);
			CampSite bare = CampSites.registerOutpost(level, box, tower);
			helper.assertTrue(CampSites.tidy(level, bare) && banners(level, tower).size() == 1, "a bare outpost gets a banner on its tower");
			helper.succeed();
		});
	}

	/**
	 * Lighting a fire quiets a camp (owner): with a lit campfire in its area the roster doesn't appear and the camp
	 * doesn't reset; put the fire out and both work again.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = FIELD, skyAccess = true, maxTicks = 120)
	public void aLitFireQuietsTheCamp(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.SKELETON, 17L);
		CampSite site = site(helper, piece);
		BlockPos outside = new BlockPos(piece.getBoundingBox().maxX() + 1, piece.centre().getY() + 1, piece.centre().getZ());
		level.setBlock(outside, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), 3);
		CampSites.recheck(level, site);
		helper.assertTrue(!site.quiet(), "a lit campfire a block outside the camp's area doesn't quiet it");
		level.setBlock(outside, Blocks.AIR.defaultBlockState(), 3);
		BlockPos fire = piece.centre().offset(-4, 1, 3);
		level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), 3);
		CampSites.recheck(level, site);
		helper.assertTrue(site.quiet(), "a lit campfire in the camp quiets it");
		helper.assertTrue(piece.getBoundingBox().isInside(fire), "the fire is inside the camp");
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 8.0, 2.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(!site.spawned(), "no roster while the fire burns");
			// Quiet camps don't reset either: a cleared, armed camp stays cleared.
			level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), 3);
		});
		helper.runAfterDelay(90, () -> {
			helper.assertTrue(!site.quiet() && site.spawned(), "fire out: the roster appears");
			helper.getLevel().getServer().getPlayerList().remove(player);
			for (var uuid : site.members()) {
				Entity e = level.getEntity(uuid);
				if (e != null) {
					e.discard();
				}
			}
			helper.runAfterDelay(2, () -> {
				level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), 3);
				CampSites.recheck(level, site);
				CampSites.resetCheck(level, site, true);
				helper.assertTrue(site.spawned(), "a quiet camp doesn't reset");
				helper.succeed();
			});
		});
	}

	/** Every camp has shade to spare: the underground room (all its floor cells usable) plus the lean-to and the towers. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 80)
	public void campsHaveShadeAndARoom(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = CampsGameTest.build(helper, helper.absolutePos(CENTRE), CampKind.ZOMBIE, CampTuning.Size.SMALL, 23L);
		CampSite site = site(helper, piece);
		io.github.bubba8587.shared.test.SettledLight.now(helper);
		shadeCounted(helper, level, piece, site);
	}

	private static void shadeCounted(GameTestHelper helper, ServerLevel level, CampPiece piece, CampSite site) {
		int room = 0;
		int above = 0;
		for (BlockPos spot : site.shade()) {
			BlockPos at = io.github.bubba8587.bubbas_reworked_mobs.camp.CampShade.resolve(level, spot);
			if (at == null) {
				continue;
			}
			helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.camp.CampShade.covered(level, at.above(2)), "a shade spot is roofed: " + at.toShortString());
			if (at.getY() < piece.centre().getY()) {
				room++;
			} else {
				above++;
			}
		}
		helper.assertTrue(room >= 4, "the room should be usable shade, found " + room);
		helper.assertTrue(above >= 2, "shade above ground (lean-tos, towers), found " + above);
		// A zombie on the tunnel's stairs can walk down into the room. (The tunnel surfaces just past this small test
		// field's barrier wall; the whole walk from the surface is checked on a natural camp in the client part camps.)
		String down = Walks.zombie(level, piece.tunnelStep(2), piece.roomSpot(), 1.0, 0);
		helper.assertTrue(down == null, "the room should be reachable down its tunnel from the surface: " + down);
		helper.succeed();
	}

	/**
	 * Room stairs: a zombie in the underground room, and one the size of a leader, can path up the tunnel and out onto
	 * the clearing beside the fire, every kind and size, several seeds each (the field is put back between camps), and
	 * once each on land rising round the camp.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void zombieCanClimbOutOfTheRoom(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		List<String> stuck = new ArrayList<>();
		int tried = 0;
		for (CampKind kind : CampKind.values()) {
			for (CampTuning.Size size : CampTuning.Size.values()) {
				for (long seed = 0; seed < 4; seed++) {
					resetField(helper);
					if (seed == 3) {
						if (kind.nether()) {
							continue;
						}
						bowl(helper); // land rising round the camp
					}
					long s = seed * 104729L + kind.ordinal() * 31L + size.ordinal();
					CampPiece piece = CampsGameTest.build(helper, at, kind, size, s);
					for (int k = 1; k <= 2; k++) {
						BlockPos past = piece.tunnelTop().relative(piece.stairsOut(), k);
						boolean flush = !level.getBlockState(past).getCollisionShape(level, past).isEmpty()
								&& level.getBlockState(past.above()).getCollisionShape(level, past.above()).isEmpty()
								&& level.getBlockState(past.above(2)).getCollisionShape(level, past.above(2)).isEmpty();
						if (!flush) {
							stuck.add(kind.id() + "/" + size.id() + "/" + s + (seed == 3 ? " on a slope" : "") + ": the way out isn't flush with the top step: "
									+ mouth(level, piece));
							break;
						}
					}
					BlockPos target = piece.fireSide();
					for (double scale : new double[] { 1.0, CampTuning.LEADER_SCALE }) {
						String up = Walks.zombie(level, piece.roomSpot(), target, scale, 1);
						tried++;
						if (up != null) {
							stuck.add(kind.id() + "/" + size.id() + "/" + s + (scale > 1.0 ? " leader-sized" : "") + " " + up + " top " + mouth(level, piece));
						}
					}
				}
			}
		}
		resetField(helper);
		helper.assertTrue(stuck.isEmpty(), stuck.size() + " faults in " + tried + " walks out of the room: " + stuck.subList(0, Math.min(4, stuck.size())));
		helper.succeed();
	}

	/**
	 * Nether outpost rooms, the deepest: a zombie and a leader-sized one in the room can path up to the fire's open
	 * side, every size, seeds 100 to 139 (the long walk past a fire on the far side of the tunnel).
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void outpostRoomWalksUpToTheFireOnManySeeds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		List<String> stuck = new ArrayList<>();
		int tried = 0;
		for (CampTuning.Size size : CampTuning.Size.values()) {
			for (long seed = 100; seed < 140; seed++) {
				resetField(helper);
				long s = seed * 104729L + CampKind.PIGLIN.ordinal() * 31L + size.ordinal();
				CampPiece piece = CampsGameTest.build(helper, at, CampKind.PIGLIN, size, s);
				for (double scale : new double[] { 1.0, CampTuning.LEADER_SCALE }) {
					String up = Walks.zombie(level, piece.roomSpot(), piece.fireSide(), scale, 1);
					tried++;
					if (up != null) {
						stuck.add(size.id() + "/" + s + (scale > 1.0 ? " leader-sized " : " ") + up);
					}
				}
			}
		}
		resetField(helper);
		helper.assertTrue(stuck.isEmpty(), stuck.size() + " faults in " + tried + " walks up to the fire: " + stuck.subList(0, Math.min(4, stuck.size())));
		helper.succeed();
	}

	/**
	 * A camp comes out block for block the same however its chunks fall and whatever order they build in, on a field
	 * reset each time (every kind and size, two seeds): built whole, then cut into slices {@link #SLICE} blocks wide,
	 * built forwards and backwards, then the same with the edges moved one block over, so every two neighbouring
	 * columns stand either side of an edge in some build, in both orders. The edges are placed from the camp, not the
	 * world. Blocks compared, not their states: a fence's sides at a chunk edge follow build order, as in worldgen.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void campsBuildTheSameInAnyChunkOrder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		List<String> diffs = new ArrayList<>();
		String[] builds = { "whole", "forwards", "backwards", "shifted forwards", "shifted backwards" };
		for (CampKind kind : CampKind.values()) {
			for (CampTuning.Size size : CampTuning.Size.values()) {
				for (long seed = 0; seed < 2; seed++) {
					long s = seed * 104729L + kind.ordinal() * 31L + size.ordinal();
					java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> whole = new java.util.HashMap<>();
					for (int build = 0; build < builds.length; build++) {
						resetField(helper);
						io.github.bubba8587.shared.test.SettledLight.now(helper);
						int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
						CampPiece piece = new CampPiece(s, new BlockPos(at.getX(), ground, at.getZ()), kind, size, CampCommand.liveGround(level));
						BoundingBox box = piece.getBoundingBox();
						TestWalls.assertInside(helper, box, "a " + size.id() + " " + kind.id() + " camp");
						int width = build == 0 ? Integer.MAX_VALUE / 4 : SLICE;
						int shift = build >= 3 ? SLICE / 2 : 0;
						int ox = at.getX() + shift;
						int oz = at.getZ() + shift;
						List<BoundingBox> slices = new ArrayList<>();
						for (int x = build == 0 ? box.minX() : ox + Math.floorDiv(box.minX() - ox, width) * width; x <= box.maxX(); x += width) {
							for (int z = build == 0 ? box.minZ() : oz + Math.floorDiv(box.minZ() - oz, width) * width; z <= box.maxZ(); z += width) {
								slices.add(new BoundingBox(x, level.getMinY(), z, Math.min(x + width - 1, box.maxX()), level.getMaxY(), Math.min(z + width - 1, box.maxZ())));
							}
						}
						if (build == 2 || build == 4) {
							java.util.Collections.reverse(slices);
						}
						for (BoundingBox slice : slices) {
							piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), slice,
									new net.minecraft.world.level.ChunkPos(slice.minX() >> 4, slice.minZ() >> 4), at);
						}
						int n = 0;
						List<String> few = new ArrayList<>();
						for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
							var st = level.getBlockState(p);
							if (build == 0) {
								whole.put(p.immutable(), st);
							} else if (whole.get(p).getBlock() != st.getBlock()) {
								n++;
								if (few.size() < 6) {
									few.add(p.subtract(at).toShortString() + " " + whole.get(p).getBlock().getDescriptionId().replaceFirst("^.*[.]", "") + "->" + st.getBlock().getDescriptionId().replaceFirst("^.*[.]", ""));
								}
							}
						}
						if (n > 0) {
							diffs.add(kind.id() + "/" + size.id() + "/" + s + " " + builds[build] + ": " + n + " blocks differ, e.g. " + few);
						}
					}
				}
			}
		}
		resetField(helper);
		helper.assertTrue(diffs.isEmpty(), diffs.size() + " camp builds differ from the camp built whole: " + diffs.subList(0, Math.min(4, diffs.size())));
		helper.succeed();
	}

	/** Slice width for the chunk-order test: two, so two builds put an edge between every two neighbouring columns. */
	private static final int SLICE = 2;

	/**
	 * Stables: every large camp and some medium ones have one (none small, none in Nether outposts); its
	 * mounts appear with the roster, 1 or 2, the kind's undead mount or a captive horse or donkey, all leashed to the
	 * tether post, persistent, under the roof and off the roster. They are re-made only when the stable has none and
	 * its post stands.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void stablesHoldTetheredMounts(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		int medium = 0;
		int mediumWith = 0;
		List<String> largeWithout = new ArrayList<>();
		for (CampKind kind : CampKind.values()) {
			for (long seed = 0; seed < 32; seed++) {
				for (CampTuning.Size size : CampTuning.Size.values()) {
					boolean has = new CampPiece(seed * 7919L + kind.ordinal(), at, kind, size).hasStable();
					if (kind.nether() || size == CampTuning.Size.SMALL) {
						helper.assertTrue(!has, "no stable in a " + size.id() + " " + kind.id() + " camp");
					} else if (size == CampTuning.Size.LARGE) {
						if (!has) {
							largeWithout.add(kind.id() + " seed " + (seed * 7919L + kind.ordinal()));
						}
					} else {
						medium++;
						mediumWith += has ? 1 : 0;
					}
				}
			}
		}
		helper.assertTrue(largeWithout.isEmpty(), "every large camp has a stable; " + largeWithout.size() + " of 160 without: "
				+ largeWithout.subList(0, Math.min(6, largeWithout.size())));
		helper.assertTrue(mediumWith > 0 && mediumWith < medium, "some medium camps have a stable, some don't: " + mediumWith + " of " + medium);
		for (CampKind kind : CampKind.values()) {
			if (kind.nether()) {
				continue;
			}
			resetField(helper);
			CampPiece piece = CampsGameTest.build(helper, at, kind, CampTuning.Size.LARGE, 17L + kind.ordinal());
			CampSite site = site(helper, piece);
			helper.assertTrue(site.hasStable() && piece.hasStable(), "a large camp's site knows its stable: site " + site.hasStable() + ", piece " + piece.hasStable() + ", " + kind.id());
			BlockPos post = piece.tetherPosts().getFirst();
			helper.assertTrue(level.getBlockState(post).getBlock() instanceof net.minecraft.world.level.block.FenceBlock, kind.id() + ": the stable's tether post stands at "
					+ helper.relativePos(post).toShortString() + ", found " + level.getBlockState(post) + " over " + level.getBlockState(post.below()) + ", camp centre "
					+ helper.relativePos(piece.centre()).toShortString() + ", in chunk at " + (post.getX() & 15) + " " + (post.getZ() & 15));
			List<Mob> roster = CampRoster.spawn(level, site);
			List<Mob> mounts = mounts(level, post);
			helper.assertTrue(!mounts.isEmpty() && mounts.size() <= CampTuning.STABLE_MOUNTS_MAX, kind.id() + ": 1-2 mounts, found " + mounts.size());
			for (Mob mount : mounts) {
				var type = mount.getType();
				helper.assertTrue(type == kind.undeadMount() || type == net.minecraft.world.entity.EntityTypes.HORSE || type == net.minecraft.world.entity.EntityTypes.DONKEY,
						kind.id() + " stable holds " + type);
				helper.assertTrue(mount instanceof net.minecraft.world.entity.Leashable l && l.getLeashHolder() instanceof net.minecraft.world.entity.decoration.LeashFenceKnotEntity knot
						&& knot.getPos().equals(post), "a stable mount is leashed to the post " + post.toShortString() + ": " + io.github.bubba8587.shared.test.Explain.entity(helper, mount) + " leash " + (mount instanceof net.minecraft.world.entity.Leashable l2 ? l2.getLeashHolder() : null));
				helper.assertTrue(mount.isPersistenceRequired(), "a stable mount is persistent: " + io.github.bubba8587.shared.test.Explain.entity(helper, mount));
				helper.assertTrue(!site.members().contains(mount.getUUID()), "a stable mount isn't on the roster: " + io.github.bubba8587.shared.test.Explain.entity(helper, mount));
				helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.camp.CampShade.covered(level, BlockPos.containing(mount.getX(), mount.getEyeY(), mount.getZ())), "a stable mount stands under the roof: " + type + " at " + mount.blockPosition().subtract(post).toShortString() + " from the post, facing "
						+ piece.stableFacing() + ", centre " + piece.centre().subtract(post).toShortString());
			}
			roster.forEach(Entity::discard);
			CampRoster.spawn(level, site).forEach(Entity::discard);
			helper.assertTrue(mounts(level, post).size() == mounts.size(), "mounts aren't re-made while the stable has some: " + mounts(level, post).size() + " vs " + mounts.size());
			mounts.forEach(Entity::discard);
			CampRoster.spawn(level, site).forEach(Entity::discard);
			List<Mob> again = mounts(level, post);
			helper.assertTrue(!again.isEmpty(), "an empty stable is restocked with the roster: post " + level.getBlockState(post).getBlock() + ", site stable " + site.hasStable());
			again.forEach(Entity::discard);
			level.setBlock(post, Blocks.AIR.defaultBlockState(), 3);
			CampRoster.spawn(level, site).forEach(Entity::discard);
			helper.assertTrue(mounts(level, post).isEmpty(), "no mounts once the tether post is gone: " + mounts(level, post).stream().map(m -> io.github.bubba8587.shared.test.Explain.entity(helper, m)).toList());
		}
		resetField(helper);
		helper.succeed();
	}

	private static List<Mob> mounts(ServerLevel level, BlockPos post) {
		return level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(post).inflate(5.0, 3.0, 5.0), m -> m.entityTags().contains(CampRoster.LIVESTOCK_TAG));
	}

	/**
	 * Trees and the clearing: a birch standing in it goes, trunk and canopy over the clearing; what's left of its canopy
	 * outside is marked to decay (vanilla's leaf distance 7) within 2 s; an oak just outside keeps its trunk and the
	 * canopy over its own ground, but nothing of it hangs over the clearing.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 60)
	public void campClearsTheTreesInItsClearing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		resetField(helper);
		int r = CampTuning.Size.SMALL.radius;
		BlockPos inside = at.offset(r - 2, 0, -2);
		BlockPos outside = at.offset(-r - 3, 0, 1);
		tree(level, inside, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
		tree(level, outside, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
		CampsGameTest.build(helper, at, CampKind.ZOMBIE, CampTuning.Size.SMALL, 7L);
		List<String> faults = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(at.offset(-r - 7, 0, -r - 7), at.offset(r + 7, 16, r + 7))) {
			double d = Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ());
			var st = level.getBlockState(p);
			if (d <= r + 0.5 && (st.is(net.minecraft.tags.BlockTags.LEAVES) || st.is(Blocks.BIRCH_LOG) || st.is(Blocks.OAK_LOG))) {
				faults.add("over the clearing: " + st.getBlock().getName().getString() + " at " + p.subtract(at).toShortString());
			}
		}
		helper.assertTrue(level.getBlockState(outside.above(3)).is(Blocks.OAK_LOG), "the oak outside the clearing lost its trunk");
		helper.runAfterDelay(40, () -> {
			for (BlockPos p : BlockPos.betweenClosed(inside.offset(-4, 0, -4), inside.offset(4, 13, 4))) {
				var st = level.getBlockState(p);
				if (st.is(Blocks.BIRCH_LEAVES) && st.getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) < 7) {
					faults.add("a birch leaf with no trunk isn't decaying at " + p.subtract(at).toShortString());
				}
			}
			resetField(helper);
			helper.assertTrue(faults.isEmpty(), faults.size() + " faults: " + faults.subList(0, Math.min(5, faults.size())));
			helper.succeed();
		});
	}

	/** A test tree: a 9-high trunk with a 7 x 7 x 7 canopy from 5 up (vanilla leaf distances, as worldgen places them). */
	private static void tree(ServerLevel level, BlockPos base, net.minecraft.world.level.block.Block log, net.minecraft.world.level.block.Block leaves) {
		for (int y = 0; y < 9; y++) {
			level.setBlock(base.above(y), log.defaultBlockState(), 2);
		}
		for (BlockPos leaf : BlockPos.betweenClosed(base.offset(-3, 5, -3), base.offset(3, 11, 3))) {
			if (level.getBlockState(leaf).isAir()) {
				int dist = Math.max(1, Math.min(6, Math.abs(leaf.getX() - base.getX()) + Math.abs(leaf.getZ() - base.getZ()) + Math.max(0, leaf.getY() - base.getY() - 8)));
				level.setBlock(leaf, leaves.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE, dist), 2);
			}
		}
	}

	/** Chest tiers: the winding tower's chest in its core and the skull rock's (full and half-buried) at its back, each with its loot table. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void towerAndSkullChestsHoldTheirLoot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		record Case(String what, java.util.function.Function<CampPiece, BlockPos> chest, java.util.function.Predicate<CampPiece> wants, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> loot) {
		}
		List<Case> cases = List.of(new Case("winding tower", CampPiece::windingChest, p -> p.windingChest() != null, io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.CAMP_TOWER_LOOT),
				new Case("skull rock", CampPiece::skullChest, p -> p.skullChest() != null && !p.skullBuried(), io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.CAMP_SKULL_LOOT),
				new Case("buried skull", CampPiece::skullChest, p -> p.skullChest() != null && p.skullBuried(), io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.CAMP_SKULL_LOOT));
		for (Case c : cases) {
			for (CampKind kind : new CampKind[] { CampKind.SKELETON, CampKind.HUSK }) {
				long seed = 0;
				while (!c.wants().test(new CampPiece(seed, at, kind, CampTuning.Size.LARGE))) {
					helper.assertTrue(++seed < 2000, "no large camp with a " + c.what());
				}
				resetField(helper);
				CampPiece piece = CampsGameTest.build(helper, at, kind, CampTuning.Size.LARGE, seed);
				BlockPos chest = c.chest().apply(piece);
				helper.assertTrue(level.getBlockEntity(chest) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box && c.loot().equals(box.getLootTable()),
						c.what() + " (" + kind.id() + " seed " + seed + "): a chest with " + c.loot().identifier() + " at " + chest.toShortString() + ", found "
								+ level.getBlockState(chest).getBlock().getDescriptionId());
				helper.assertTrue(!level.getBlockState(chest).is(Blocks.CHEST) || level.getBlockState(chest.above()).getCollisionShape(level, chest.above()).isEmpty(),
						c.what() + ": the chest can open"); // a barrel opens under anything
			}
		}
		resetField(helper);
		helper.succeed();
	}

	/**
	 * Camp and patrol members come grown and on foot: 1000 zombies set up as members beside a chicken are never babies or
	 * chicken jockeys, and no chicken is added, ridden or taken.
	 */
	@GameTest(maxTicks = 5)
	public void membersAreGrownAndOnFoot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestFloors.stone(helper);
		net.minecraft.world.entity.animal.chicken.Chicken chicken = helper.spawn(net.minecraft.world.entity.EntityTypes.CHICKEN, new BlockPos(4, 1, 3));
		BlockPos at = helper.absolutePos(new BlockPos(3, 1, 3));
		for (int i = 0; i < 1000; i++) {
			net.minecraft.world.entity.monster.zombie.Zombie zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,
					net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
			zombie.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
			CampRoster.finalizeGrownOnFoot(level, zombie, at,
					i % 2 == 0 ? net.minecraft.world.entity.EntitySpawnReason.STRUCTURE : net.minecraft.world.entity.EntitySpawnReason.PATROL);
			helper.assertTrue(!zombie.isBaby(), "a camp member came as a baby");
			helper.assertTrue(!zombie.isPassenger(), "a camp member came riding " + zombie.getVehicle());
			zombie.discard();
		}
		List<net.minecraft.world.entity.animal.chicken.Chicken> chickens = level.getEntitiesOfClass(net.minecraft.world.entity.animal.chicken.Chicken.class,
				new net.minecraft.world.phys.AABB(at).inflate(3.0));
		helper.assertTrue(chickens.size() == 1 && chickens.getFirst() == chicken, "chickens about: " + chickens.size());
		helper.assertTrue(!chicken.isVehicle() && !chicken.isChickenJockey(), "the chicken was taken as a mount");
		chicken.discard();
		helper.succeed();
	}

	/** Rare pathways in camp chests: skull chests can hold a music disc, Nether outpost rooms a netherite upgrade template. */
	@GameTest(maxTicks = 5)
	public void campChestsHoldRareItems(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var discs = io.github.bubba8587.shared.test.LootLook.matching(level, io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.CAMP_SKULL_LOOT,
				e -> e.item().startsWith("minecraft:music_disc_"));
		helper.assertTrue(!discs.isEmpty(), "skull chests can't hold a music disc");
		helper.assertTrue(!io.github.bubba8587.shared.test.LootLook.of(level, io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.OUTPOST_ROOM_LOOT,
				Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE).isEmpty(), "outpost rooms can't hold a netherite upgrade template");
		helper.succeed();
	}

	/** What stands at the tunnel's top: the top step and the two cells past it, ground block and the two above (diagnostics). */
	private static String mouth(ServerLevel level, CampPiece piece) {
		StringBuilder out = new StringBuilder();
		BlockPos top = piece.tunnelTop();
		for (int k = 0; k <= 2; k++) {
			BlockPos cell = top.relative(piece.stairsOut(), k);
			out.append(k).append(':');
			for (int dy = 0; dy <= 2; dy++) {
				out.append(level.getBlockState(cell.above(dy)).getBlock().getDescriptionId().replaceFirst("^.*[.]", "")).append(dy < 2 ? "/" : " ");
			}
		}
		for (int dy = 0; dy <= 3; dy++) {
			out.append("\n room+").append(dy).append(' ');
			for (int dz = -5; dz <= 5; dz++) {
				out.append('|');
				for (int dx = -5; dx <= 5; dx++) {
					BlockPos c = piece.roomSpot().offset(dx, dy, dz);
					var st = level.getBlockState(c);
					out.append(st.isAir() ? '.' : st.getBlock() instanceof net.minecraft.world.level.block.StairBlock ? 'S' : st.is(Blocks.BONE_BLOCK) ? 'b'
							: st.is(Blocks.CHEST) ? 'c' : st.is(Blocks.COBWEB) ? 'w' : '#');
				}
			}
		}
		return out.toString();
	}

	/** Re-reads the worldgen surface heightmap camps build from (a live chunk keeps it as first read). */
	private static void reprimeSurface(GameTestHelper helper) {
		BoundingBox f = TestWalls.area(helper);
		for (int cx = f.minX() >> 4; cx <= f.maxX() >> 4; cx++) {
			for (int cz = f.minZ() >> 4; cz <= f.maxZ() >> 4; cz++) {
				net.minecraft.world.level.levelgen.Heightmap.primeHeightmaps(helper.getLevel().getChunk(cx, cz),
						java.util.EnumSet.of(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG));
			}
		}
	}

	/** Raises the field's ground round its middle: a block per two blocks out past 6, three at most. */
	private static void bowl(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BoundingBox f = TestWalls.area(helper);
		for (int x = 0; x < f.getXSpan(); x++) {
			for (int z = 0; z < f.getZSpan(); z++) {
				int raise = Math.clamp((int) (Math.hypot(x - f.getXSpan() / 2, z - f.getZSpan() / 2) - 6.0) / 2, 0, 3);
				for (int y = 8; y <= 7 + raise; y++) {
					level.setBlock(helper.absolutePos(new BlockPos(x, y - 1, z)), Blocks.DIRT.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
					level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.GRASS_BLOCK.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
				}
			}
		}
		reprimeSurface(helper);
	}

	/** Under the field (its bottom is y 0): as deep as a camp's dungeon floors reach below its ground at y 7. */
	private static final int UNDER = 20;

	/**
	 * Puts the camp field back as it was (stone, dirt, grass, air above), down through every block a camp's dungeon
	 * reads or carves, and removes the entities on it; never past the test's walls, where another test stands.
	 */
	static void resetField(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BoundingBox f = TestWalls.area(helper);
		for (int x = 0; x < f.getXSpan(); x++) {
			for (int z = 0; z < f.getZSpan(); z++) {
				for (int y = -UNDER; y < 32; y++) {
					var state = y < 5 ? Blocks.STONE.defaultBlockState() : y < 7 ? Blocks.DIRT.defaultBlockState() : y == 7 ? Blocks.GRASS_BLOCK.defaultBlockState()
							: Blocks.AIR.defaultBlockState();
					BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
					if (level.getBlockState(pos) != state) {
						level.setBlock(pos, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		BoundingBox box = new BoundingBox(f.minX(), f.minY() - UNDER, f.minZ(), f.maxX(), f.minY() + 31, f.maxZ());
		BoundingBox field = new BoundingBox(f.minX(), f.minY(), f.minZ(), f.maxX(), f.minY() + 31, f.maxZ());
		// the margin: only this field's camp mobs
		for (Entity e : level.getEntitiesOfClass(Entity.class, net.minecraft.world.phys.AABB.of(box), e -> !(e instanceof net.minecraft.world.entity.player.Player))) {
			boolean ours = field.isInside(e.blockPosition()) || !(e instanceof net.minecraft.world.entity.Mob mob)
					|| mob.hasHome() && box.isInside(mob.getHomePosition());
			if (ours) {
				e.discard();
			}
		}
		reprimeSurface(helper);
	}

	/** At noon the roster appears in shade, and a camp zombie burning in the sun takes cover (vanilla's sun goals). */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_noon", structure = FIELD, skyAccess = true, maxTicks = 300)
	public void exposedCampMobsSeekShade(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.ZOMBIE, 29L);
		CampSite site = site(helper, piece);
		io.github.bubba8587.shared.test.SettledLight.now(helper);
		seekShade(helper, level, site);
	}

	private static void seekShade(GameTestHelper helper, ServerLevel level, CampSite site) {
		List<Mob> roster = CampRoster.spawn(level, site);
		for (Mob mob : roster) {
			helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.camp.CampShade.covered(level, BlockPos.containing(mob.getX(), mob.getEyeY(), mob.getZ())),
					"by day the roster appears in the shade: " + mob.blockPosition().toShortString() + " centre " + site.centre().toShortString()
					+ " leader " + CampRoster.isLeader(mob));
		}
		// A zombie (not the helmeted leader; bare-headed, as a helmet keeps the sun off) out by the fire, burning: it
		// takes cover with vanilla's flee-the-sun goal, which camp zombies are given.
		Mob walker = roster.getLast();
		walker.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
		BlockPos open = site.centre().offset(2, 1, 2);
		walker.snapTo(open.getX() + 0.5, open.getY(), open.getZ() + 0.5, 0.0F, 0.0F);
		walker.igniteForSeconds(8.0F);
		helper.succeedWhen(() -> {
			helper.assertTrue(!level.canSeeSky(BlockPos.containing(walker.getX(), walker.getEyeY(), walker.getZ())), "the burning zombie should take cover: " + io.github.bubba8587.shared.test.Explain.entity(helper, walker));
			roster.forEach(Entity::discard);
		});
	}

	/**
	 * By day a camp zombie and skeleton in a roofed shelter keep to the shade while idle (their paths stop at the
	 * shade); given a survival player in the sun as a target, their paths reach the sun and the zombie walks out into
	 * it; with the target gone, the skeleton's paths stop at the shade again.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_chase_noon", structure = FIELD, skyAccess = true, maxTicks = 500)
	public void campMobsChaseIntoTheSun(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 4; x <= 10; x++) {
			for (int z = 4; z <= 10; z++) {
				helper.setBlock(new BlockPos(x, 11, z), Blocks.STONE);
				for (int y = 8; y <= 10; y++) {
					if (x == 4 || z == 4 || z == 10) {
						helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
					}
				}
			}
		}
		io.github.bubba8587.shared.test.SettledLight.now(helper);
		for (int x = 5; x <= 18; x++) {
			for (int z = 5; z <= 9; z++) {
				helper.assertTrue(level.canSeeSky(helper.absolutePos(new BlockPos(x, 8, z))) == (x > 10),
						"shaded under the roof, sunlit past it: wrong at " + x + " " + z);
			}
		}
		sunChase(helper, level);
	}

	private static Mob sunMob(GameTestHelper helper, net.minecraft.world.entity.EntityType<? extends Mob> type, BlockPos at) {
		Mob mob = helper.spawn(type, at);
		mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
		mob.setPersistenceRequired();
		mob.addTag(CampTuning.CAMP_TAG);
		return mob;
	}

	private static long sunlitNodes(ServerLevel level, Mob mob, Vec3 to) {
		mob.getNavigation().stop();
		mob.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
		net.minecraft.world.level.pathfinder.Path path = mob.getNavigation().getPath();
		if (path == null) {
			return -1;
		}
		long lit = 0;
		for (int i = 0; i < path.getNodeCount(); i++) {
			if (level.canSeeSky(path.getNodePos(i))) {
				lit++;
			}
		}
		return lit;
	}

	private static void sunChase(GameTestHelper helper, ServerLevel level) {
		BlockPos zombieAt = new BlockPos(6, 8, 6);
		BlockPos skeletonAt = new BlockPos(6, 8, 8);
		Vec3 sun = helper.absoluteVec(new Vec3(17.5, 8.0, 7.5));
		helper.assertTrue(level.canSeeSky(BlockPos.containing(sun)) && !level.canSeeSky(helper.absolutePos(zombieAt))
				&& !level.canSeeSky(helper.absolutePos(skeletonAt)), "the shelter is shaded and the player's spot is sunlit");
		Mob zombie = sunMob(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, zombieAt);
		Mob skeleton = sunMob(helper, net.minecraft.world.entity.EntityTypes.SKELETON, skeletonAt);
		skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(Items.BOW));
		((net.minecraft.world.entity.monster.skeleton.AbstractSkeleton) skeleton).reassessWeaponGoal();
		List<Mob> mobs = List.of(zombie, skeleton);
		helper.runAfterDelay(6, () -> {
			for (Mob mob : mobs) {
				var goals = mob.getGoalSelector().getAvailableGoals();
				helper.assertTrue(goals.stream().noneMatch(g -> g.getGoal().getClass() == net.minecraft.world.entity.ai.goal.RestrictSunGoal.class
						|| g.getGoal().getClass() == net.minecraft.world.entity.ai.goal.FleeSunGoal.class), mob.getType() + " has no vanilla sun goals left");
				helper.assertTrue(goals.stream().filter(g -> g.getGoal() instanceof io.github.bubba8587.bubbas_reworked_mobs.camp.CampSunGoals.Shelter).count() == 1
						&& goals.stream().filter(g -> g.getGoal() instanceof io.github.bubba8587.bubbas_reworked_mobs.camp.CampSunGoals.Flee).count() == 1,
						mob.getType() + " has the camp sun goals once");
				helper.assertTrue(mob.getTarget() == null, mob.getType() + " starts with no target");
				long lit = sunlitNodes(level, mob, sun);
				helper.assertTrue(lit == 0, "idle, a camp " + mob.getType() + "'s path stops at the shade (sunlit nodes " + lit + ")");
			}
			ServerPlayer player = TestPlayers.survival(helper);
			player.snapTo(sun.x, sun.y, sun.z, 0.0F, 0.0F);
			zombie.setTarget(player);
			skeleton.setTarget(player);
			helper.runAfterDelay(4, () -> {
				long lit = sunlitNodes(level, skeleton, sun);
				helper.assertTrue(lit > 0, "fighting, a camp skeleton's path reaches the sun (sunlit nodes " + lit + ")");
				awaitZombieInSun(helper, level, zombie, skeleton, player, Vec3.atBottomCenterOf(skeletonAt), sun);
			});
		});
	}

	private static void awaitZombieInSun(GameTestHelper helper, ServerLevel level, Mob zombie, Mob skeleton, ServerPlayer player, Vec3 skeletonAt, Vec3 sun) {
		if (!level.canSeeSky(BlockPos.containing(zombie.getX(), zombie.getEyeY(), zombie.getZ()))) {
			helper.assertTrue(zombie.getTarget() == player, "the zombie keeps its target");
			helper.assertTrue(helper.getTick() < 480, "the zombie should chase out into the sun, still at " + helper.relativePos(zombie.blockPosition()).toShortString());
			helper.runAfterDelay(1, () -> awaitZombieInSun(helper, level, zombie, skeleton, player, skeletonAt, sun));
			return;
		}
		// the zombie chased out into the sun; with the player gone, the skeleton shelters again
		TestPlayers.remove(helper, player);
		skeleton.setTarget(null);
		Vec3 back = helper.absoluteVec(skeletonAt);
		skeleton.snapTo(back.x, back.y, back.z, 0.0F, 0.0F);
		helper.runAfterDelay(4, () -> {
			long again = sunlitNodes(level, skeleton, sun);
			helper.assertTrue(skeleton.getTarget() == null && again == 0, "target gone, the skeleton's path stops at the shade again (sunlit nodes " + again
					+ ", target " + skeleton.getTarget() + ")");
			zombie.discard();
			skeleton.discard();
			helper.succeed();
		});
	}

	/**
	 * Every block of a built camp can stay where it is: nothing that needs support (ladders, banners, carpets, plants,
	 * skulls) is placed without it, so no block update pops it off. And camps are dark (owner, 2026-11-22: no fire, no
	 * light at all): no block in one gives off light. One camp of each kind.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void everyCampBlockIsSupported(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> loose = new ArrayList<>();
		List<String> lit = new ArrayList<>();
		long seed = 31L;
		for (CampKind kind : CampKind.values()) {
			resetField(helper); // bare ground for each camp
			io.github.bubba8587.shared.test.SettledLight.now(helper); // light the weeds are placed by
			CampPiece piece = CampsGameTest.build(helper, helper.absolutePos(CENTRE), kind, CampTuning.Size.SMALL, seed++);
			unsupported(helper, piece.getBoundingBox()).forEach(s -> loose.add(kind.id() + ": " + s));
			BoundingBox box = piece.getBoundingBox();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				if (!kind.nether() && level.getBlockState(pos).getLightEmission() > 0) {
					lit.add(level.getBlockState(pos).getBlock().getDescriptionId().replaceFirst("^.*[.]", "") + "@" + pos.toShortString());
				}
			}
		}
		helper.assertTrue(loose.isEmpty(), "blocks that would pop off: " + loose.subList(0, Math.min(12, loose.size())));
		helper.assertTrue(lit.isEmpty(), "camps are dark, but these give off light: " + lit.subList(0, Math.min(12, lit.size())));
		helper.succeed();
	}

	/**
	 * The fence tidy of the next chunk built keeps a lone post standing on the ground just over its edge (a stable's
	 * tether post) and removes a fence there that touches no block; each of the four sides of a chunk border.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 1)
	public void fenceTidyKeepsALonePostOverTheChunkEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BoundingBox area = TestWalls.area(helper);
		net.minecraft.world.level.block.state.BlockState fence = Blocks.OAK_FENCE.defaultBlockState();
		List<String> faults = new ArrayList<>();
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			BlockPos post = null;
			for (int x = 2; x < area.getXSpan() - 2 && post == null; x++) {
				for (int z = 2; z < area.getZSpan() - 2 && post == null; z++) {
					BlockPos p = helper.absolutePos(new BlockPos(x, 8, z));
					if (!net.minecraft.world.level.ChunkPos.containing(p).equals(net.minecraft.world.level.ChunkPos.containing(p.relative(d)))) {
						post = p;
					}
				}
			}
			helper.assertTrue(post != null, "no chunk border toward " + d + " in the field");
			BlockPos floating = post.above(3);
			level.setBlock(post, fence, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			level.setBlock(floating, fence, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			net.minecraft.world.level.ChunkPos next = net.minecraft.world.level.ChunkPos.containing(post.relative(d));
			new io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild(level, new BoundingBox(next.getMinBlockX(), level.getMinY(), next.getMinBlockZ(),
					next.getMaxBlockX(), level.getMaxY(), next.getMaxBlockZ())).tidyFences(area);
			if (!(level.getBlockState(post).getBlock() instanceof net.minecraft.world.level.block.FenceBlock)) {
				faults.add(d + ": the post on the ground went");
			}
			if (!level.getBlockState(floating).isAir()) {
				faults.add(d + ": the fence touching nothing stayed");
			}
			level.setBlock(post, Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			level.setBlock(floating, Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
		helper.assertTrue(faults.isEmpty(), "fence tidy over a chunk edge: " + faults);
		helper.succeed();
	}

	/** Test isolation: a finished test's area wipe forgets the camps built in it, so a later test never finds them. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 1)
	public void aWipedTestAreaForgetsItsCamps(GameTestHelper helper) {
		CampSite site = site(helper, camp(helper, CampKind.ZOMBIE, 5L));
		io.github.bubba8587.shared.test.TestCleanup.wipeArea(helper.getLevel(),
				TestWalls.area(helper));
		helper.assertTrue(CampSites.get(helper.getLevel(), site.id()) == null, "the camp is still registered after its area was wiped: centre " + site.centre().toShortString() + ", area " + TestWalls.area(helper));
		helper.succeed();
	}

	/** Camp footprint plan: no two pieces' footprints overlap or touch, for 32 seeds of every kind and size. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 5)
	public void campPiecesNeverOverlap(GameTestHelper helper) {
		List<String> clashes = new ArrayList<>();
		BlockPos at = helper.absolutePos(CENTRE);
		for (CampKind kind : CampKind.values()) {
			for (CampTuning.Size size : CampTuning.Size.values()) {
				for (long seed = 0; seed < 32; seed++) {
					List<CampPiece.Footprint> all = new CampPiece(seed * 7919L + kind.ordinal(), at, kind, size).footprints();
					for (int i = 0; i < all.size(); i++) {
						for (int j = i + 1; j < all.size(); j++) {
							if (!all.get(i).clearOf(all.get(j), 0)) {
								clashes.add(kind.id() + "/" + size.id() + "/" + seed + ": " + all.get(i) + " x " + all.get(j));
							}
						}
					}
					// the key and the shade every camp needs: a banner (on a tower or the ground) and a lean-to
					if (all.stream().noneMatch(f -> f.what().equals("banner") || f.what().equals("tower"))) {
						clashes.add(kind.id() + "/" + size.id() + "/" + seed + ": no banner");
					}
					if (all.stream().noneMatch(f -> f.what().equals("lean-to"))) {
						clashes.add(kind.id() + "/" + size.id() + "/" + seed + ": no lean-to");
					}
				}
			}
		}
		helper.assertTrue(clashes.isEmpty(), clashes.size() + " overlaps, e.g. " + clashes.subList(0, Math.min(4, clashes.size())));
		helper.succeed();
	}

	/** The skull rock: a zombie before its mouth can walk inside. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void skullRockCanBeWalkedInto(GameTestHelper helper) {
		walkable(helper, CampKind.SKELETON, p -> p.skullInside() == null || p.skullBuried() ? null : new BlockPos[] { p.skullMouth(), p.skullInside() }, "skull rock");
	}

	/** The half-buried skull rock: a zombie before one eye socket can walk inside. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void buriedSkullCanBeWalkedInto(GameTestHelper helper) {
		walkable(helper, CampKind.STRAY, p -> !p.skullBuried() ? null : new BlockPos[] { p.skullMouth(), p.skullInside() }, "buried skull");
	}

	/** The ribcage: a zombie at one end of its path can walk under the ribs to the other. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void ribcagePathRunsUnderTheRibs(GameTestHelper helper) {
		walkable(helper, CampKind.BOGGED, CampPiece::ribcageEnds, "ribcage");
	}

	/** Fences and chains in built camps: fence sides joined where a neighbour takes them, no lone rail, no chain end hanging in air. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void campFencesEndCleanly(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		long seed = 3L;
		for (CampKind kind : CampKind.values()) {
			resetField(helper); // bare ground for each camp
			CampPiece piece = CampsGameTest.build(helper, helper.absolutePos(new BlockPos(24, 8, 24)), kind, CampTuning.Size.LARGE, seed++);
			faults.addAll(fenceFaults(level, piece.getBoundingBox()));
		}
		helper.assertTrue(faults.isEmpty(), faults.size() + " fence faults, e.g. " + faults.subList(0, Math.min(8, faults.size())));
		helper.succeed();
	}

	/** An outpost built at every offset to the chunk grid, along x and along z: its fences join across every chunk border (the throne is built after the fence tidy). */
	@GameTest(structure = WIDE_FIELD, skyAccess = true, maxTicks = 20)
	public void outpostFencesJoinAtEveryChunkOffset(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		for (int axis = 0; axis < 2; axis++) {
			for (int d = -8; d < 8; d++) {
				resetField(helper);
				BlockPos at = helper.absolutePos(new BlockPos(32 + (axis == 0 ? d : 0), 8, 32 + (axis == 1 ? d : 0)));
				CampPiece piece = CampsGameTest.build(helper, at, CampKind.PIGLIN, CampTuning.Size.LARGE, 0L);
				for (String f : fenceFaults(level, piece.getBoundingBox())) {
					faults.add("centre " + piece.centre().toShortString() + ": " + f);
				}
			}
		}
		helper.assertTrue(faults.isEmpty(), faults.size() + " fence faults, e.g. " + faults.subList(0, Math.min(4, faults.size())));
		helper.succeed();
	}

	/**
	 * Built chunk by chunk under a canopy, as worldgen does, no camp reads a chunk outside the write reach of the chunk
	 * being built (vanilla logs "Detected unsafe terrain read during worldgen" for those).
	 */
	@GameTest(structure = WIDE_FIELD, skyAccess = true, maxTicks = 20)
	public void campBuildsReadOnlyInsideWorldgenReach(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		int r = CampTuning.Size.LARGE.radius;
		int cz = 24;
		while (Math.floorMod(helper.absolutePos(new BlockPos(0, 0, cz)).getZ() - r - 1, 16) != 15) {
			cz++; // the clearing starts on a chunk's last row, so it crosses the whole next chunk
		}
		long seed = 3L;
		for (CampKind kind : CampKind.values()) {
			if (kind.nether()) {
				continue;
			}
			resetField(helper);
			for (int x = 0; x < 64; x++) {
				for (int z = 0; z < 64; z++) {
					level.setBlock(helper.absolutePos(new BlockPos(x, 13, z)), Blocks.MANGROVE_LEAVES.defaultBlockState(),
							net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
				}
			}
			CampPiece piece = new CampPiece(seed++, helper.absolutePos(new BlockPos(32, 7, cz)), kind, CampTuning.Size.LARGE);
			BoundingBox box = piece.getBoundingBox();
			TestWalls.assertInside(helper, box, "a large " + kind.id() + " camp");
			for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
				for (int cZ = box.minZ() >> 4; cZ <= box.maxZ() >> 4; cZ++) {
					net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(cx, cZ);
					BoundingBox chunkBox = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(),
							level.getMaxY(), chunk.getMaxBlockZ());
					piece.postProcess(ReachGuard.wrap(level, chunk, kind + " ", faults), level.structureManager(), level.getChunkSource().getGenerator(),
							level.getRandom(), chunkBox, chunk, piece.getLocatorPosition());
				}
			}
		}
		helper.assertTrue(faults.isEmpty(), faults.size() + " reads past worldgen's reach, e.g. " + faults.subList(0, Math.min(4, faults.size())));
		helper.succeed();
	}

	/** Fences whose sides don't match their neighbours, or that join nothing and touch no block at all. */
	static List<String> fenceFaults(ServerLevel level, BoundingBox box) {
		List<String> faults = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			var state = level.getBlockState(pos);
			if (state.getBlock() instanceof net.minecraft.world.level.block.ChainBlock) {
				net.minecraft.core.Direction.Axis axis = state.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS);
				for (net.minecraft.core.Direction.AxisDirection sign : net.minecraft.core.Direction.AxisDirection.values()) {
					net.minecraft.core.Direction d = net.minecraft.core.Direction.fromAxisAndDirection(axis, sign);
					if (axis == net.minecraft.core.Direction.Axis.Y && d == net.minecraft.core.Direction.DOWN) {
						continue;
					}
					BlockPos n = pos.relative(d);
					var ns = level.getBlockState(n);
					boolean held = ns.getBlock() instanceof net.minecraft.world.level.block.ChainBlock && ns.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) == axis
							|| ns.getBlock() instanceof net.minecraft.world.level.block.FenceBlock || ns.getBlock() instanceof net.minecraft.world.level.block.WallBlock
							|| ns.isFaceSturdy(level, n, d.getOpposite());
					if (!held) {
						faults.add("chain loose " + d.getName() + " @" + pos.toShortString());
					}
				}
				continue;
			}
			if (!(state.getBlock() instanceof net.minecraft.world.level.block.FenceBlock fence)) {
				continue;
			}
			boolean any = false;
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				BlockPos n = pos.relative(d);
				var ns = level.getBlockState(n);
				boolean want = fence.connectsTo(ns, ns.isFaceSturdy(level, n, d.getOpposite()), d.getOpposite());
				boolean has = state.getValue(io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild.propertyOf(d));
				any |= has;
				if (want != has) {
					boolean across = (pos.getX() >> 4) != (n.getX() >> 4) || (pos.getZ() >> 4) != (n.getZ() >> 4);
					faults.add("side " + d.getName() + " @" + pos.toShortString() + " next to " + ns.getBlock().getDescriptionId() + (want ? " (should connect)" : " (should not)")
							+ (across ? " across a chunk border, neighbour chunk " + (level.getChunkSource().getChunkNow(n.getX() >> 4, n.getZ() >> 4) == null ? "not loaded" : "loaded") : ""));
				}
			}
			boolean touches = false;
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
				touches |= !level.getBlockState(pos.relative(d)).isAir();
			}
			if (!any && !touches) {
				faults.add("lone @" + pos.toShortString());
			}
		}
		return faults;
	}

	/** The winding tower: a zombie at the foot of its stair can climb it to the top. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void windingTowerCanBeClimbed(GameTestHelper helper) {
		walkable(helper, CampKind.ZOMBIE, p -> p.windingTop() == null ? null : new BlockPos[] { p.windingFoot(), p.windingTop() }, "winding tower");
	}

	/** A tower ramp: a zombie at its foot can walk up onto the platform. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void towerRampCanBeClimbed(GameTestHelper helper) {
		walkable(helper, CampKind.HUSK, CampPiece::rampEnds, "ramp");
	}

	/** A bridge: a zombie on one tower's platform can walk across to the other's. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void bridgeJoinsTwoTowers(GameTestHelper helper) {
		walkable(helper, CampKind.STRAY, CampPiece::bridgeEnds, "bridge");
	}

	/**
	 * Milestone. Every tower a lookout shoots from (each shooting kind's stilt towers and winding tower) leaves its line of
	 * fire open: an Ice Ball thrown (vanilla's aim, from eye height less 0.1) straight out from the spot at a player on the
	 * ground 12 blocks off clears the platform's edge, the rails included.
	 */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void lookoutsHaveALineOfFire(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		List<String> faults = new ArrayList<>();
		int checked = 0;
		for (CampKind kind : CampKind.values()) {
			if (!kind.shootsFromTowers()) {
				continue;
			}
			long seed = 0;
			while (true) {
				CampPiece plan = new CampPiece(seed, at, kind, CampTuning.Size.LARGE);
				if (plan.windingTop() != null && plan.towerSpots().size() >= 2) {
					break;
				}
				helper.assertTrue(++seed < 2000, "no large " + kind.id() + " camp with towers and a winding tower");
			}
			resetField(helper);
			CampPiece piece = CampsGameTest.build(helper, at, kind, CampTuning.Size.LARGE, seed);
			double feet = piece.centre().getY() + 1.0;
			for (BlockPos spot : piece.towerSpots()) {
				Vec3 from = new Vec3(spot.getX() + 0.5, spot.getY() + EntityTypes.FROSTBITE.getDimensions().eyeHeight() - 0.1, spot.getZ() + 0.5);
				for (Direction d : Direction.Plane.HORIZONTAL) {
					double reach = 12.0;
					Vec3 aim = new Vec3(d.getStepX() * reach, feet + 0.6 - from.y + reach * 0.12, d.getStepZ() * reach);
					Vec3 to = from.add(aim.scale(3.0 / reach));
					net.minecraft.world.phys.BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(from, to,
							net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE,
							net.minecraft.world.phys.shapes.CollisionContext.empty()));
					checked++;
					if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().getY() >= spot.getY()) {
						faults.add(kind.id() + " " + spot.toShortString() + " " + d.getName() + ": " + level.getBlockState(hit.getBlockPos()).getBlock().getName().getString());
					}
				}
			}
		}
		helper.assertTrue(checked > 0, "no tower spots checked");
		helper.assertTrue(faults.isEmpty(), faults.size() + " shots caught at the tower's edge, e.g. " + faults.subList(0, Math.min(8, faults.size())));
		helper.succeed();
	}

	/** Builds the first large camp of this kind that has the piece, checks nothing in it would pop off and a zombie can path from one end to the other. */
	private static void walkable(GameTestHelper helper, CampKind kind, java.util.function.Function<CampPiece, BlockPos[]> ends, String what) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(24, 8, 24));
		long seed = 0;
		while (ends.apply(new CampPiece(seed, at, kind, CampTuning.Size.LARGE)) == null) {
			helper.assertTrue(++seed < 2000, "no large camp with a " + what);
		}
		io.github.bubba8587.shared.test.SettledLight.now(helper); // light the weeds are placed by
		CampPiece piece = CampsGameTest.build(helper, at, kind, CampTuning.Size.LARGE, seed);
		BlockPos[] e = ends.apply(piece);
		List<String> loose = unsupported(helper, piece.getBoundingBox());
		helper.assertTrue(loose.isEmpty(), what + ": blocks that would pop off: " + loose.subList(0, Math.min(12, loose.size())));
		List<String> fences = fenceFaults(level, piece.getBoundingBox());
		helper.assertTrue(fences.isEmpty(), what + " (seed " + seed + ", centre " + piece.centre().toShortString() + "): fence faults " + fences.subList(0, Math.min(8, fences.size())));
		String walk = Walks.zombie(level, e[0], e[1], 1.0, 0);
		helper.assertTrue(walk == null, what + " (seed " + seed + ") should be walkable from " + e[0].toShortString() + " to " + e[1].toShortString() + ": " + walk);
		helper.succeed();
	}

	// --- Nether outposts ----------------------------------------------------------------------------

	/** Nether outposts may only be placed in crimson forests and the Nether wastes. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 1)
	public void netherOutpostBiomes(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		var structure = registries.lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.OUTPOST_KEY);
		var biomes = registries.lookupOrThrow(Registries.BIOME);
		for (var key : List.of(Biomes.CRIMSON_FOREST, Biomes.NETHER_WASTES)) {
			helper.assertTrue(structure.biomes().contains(biomes.getOrThrow(key)), "outposts belong in " + key.identifier());
		}
		for (var key : List.of(Biomes.BASALT_DELTAS, Biomes.SOUL_SAND_VALLEY, Biomes.WARPED_FOREST, Biomes.PLAINS, Biomes.DESERT)) {
			helper.assertTrue(!structure.biomes().contains(biomes.getOrThrow(key)), "no outposts in " + key.identifier());
		}
		helper.succeed();
	}

	/** An outpost's roster: piglins with a brute leader in enchanted gold; its hoglins appear in their pen, one leashed, and stay penned. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = FIELD, skyAccess = true, maxTicks = 200)
	public void outpostRosterAndPennedHoglins(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = CampsGameTest.build(helper, helper.absolutePos(new BlockPos(24, 8, 24)), CampKind.PIGLIN, CampTuning.Size.MEDIUM, 5L);
		CampSite site = site(helper, piece);
		helper.assertTrue(!piece.tetherPosts().isEmpty(), "an outpost has a hoglin pen: built " + piece.getBoundingBox());
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 8.0, 2.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		BlockPos post = piece.tetherPosts().getFirst();
		net.minecraft.world.phys.AABB pen = new net.minecraft.world.phys.AABB(post).inflate(1.9, 2.0, 1.9);
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(site.spawned() && site.members().size() == CampTuning.Size.MEDIUM.roster + 1, "roster of " + site.members().size() + ", spawned " + site.spawned());
			int leaders = 0;
			for (var uuid : site.members()) {
				Entity e = level.getEntity(uuid);
				if (e == null) {
					continue; // wandered out of loaded ground beside a neighbouring test
				}
				helper.assertTrue(e instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin, "an outpost member is a piglin: " + e);
				if (CampRoster.isLeader((Mob) e)) {
					leaders++;
					helper.assertTrue(e.getType() == net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE && ((Mob) e).getMaxHealth() > 50.0F
							&& ((Mob) e).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.GOLDEN_CHESTPLATE), "the leader is a geared brute: " + io.github.bubba8587.shared.test.Explain.entity(helper, e));
				}
			}
			helper.assertTrue(leaders <= 1 && site.members().stream().map(level::getEntity).filter(java.util.Objects::nonNull).count() >= CampTuning.Size.MEDIUM.roster, "one leader, found " + leaders + "; members: " + site.members().stream().map(helper.getLevel()::getEntity).map(e -> e == null ? "(not loaded)" : io.github.bubba8587.shared.test.Explain.entity(helper, e)).toList());
			var hoglins = level.getEntitiesOfClass(net.minecraft.world.entity.monster.hoglin.Hoglin.class, pen.inflate(8.0),
					h -> h.entityTags().contains(CampRoster.LIVESTOCK_TAG));
			helper.assertTrue(hoglins.size() == 2, "a medium outpost keeps two hoglins, found " + hoglins.size() + ": " + hoglins.stream().map(h -> io.github.bubba8587.shared.test.Explain.entity(helper, h)).toList());
			helper.assertTrue(hoglins.stream().anyMatch(h -> h.isLeashed()), "one hoglin is leashed to the tether post " + post.toShortString() + " ("
					+ level.getBlockState(post).getBlock() + "): " + hoglins.stream().map(h -> io.github.bubba8587.shared.test.Explain.entity(helper, h)).toList());
			for (var h : hoglins) {
				helper.assertTrue(pen.contains(h.position()), "hoglin stays in its pen: " + h.blockPosition().toShortString() + " pen " + post.toShortString() + "; " + io.github.bubba8587.shared.test.Explain.entity(helper, h));
				helper.assertTrue(!h.canBeHunted(), "outpost hoglins are not hunted: " + io.github.bubba8587.shared.test.Explain.entity(helper, h));
			}
			level.getServer().getPlayerList().remove(player);
			for (var uuid : site.members()) {
				Entity e = level.getEntity(uuid);
				if (e != null) {
					e.discard();
				}
			}
			hoglins.forEach(Entity::discard);
			helper.succeed();
		});
	}

	/** An outpost: a mob can walk in through its gate, up a ramp onto a tower, and down the tunnel to the portal room. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void outpostGateCanBeWalkedThrough(GameTestHelper helper) {
		walkable(helper, CampKind.PIGLIN, CampPiece::gateEnds, "gate");
	}

	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void outpostRampCanBeClimbed(GameTestHelper helper) {
		walkable(helper, CampKind.PIGLIN, CampPiece::rampEnds, "outpost ramp");
	}

	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void outpostPortalRoomCanBeReached(GameTestHelper helper) {
		walkable(helper, CampKind.PIGLIN, p -> new BlockPos[] { p.tunnelStep(3), p.portalBase().relative(p.portalAlong(), 1).relative(p.portalStairs(), 2) },
				"portal room");
	}

	/** The portal: a lit one is a whole obsidian frame filled with portal; an unlit one whole and empty; a broken one missing a block or two. */
	@GameTest(structure = FIELD, skyAccess = true, maxTicks = 20)
	public void outpostPortalsMatchTheirState(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		java.util.EnumSet<CampPiece.Portal> seen = java.util.EnumSet.noneOf(CampPiece.Portal.class);
		for (long seed = 0; seed < 40 && seen.size() < 3; seed++) {
			CampPiece probe = new CampPiece(seed, helper.absolutePos(CENTRE), CampKind.PIGLIN, CampTuning.Size.SMALL);
			if (!seen.add(probe.portal())) {
				continue;
			}
			resetField(helper);
			CampPiece piece = CampsGameTest.build(helper, helper.absolutePos(CENTRE), CampKind.PIGLIN, CampTuning.Size.SMALL, seed);
			int frame = 0;
			int inner = 0;
			for (int u = 0; u <= 3; u++) {
				for (int v = 0; v <= 4; v++) {
					var state = level.getBlockState(piece.portalBase().relative(piece.portalAlong(), u).above(v));
					if (u == 0 || u == 3 || v == 0 || v == 4) {
						frame += state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN) ? 1 : 0;
					} else {
						inner += state.is(Blocks.NETHER_PORTAL) ? 1 : 0;
					}
				}
			}
			switch (piece.portal()) {
				case LIT -> helper.assertTrue(frame == 14 && inner == 6, "lit portal: frame " + frame + " portal " + inner);
				case UNLIT -> helper.assertTrue(frame == 14 && inner == 0, "unlit portal: frame " + frame + " portal " + inner);
				case BROKEN -> helper.assertTrue(frame >= 12 && frame < 14 && inner == 0, "broken portal: frame " + frame + " portal " + inner);
			}
		}
		helper.assertTrue(seen.size() == 3, "all three portal states in 40 seeds: " + seen);
		helper.succeed();
	}

	/** Blocks in the box that couldn't survive a block update where they are, once the light has caught up (some survive by light). */
	static List<String> unsupported(GameTestHelper helper, BoundingBox box) {
		io.github.bubba8587.shared.test.SettledLight.now(helper, net.minecraft.world.phys.AABB.of(box).inflate(16.0));
		return unsupported(helper.getLevel(), box);
	}

	/** Blocks in the box that couldn't survive a block update where they are (client tests; a server test settles the light first). */
	static List<String> unsupported(ServerLevel level, BoundingBox box) {
		List<String> loose = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			var state = level.getBlockState(pos);
			if (!state.isAir() && !state.canSurvive(level, pos)) {
				StringBuilder column = new StringBuilder();
				for (int dy = -4; dy < 0; dy++) {
					column.append(' ').append(level.getBlockState(pos.above(dy)).getBlock().getDescriptionId().replaceFirst("^.*[.]", ""));
				}
				loose.add(state.getBlock().getDescriptionId().replaceFirst("^.*[.]", "") + "@" + pos.toShortString() + " on" + column);
			}
		}
		return loose;
	}
}
