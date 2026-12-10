// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpunWeb;
import io.github.bubba8587.shared.test.Report;
import io.github.bubba8587.shared.test.MobTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Reports: mob timelines as text (`python3 tools/report.py mobs [name]`; specs/mob-behavior.md "Tracing"). */
public class MobsReports {
	private static final int TURNING_TICKS = 3600;

	/**
	 * Giant spider pathing (owner playtest: rapid turning on the spot at a low web between a short and a tall tree): a giant
	 * roams round its home web there for three minutes at night, then a vanilla spider from the same spot with the same
	 * area as its home; body turning per block moved, next to the vanilla spider's. A creative player watches from 24
	 * blocks up, as a player nearby keeps vanilla's idle timer from stopping the vanilla spider's stroll.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:spiders_night", structure = "bubbas_reworked_mobs-test:territory_field", maxTicks = 2 * TURNING_TICKS + 200)
	public void giantTurning(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GiantSpiderGameTest.shortAndTallTree(helper);
		GiantSpiderGameTest.onlooker(helper);
		Vec3 start = helper.absoluteVec(new Vec3(9.5, 1.0, 7.5));
		GiantSpiderGameTest.TurnMeter[] meter = new GiantSpiderGameTest.TurnMeter[1];
		GiantSpiderGameTest.TurnMeter[] giantMeter = new GiantSpiderGameTest.TurnMeter[1];
		GiantSpider[] giant = new GiantSpider[1];
		helper.onEachTick(() -> {
			if (meter[0] != null) {
				meter[0].tick();
			}
		});
		helper.startSequence()
				.thenExecute(() -> {
					giant[0] = GiantSpiderGameTest.giantAtItsWeb(helper, start);
					meter[0] = giantMeter[0] = new GiantSpiderGameTest.TurnMeter(helper, giant[0]);
				})
				.thenIdle(TURNING_TICKS)
				.thenExecute(() -> {
					SpunWeb home = giant[0].restWeb();
					AABB span = home.span();
					int radius = (int) Math.round(Math.max(span.getXsize(), span.getZsize()) * 0.5 + SpiderTuning.WEB_HOME_MARGIN);
					BlockPos hub = BlockPos.containing(home.getX(), start.y, home.getZ());
					SpiderTerritories.release(level, giant[0].getUUID());
					level.getEntitiesOfClass(SpunWeb.class, giant[0].getBoundingBox().inflate(40.0)).forEach(SpunWeb::discard);
					giant[0].discard();
					Spider spider = EntityTypes.SPIDER.create(level, EntitySpawnReason.COMMAND);
					spider.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);
					spider.setPersistenceRequired();
					spider.setHomeTo(hub, radius);
					level.addFreshEntity(spider);
					meter[0] = new GiantSpiderGameTest.TurnMeter(helper, spider);
				})
				.thenIdle(TURNING_TICKS)
				.thenExecute(() -> {
					double ours = giantMeter[0].walkingPerBlock();
					double vanilla = meter[0].walkingPerBlock();
					Report report = Report.named("giant-turning").line("A giant spider roams round its home web (a low web between a short spruce and a tall one,"
							+ " its territory full), then a vanilla spider from the same spot, its home the ground under that web, the same radius; " + TURNING_TICKS / 20
							+ " s each, night, a creative player 24 blocks up. Body turning summed tick by tick, over blocks moved sideways; walking leaves out"
							+ " turns standing still (vanilla's idle look-around); a flip is a turn of over 45 degrees in one tick.").blank();
					report.table(List.of("Spider", "Moved (blocks)", "Turned (degrees)", "Turned standing still", "Flips", "Degrees per block", "Degrees per block walking (vanilla spider)",
							"Where it flipped most (test coords)"),
							List.of(row("giant spider, round its home web", giantMeter[0], ours, vanilla), row("vanilla spider, same spot and area", meter[0], vanilla, vanilla)));
					if (ours > 2.0 * vanilla) {
						report.flag("walking, the giant turns " + Report.num(ours / vanilla) + "x as much per block as a vanilla spider");
					}
					report.write();
				})
				.thenSucceed();
	}

	/**
	 * A giant spider snatches a pig, hauls it up a trunk and cocoons it, waits, comes down and prowls; a survival player
	 * in the dark draws it into a fight and hits it, then goes creative, and the giant walks back, climbs up and feeds.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:spiders_night", structure = SpiderGameTest.ROOM, maxTicks = 2000)
	public void giantCocoon(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int y = 1; y <= 12; y++) {
			helper.setBlock(new BlockPos(7, y, 4), net.minecraft.world.level.block.Blocks.SPRUCE_LOG);
		}
		GiantSpiderGameTest.fillGapUnder(helper, 9, 9);
		GiantSpider giant = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.COMMAND);
		Vec3 g = helper.absoluteVec(new Vec3(4.5, 1.0, 2.5));
		giant.snapTo(g.x, g.y, g.z, 0.0F, 0.0F);
		giant.setPersistenceRequired();
		level.addFreshEntity(giant);
		net.minecraft.world.entity.animal.pig.Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		Vec3 p = helper.absoluteVec(new Vec3(4.5, 1.0, 3.5));
		pig.snapTo(p.x, p.y, p.z, 0.0F, 0.0F);
		level.addFreshEntity(pig);
		ServerPlayer player = CampMindsGameTest.player(helper, new Vec3(1.5, 1.0, 7.5));
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 90, 2, false, false));
		MobTrace trace = MobTrace.start(helper, "giant-cocoon-trace", "A giant spider by a lone spruce snatches a pig; a survival player stands in the"
				+ " nest room (open sides), in the dark. Prowling, the giant sees the player and fights; the player hits it, then goes creative. Night; every 20 ticks.", giant, player, 20);
		trace.at(1, "giant snatches the pig", () -> giant.snatch(level, pig))
				.at(300, "player hits it", () -> giant.hurtServer(level, level.damageSources().playerAttack(player), 1.0F))
				.at(340, "player goes creative", () -> player.setGameMode(GameType.CREATIVE));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getTick() > 340 && giant.task() == GiantSpider.Task.FEED, "feeds: " + MobTrace.minds(giant)))
				.thenIdle(40)
				.thenExecute(trace::write)
				.thenSucceed();
	}

	private static List<String> row(String name, GiantSpiderGameTest.TurnMeter m, double ours, double vanilla) {
		return List.of(name, Report.num(m.moved), Report.num(m.turned), Report.num(m.turnedStill), Integer.toString(m.flips), Report.num(m.perBlock()),
				Report.vs(ours, vanilla), m.flipSpots(3));
	}

	/** A camp zombie lured past its leash stares, walks home, is hit and fights back, then walks home once the player is no foe. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 1500)
	public void walkingHome(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Zombie zombie = CampMindsGameTest.campZombie(helper, CampMindsGameTest.LURED, CampMindsGameTest.HOME);
		ServerPlayer player = CampMindsGameTest.player(helper, new Vec3(16.5, 8.0, 42.5));
		MobTrace trace = MobTrace.start(helper, "walking-home-trace", "A camp zombie 37 blocks from its home (radius 4, leash 32), a survival"
				+ " player beside it. It stares at the player, walks home; the player hits it on the way, then goes creative. Camp field, night; every 40 ticks.", zombie, player, 40);
		trace.at(120, "player hits it", () -> zombie.hurtServer(level, level.damageSources().playerAttack(player), 1.0F))
				.at(260, "player goes creative", () -> player.setGameMode(GameType.CREATIVE));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getTick() > 260 && CampMindsGameTest.state(zombie) == CampMemberMind.State.HOME,
						"back home: " + MobTrace.minds(zombie)))
				.thenIdle(30)
				.thenExecute(trace::write)
				.thenSucceed();
	}

	/** A dungeon leader and a player it can see down a corridor: past its leash, within it, then past it again. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep", structure = CampDungeonGameTest.DEEP, skyAccess = true, maxTicks = 480)
	public void leaderLeash(GameTestHelper helper) {
		CampDungeonGameTest.LeashScene scene = CampDungeonGameTest.leashScene(helper);
		scene.playerAt(14);
		MobTrace trace = MobTrace.start(helper, "leader-leash-trace", "A large zombie camp's leader at the mouth of a straight corridor out of its hall"
				+ " (chase leash 10 blocks past the hall); a survival player in the corridor, in its sight. Every 10 ticks.", scene.leader(), scene.player(), 10);
		trace.at(1, "player stands 14 blocks past the hall", () -> {
		}).at(150, "player steps to 4 blocks past the hall", () -> scene.playerAt(4))
				.at(250, "player steps back to 14 blocks past the hall", () -> scene.playerAt(14));
		helper.runAtTickTime(460, () -> {
			trace.write();
			scene.end(helper);
			helper.succeed();
		});
	}

	/** A watcher in the open (no cover, mobGriefing off) with a player walking at it drawing a bow: steps back, holds, steps back; no zig-zag. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_open_trace", structure = CreeperMindsGameTest.WIDE, maxTicks = 400)
	public void creeperInTheOpen(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		net.minecraft.world.entity.monster.Creeper creeper = CreeperMindsGameTest.openGroundScene(helper, player, 250);
		MobTrace trace = MobTrace.start(helper, "creeper-open-trace", "A watcher creeper on a 32 x 48 grass field with no cover (mobGriefing off, night). A player 8 blocks"
				+ " off, facing away, walks backwards at it drawing a bow (0.043 blocks a tick, 0.86 a second: too slow to make it run) for 250 ticks. Every 10 ticks.", creeper, player[0], 10);
		helper.startSequence()
				.thenIdle(320)
				.thenExecute(trace::write)
				.thenExecute(creeper::discard)
				.thenSucceed();
	}

	/** A builder carrying the block for a spot walled off in glass: it gives the spot up, sets its block down and moves on. */
	@GameTest(environment = "bubbas_reworked_mobs-test:enderman_walled_trace", structure = EndermanGameTest.FIELD, maxTicks = 300)
	public void endermanWalledOff(GameTestHelper helper) {
		EndermanMindsGameTest.walledOff(helper, enderman -> traceWalledOff(helper, enderman));
	}

	private static void traceWalledOff(GameTestHelper helper, Enderman enderman) {
		MobTrace trace = MobTrace.start(helper, "enderman-walled-off", "A caretaker carrying the purpur pillar for a cairn spot two above its base, with"
				+ " glass filling every open cell within 6 of the spot; it starts about 10 blocks off (test x 3.5, z 3.5). Night; every 20 ticks.", enderman, null, 20);
		helper.runAfterDelay(240, () -> {
			trace.write();
			helper.succeed();
		});
	}

	/** Normal-overworld camp density and median nearest distance per kind (seed 20261116, 4 x 4 km round origin). */
	@GameTest(maxTicks = 40)
	public void campDensity(GameTestHelper helper) {
		long seed = 20261116L;
		ServerLevel level = helper.getLevel();
		OverworldGen gen = normalOverworld(level, seed);
		java.util.Map<io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind, java.util.List<io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece>> byKind = new java.util.EnumMap<>(
				io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind.class);
		int half = 2048;
		int cells = surveyCamps(level, gen, half, byKind);
		double area = (2.0 * half / 1000.0) * (2.0 * half / 1000.0);
		int total = byKind.values().stream().mapToInt(List::size).sum();
		Report report = Report.named("camp-density")
				.line("Monster camp density on a normal overworld (seed " + seed + ", " + cells + " placement cells over " + Report.num(area)
						+ " km^2 round origin; vanilla villages ~1-2/km^2, pillager outposts ~0.3-0.6/km^2).")
				.blank();
		java.util.List<List<String>> rows = new java.util.ArrayList<>();
		rows.add(List.of("All camps", Integer.toString(total), Report.num(total / area), medianNearest(byKind.values().stream().flatMap(List::stream).toList())));
		for (io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind kind : io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind.values()) {
			if (kind.nether()) {
				continue;
			}
			var camps = byKind.getOrDefault(kind, List.of());
			rows.add(List.of(kind.id(), Integer.toString(camps.size()), Report.num(camps.size() / area), medianNearest(camps)));
		}
		report.table(List.of("Kind", "Count", "Per km^2", "Median nearest (blocks)"), rows);
		if (total == 0) {
			report.flag("zero camps generated in " + Report.num(area) + " km^2");
		}
		report.write();
		helper.succeed();
	}

	/** Share of camp-biome and dry land within patrol territory of a natural camp (seed 20261116). */
	@GameTest(maxTicks = 40)
	public void patrolCoverage(GameTestHelper helper) {
		long seed = 20261116L;
		ServerLevel level = helper.getLevel();
		OverworldGen gen = normalOverworld(level, seed);
		java.util.Map<io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind, java.util.List<io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece>> byKind = new java.util.EnumMap<>(
				io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind.class);
		surveyCamps(level, gen, 2048, byKind);
		var camps = byKind.values().stream().flatMap(List::stream).toList();
		var campBiomes = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME,
				io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.id("has_structure/monster_camp"));
		int[] radii = { io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning.PATROL_TERRITORY, 256, 384, 448 };
		int[] campLandIn = new int[radii.length];
		int[] landIn = new int[radii.length];
		int campLand = 0;
		int land = 0;
		var biomes = gen.generator().getBiomeSource().createUncachedResolver(gen.randomState());
		for (int x = -1536; x <= 1536; x += 64) {
			for (int z = -1536; z <= 1536; z += 64) {
				int y = gen.generator().getFirstOccupiedHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, level, gen.randomState());
				var biome = biomes.getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x), net.minecraft.core.QuartPos.fromBlock(y),
						net.minecraft.core.QuartPos.fromBlock(z));
				boolean isCamp = biome.is(campBiomes);
				boolean isDry = !biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) && !biome.is(net.minecraft.tags.BiomeTags.IS_RIVER)
						&& !biome.is(net.minecraft.tags.BiomeTags.IS_BEACH);
				if (!isCamp && !isDry) {
					continue;
				}
				double best2 = Double.MAX_VALUE;
				for (var camp : camps) {
					double dx = camp.centre().getX() - x;
					double dz = camp.centre().getZ() - z;
					best2 = Math.min(best2, dx * dx + dz * dz);
				}
				if (isCamp) {
					campLand++;
				}
				if (isDry) {
					land++;
				}
				for (int i = 0; i < radii.length; i++) {
					if (best2 <= (double) radii[i] * radii[i]) {
						if (isCamp) {
							campLandIn[i]++;
						}
						if (isDry) {
							landIn[i]++;
						}
					}
				}
			}
		}
		Report report = Report.named("patrol-coverage")
				.line("Patrol territory coverage on a normal overworld (seed " + seed + ", 64-block grid within 1536 of origin; "
						+ camps.size() + " camps within 2048 blocks, " + campLand + " camp-biome points, " + land + " dry-land points).")
				.blank();
		java.util.List<List<String>> rows = new java.util.ArrayList<>();
		for (int i = 0; i < radii.length; i++) {
			String label = radii[i] + (radii[i] == io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning.PATROL_TERRITORY ? " (current)" : "");
			rows.add(List.of(label, Report.num(100.0 * campLandIn[i] / Math.max(1, campLand)) + " %",
					Report.num(100.0 * landIn[i] / Math.max(1, land)) + " %"));
		}
		report.table(List.of("Radius (blocks)", "Camp-biome land covered", "All dry land covered"), rows);
		report.write();
		helper.succeed();
	}

	/** Normal-overworld trader post density (seed 20261116, 3 x 3 km round origin). */
	@GameTest(maxTicks = 40)
	public void traderPosts(GameTestHelper helper) {
		long seed = 20261116L;
		ServerLevel level = helper.getLevel();
		OverworldGen gen = normalOverworld(level, seed);
		var registries = level.registryAccess();
		var structure = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
				.getOrThrow(io.github.bubba8587.bubbas_reworked_mobs.traderpost.TraderPosts.KEY);
		var set = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
				.getValueOrThrow(io.github.bubba8587.bubbas_reworked_mobs.traderpost.TraderPosts.SET);
		var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
		var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME,
				io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.id("has_structure/trader_post"));
		int cells = 1500 / (placement.spacing() * 16) + 1;
		int posts = 0;
		int inBiome = 0;
		var biomes = gen.generator().getBiomeSource().createUncachedResolver(gen.randomState());
		var climate = gen.randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
		for (int gx = -cells; gx < cells; gx++) {
			for (int gz = -cells; gz < cells; gz++) {
				var chunk = placement.getPotentialStructureChunk(seed, gx * placement.spacing(), gz * placement.spacing());
				var start = structure.value().generate(structure, net.minecraft.world.level.Level.OVERWORLD, registries, gen.generator(),
						gen.generator().getBiomeSource(), climate, gen.randomState(), level.getServer().getStructureTemplateManager(),
						seed, chunk, level, structure.value().biomes()::contains);
				if (start != null) {
					posts++;
				}
				if (biomes.getNoiseBiome(chunk.getMiddleBlockX() >> 2, 72 >> 2, chunk.getMiddleBlockZ() >> 2).is(tag)) {
					inBiome++;
				}
			}
		}
		double side = cells * 2.0 * placement.spacing() * 16 / 1000.0;
		double area = side * side;
		Report report = Report.named("trader-posts")
				.line("Trader post density on a normal overworld (seed " + seed + ", " + Report.num(side) + " x " + Report.num(side) + " km round origin).")
				.blank();
		report.table(List.of("Metric", "Value"), List.of(
				List.of("Cells checked", Integer.toString(4 * cells * cells)),
				List.of("Candidates in post biomes", Integer.toString(inBiome)),
				List.of("Posts generated", Integer.toString(posts)),
				List.of("Posts per km^2", Report.num(posts / area)),
				List.of("Acceptance in post biomes", Report.num(100.0 * posts / Math.max(1, inBiome)) + " %")));
		if (posts == 0) {
			report.flag("zero trader posts generated");
		}
		report.write();
		helper.succeed();
	}

	/** Block light at key spots inside a freshly built Ancient Fabricator (ancient cities are dark, 0-7). */
	@GameTest(maxTicks = 300)
	public void fabricatorLight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MobFactoryGameTest.run(helper, io.github.bubba8587.bubbas_reworked_mobs.factory.FactoryDesign.Mob.ZOMBIE, (site, t) -> {
			if (t < 40) {
				return;
			}
			io.github.bubba8587.shared.test.SettledLight.now(helper, new net.minecraft.world.phys.AABB(site.pad()).inflate(40.0));
			var d = site.design();
			int[][] spots = { { 0, 0, 3 }, { 0, 0, 0 }, { -7, 0, -8 }, { 7, 0, 7 }, { 0, 0, 8 }, { 0, 8, -9 }, { -6, 1, -1 },
					{ 16, 6, -1 }, { 12, 6, 0 }, { 0, 7, 3 }, { -15, -4, 6 }, { 15, -4, 12 }, { 0, 2, 20 }, { -16, -4, 0 }, { 0, 0, 14 } };
			String[] names = { "pad middle", "deck centre", "deck back-left", "deck front-right", "deck front edge", "face wall middle",
					"beside the floor beacon", "office", "window ledge", "under the dripper tip", "cavern floor west", "cavern floor east", "tunnel",
					"west terrace", "causeway" };
			Report report = Report.named("fabricator-light")
					.line("Block light in a freshly built zombie Ancient Fabricator (40 ticks after prepare, light settled; ancient city deck target: dark, <= 7 in the outer cavern, face wall, office and tunnel).")
					.blank();
			java.util.List<List<String>> rows = new java.util.ArrayList<>();
			for (int k = 0; k < spots.length; k++) {
				BlockPos p = site.world(new BlockPos(spots[k][0], spots[k][1], spots[k][2]));
				int light = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p);
				rows.add(List.of(names[k], Integer.toString(light)));
				boolean intentionallyLit = k == 0 || k == 1 || k == 4 || k == 6 || k == 9;
				if (!intentionallyLit && light > 7) {
					report.flag(names[k] + " has block light " + light + " (> 7)");
				}
			}
			int intakeLight = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, site.world(d.intakeFloor()).above());
			rows.add(List.of("intake chamber", Integer.toString(intakeLight)));
			report.table(List.of("Spot", "Block light"), rows);
			report.write();
			MobFactoryGameTest.done(helper, site);
		});
	}

	/** Cairn build pace from live EndermanTuning constants (replaces slow cairnsim runs for tuning). */
	@GameTest(maxTicks = 40)
	public void cairnPace(GameTestHelper helper) {
		int checksPerNight = 11000 / io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.SPAWN_INTERVAL;
		double cEmpty = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.SPAWN_CHANCE_EMPTY;
		double cAlmost = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.SPAWN_CHANCE_ALMOST;
		double curve = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.SPAWN_CURVE;
		double snowball = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.SNOWBALL_PER_ENDERMAN;
		int capEmpty = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.CAP_EMPTY;
		int capAlmost = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.CAP_ALMOST;
		double bEmpty = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.BUILDER_SHARE_EMPTY;
		double bAlmost = io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanTuning.BUILDER_SHARE_ALMOST;
		Report report = Report.named("cairn-pace")
				.line("Cairn build pace from live EndermanTuning (" + checksPerNight + " spawn checks/night, 400 Monte Carlo runs per spire size).")
				.blank();
		java.util.List<List<String>> curveRows = new java.util.ArrayList<>();
		for (double g : new double[] { 0, 0.2, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 0.97 }) {
			double ch = cEmpty + (cAlmost - cEmpty) * Math.pow(g, curve);
			int cap = capEmpty + (int) Math.round((capAlmost - capEmpty) * g * g);
			double bld = bEmpty + (bAlmost - bEmpty) * g;
			curveRows.add(List.of(Report.num(g * 100) + " %", Report.num(ch * 100) + " %", Integer.toString(cap), Report.num(bld * 100) + " %"));
		}
		report.table(List.of("Spire grown", "Chance / check", "Cap", "Builder share"), curveRows);
		java.util.List<List<String>> paceRows = new java.util.ArrayList<>();
		for (int spire : new int[] { 30, 45, 60 }) {
			java.util.Random rng = new java.util.Random(4L);
			int[] nights = new int[400];
			for (int run = 0; run < nights.length; run++) {
				int built = 0;
				int n = 0;
				while (built < spire && n < 300) {
					int present = 0;
					int carrying = 0;
					for (int step = 0; step < checksPerNight && built < spire; step++) {
						double g = (double) built / spire;
						double ch = cEmpty + (cAlmost - cEmpty) * Math.pow(g, curve);
						int cap = capEmpty + (int) Math.round((capAlmost - capEmpty) * g * g);
						double bld = bEmpty + (bAlmost - bEmpty) * g;
						if (present < cap && rng.nextDouble() < Math.min(1.0, ch * (1.0 + snowball * present))) {
							present++;
							if (rng.nextDouble() < bld) {
								carrying++;
							}
						}
						if (carrying > 0 && rng.nextDouble() < 0.2) {
							carrying--;
							built++;
						}
					}
					n++;
				}
				nights[run] = n;
			}
			java.util.Arrays.sort(nights);
			paceRows.add(List.of(spire + " blocks", Integer.toString(nights[200]), nights[40] + "-" + nights[360]));
		}
		report.table(List.of("Spire size", "Median nights", "10-90 % nights"), paceRows);
		report.write();
		helper.succeed();
	}

	private record OverworldGen(net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator generator,
			net.minecraft.world.level.levelgen.RandomState randomState, long seed) {
	}

	private static OverworldGen normalOverworld(ServerLevel level, long seed) {
		var registries = level.registryAccess();
		var preset = registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
				.getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL);
		var stem = preset.value().overworld().orElseThrow();
		var gen = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator) stem.generator();
		var randomState = net.minecraft.world.level.levelgen.RandomState.createForGenerator(
				registries.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE), seed, gen, level);
		return new OverworldGen(gen, randomState, seed);
	}

	private static int surveyCamps(ServerLevel level, OverworldGen gen, int half,
			java.util.Map<io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind, java.util.List<io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece>> byKind) {
		var registries = level.registryAccess();
		var structure = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
				.getOrThrow(io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.CAMP_KEY);
		var set = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
				.getValueOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE_SET,
						io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.id("monster_camps")));
		var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
		var climate = gen.randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
		int cell = placement.spacing() * 16;
		int cells = 0;
		for (int gx = Math.floorDiv(-half, cell); gx <= Math.floorDiv(half, cell); gx++) {
			for (int gz = Math.floorDiv(-half, cell); gz <= Math.floorDiv(half, cell); gz++) {
				var chunk = placement.getPotentialStructureChunk(gen.seed(), gx * placement.spacing(), gz * placement.spacing());
				cells++;
				var start = structure.value().generate(structure, net.minecraft.world.level.Level.OVERWORLD, registries, gen.generator(),
						gen.generator().getBiomeSource(), climate, gen.randomState(), level.getServer().getStructureTemplateManager(),
						gen.seed(), chunk, level, structure.value().biomes()::contains);
				if (start != null && start.getPieces().getFirst() instanceof io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece piece) {
					byKind.computeIfAbsent(piece.kind(), k -> new java.util.ArrayList<>()).add(piece);
				}
			}
		}
		return cells;
	}

	private static String medianNearest(List<io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece> camps) {
		if (camps.isEmpty()) {
			return "none";
		}
		java.util.List<Double> nearest = new java.util.ArrayList<>();
		for (int px = -1536; px <= 1536; px += 256) {
			for (int pz = -1536; pz <= 1536; pz += 256) {
				double best = Double.MAX_VALUE;
				for (var p : camps) {
					BlockPos c = p.centre();
					best = Math.min(best, Math.hypot(c.getX() - px, c.getZ() - pz));
				}
				nearest.add(best);
			}
		}
		nearest.sort(Double::compare);
		return Long.toString(Math.round(nearest.get(nearest.size() / 2)));
	}
}
