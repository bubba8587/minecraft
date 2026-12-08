// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorSite;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorSites;
import io.github.bubba8587.bubbas_reworked_mobs.factory.Fabricators;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FactoryDesign;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Ancient Fabricators at work (specs/mob-factory/README.md). Each test puts up a whole Fabricator far out from the test grid
 * (its own spot, chunks force-loaded), waits until its chunks tick entities, then runs it without a player
 * ({@code Fabricators.force}) and sends what the teleporter fires to a stone ledge 30 above the pad
 * ({@code Fabricators.overrideDestination}; the superflat test world has no surface above it). It stands in the open
 * there, so the tests use mobs that don't burn in daylight. Milestone suite; the core suite runs the teleporter test.
 * <p>
 * Isolation (the flaky Fabricator tests, BACKLOG.md): every site gets its own absolute spot {@link #SPACING} blocks
 * from the next, whatever the test's place on the grid (sites placed relative to the grid could land almost on top of
 * each other, so one test's Warden counted in another's box and un-forcing one test's chunks dropped a neighbour's).
 * Forced chunks are counted per chunk, and the site, its chunks, its entities and its players are cleaned up when the
 * test is done, pass or fail ({@link TestCleanup}).
 */
public class MobFactoryGameTest {
	private static final AtomicInteger NEXT = new AtomicInteger();
	/**
	 * Where the first test site goes (absolute, far from the test grid), and the gap to the next: well over a site's box
	 * plus its Warden search (16) and its forced chunks (3 chunks either side).
	 */
	private static final int ORIGIN_X = 30000;
	private static final int ORIGIN_Z = 30000;
	private static final int SPACING = 256;
	/** Running sites per forced chunk. */
	private static final java.util.Map<Long, Integer> FORCED = new java.util.HashMap<>();
	/** The chunks this class forced itself (not ones the test runner had forced already). */
	private static final java.util.Set<Long> OURS = new java.util.HashSet<>();
	/** A full count: 8 lamps x 40 ticks, then the 20-tick lift. */
	static final int COUNT = 8 * 40 + 20;
	/** Ticks allowed for the forced chunks to start ticking entities. */
	static final int SETTLE = 100;
	/** Ticks allowed for the first mob to drop onto the deck once a site runs. */
	static final int DROP_WAIT = 150;

	/** A running test Fabricator: {@code tick} is called every tick once it runs, with the ticks since it started. */
	interface Body {
		void tick(FabricatorSite site, int t);
	}

	static void run(GameTestHelper helper, FactoryDesign.Mob mob, Body body) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = new BlockPos(ORIGIN_X + NEXT.getAndIncrement() * SPACING, 40, ORIGIN_Z);
		chunks(level, origin, true);
		FabricatorSite site = FabricatorSites.addSite(level, new FabricatorSite(origin, Rotation.NONE, 4242L, mob, null));
		TestCleanup.whenDone(helper, () -> cleanUp(level, site));
		site.design().place(level, origin, Rotation.NONE);
		Fabricators.overrideDestination(site, (l, s) -> {
			BlockPos to = s.pad().above(30);
			l.setBlock(to.below(), Blocks.STONE.defaultBlockState(), 2);
			return to;
		});
		int[] started = { -1 };
		int[] t = { 0 };
		helper.onEachTick(() -> {
			if (started[0] < 0) {
				if (level.isPositionEntityTicking(site.pad()) && level.isPositionEntityTicking(site.wardenSpot())
						&& level.isPositionEntityTicking(site.pad().above(30))) {
					started[0] = 0;
					Fabricators.prepare(level, site);
					Fabricators.force(level, site, true);
				}
				return;
			}
			body.tick(site, t[0]++);
		});
	}

	/** The test passed. The site itself is cleaned up by the hook {@link #run} registered, which runs on a failure too. */
	static void done(GameTestHelper helper, FabricatorSite site) {
		helper.succeed();
	}

	/** Stops the site and takes it away: its entities, the test players near it, its forced chunks. */
	private static void cleanUp(ServerLevel level, FabricatorSite site) {
		Fabricators.force(level, site, false);
		FabricatorSites.removeSite(level, site);
		AABB area = AABB.of(site.box()).inflate(40);
		for (ServerPlayer p : level.getServer().getPlayerList().getPlayers().stream()
				.filter(p -> p.getGameProfile().name().startsWith("test-") && area.contains(p.position())).toList()) {
			level.getServer().getPlayerList().remove(p);
		}
		for (Entity e : level.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof ServerPlayer))) {
			e.discard();
		}
		chunks(level, site.origin(), false);
	}

	/** Forces (or releases) the 7 x 7 chunks round {@code origin}; a chunk is released only once no running site uses it. */
	private static void chunks(ServerLevel level, BlockPos origin, boolean on) {
		int cx = origin.getX() >> 4;
		int cz = origin.getZ() >> 4;
		synchronized (FORCED) {
			for (int x = cx - 3; x <= cx + 3; x++) {
				for (int z = cz - 3; z <= cz + 3; z++) {
					long key = net.minecraft.world.level.ChunkPos.pack(x, z);
					int users = FORCED.merge(key, on ? 1 : -1, Integer::sum);
					if (on && users == 1) {
						if (level.setChunkForced(x, z, true)) {
							OURS.add(key);
						}
					} else if (!on && users <= 0) {
						FORCED.remove(key);
						if (OURS.remove(key)) { // never unforce a chunk the test runner forced for another test's area
							level.setChunkForced(x, z, false);
						}
					}
				}
			}
		}
	}

	static String state(ServerLevel level, FabricatorSite site) {
		Fabricators.Running r = Fabricators.running(level, site);
		return "running " + (r == null ? "no" : "step " + r.step()) + ", mobs in box " + level.getEntitiesOfClass(Mob.class, AABB.of(site.box())).size()
				+ ", game time " + level.getGameTime() + ", entity ticking " + level.isPositionEntityTicking(site.pad());
	}

	static List<Mob> deactivated(ServerLevel level, FabricatorSite site) {
		return level.getEntitiesOfClass(Mob.class, site.deckArea(), FabricatorMobs::isDeactivated);
	}

	/**
	 * The dripper drops a deactivated mob onto the pad (limp, looking down, unhurt by the fall, silent, no target); the
	 * lamps count up, it is lifted (Levitation), then sent up to its destination, where it wakes as a reworked mob (a
	 * watcher creeper, not a vanilla one).
	 */
	// core: ReworkedMobsCoreGameTest
	public void teleporterSendsItUpAndItWakesReworked(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		boolean[] seen = new boolean[4]; // lamps counted, lifted, arrived, landed limp on the pad
		run(helper, FactoryDesign.Mob.CREEPER, (site, t) -> {
			if (!seen[3]) {
				for (Mob mob : deactivated(level, site)) {
					if (mob.onGround() && site.padArea().contains(mob.position())) {
						helper.assertTrue(mob.getXRot() > 45.0F, "a deactivated mob looks down, pitch " + mob.getXRot());
						helper.assertTrue(mob.getHealth() == mob.getMaxHealth(), "the drop doesn't hurt it");
						helper.assertTrue(mob.isSilent(), "deactivated mobs are silent");
						helper.assertTrue(mob.getTarget() == null, "and target nothing");
						seen[3] = true;
					}
				}
			}
			Fabricators.Running running = Fabricators.running(level, site);
			if (running != null && running.step() >= 4) {
				long lit = site.timerLamps().stream().filter(p -> level.getBlockState(p).getValue(RedstoneLampBlock.LIT)).count();
				seen[0] |= lit == running.step();
			}
			for (Creeper c : level.getEntitiesOfClass(Creeper.class, site.padArea(), FabricatorMobs::isDeactivated)) {
				seen[1] |= c.hasEffect(MobEffects.LEVITATION);
			}
			BlockPos to = site.pad().above(30);
			for (Creeper c : level.getEntitiesOfClass(Creeper.class, new AABB(to).inflate(2))) {
				FabricatorMobs.State state = c.getAttached(FabricatorMobs.DEACTIVATED);
				if (state != null && state.stage() == FabricatorMobs.ARRIVED) {
					seen[2] = true;
				} else if (state == null && seen[2]) {
					helper.assertTrue(seen[0], "the timer lamps lit one by one with the count");
					helper.assertTrue(seen[1], "the mob on the pad was lifted before it fired");
					helper.assertTrue(seen[3], "it landed limp on the pad first");
					helper.assertFalse(((CreeperAccess) c).brm$isVanilla(), "it wakes as a reworked (watcher) creeper");
					helper.assertFalse(c.isSilent(), "awake, it makes sounds again");
					done(helper, site);
					return;
				}
			}
		});
	}

	/** Redstone into the pad's lodestone stops the teleporter: the lamps stay dark and the mobs stay on the deck. */
	@GameTest(maxTicks = SETTLE + COUNT + 100)
	public void redstoneStopsTheTeleporter(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			if (t == 0) {
				level.setBlock(site.control().below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
			}
			Fabricators.Running running = Fabricators.running(level, site);
			helper.assertTrue(running == null || running.step() == 0, "stopped: the count never starts");
			for (BlockPos lamp : site.timerLamps()) {
				helper.assertFalse(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "stopped: the lamps stay dark");
			}
			if (t == COUNT + 60) {
				helper.assertTrue(!deactivated(level, site).isEmpty(), "the dropped mob is still on the deck, deactivated");
				helper.assertTrue(level.getEntitiesOfClass(Mob.class, new AABB(site.pad().above(30)).inflate(3)).isEmpty(), "nothing was sent up");
				done(helper, site);
			}
		});
	}

	/**
	 * Breaking the hidden spawner stops it for good: once a mob has dropped onto the deck the spawner is broken; the
	 * mob on the deck wakes there and no more drop.
	 */
	@GameTest(maxTicks = SETTLE + DROP_WAIT + 30 + COUNT + 40)
	public void breakingTheHiddenSpawnerStopsItForGood(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int[] broke = { -1 };
		run(helper, FactoryDesign.Mob.ENDERMAN, (site, t) -> {
			if (broke[0] < 0) {
				if (deactivated(level, site).isEmpty()) {
					helper.assertTrue(t < DROP_WAIT, "no mob dropped within " + DROP_WAIT + " ticks; " + state(level, site));
					return;
				}
				helper.assertTrue(level.getBlockState(site.spawner()).is(Blocks.SPAWNER), "the hidden spawner is where the design says");
				level.destroyBlock(site.spawner(), false);
				broke[0] = t;
			} else if (t == broke[0] + 30) {
				helper.assertTrue(FabricatorSites.has(level, site, FabricatorSites.BROKEN), "the Fabricator knows it's broken");
				helper.assertTrue(deactivated(level, site).isEmpty(), "the mob on the deck woke up");
			} else if (t == broke[0] + 30 + COUNT) {
				helper.assertTrue(deactivated(level, site).isEmpty(), "nothing more dropped (a new drop would lie deactivated on the deck)");
				done(helper, site);
			}
		});
	}

	/** The Warden stands passive in its office window until a player goes for the machine; then it's angry at them. */
	@GameTest(maxTicks = SETTLE + 120)
	public void wardenWakesWhenItHearsAPlayerAtTheMachine(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer[] player = new ServerPlayer[1];
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			List<Warden> wardens = Fabricators.wardens(level, site);
			if (t == 1) {
				helper.assertTrue(wardens.size() == 1, "one Warden per Fabricator, found " + wardens.size());
				Warden warden = wardens.getFirst();
				helper.assertTrue(warden.isNoAi() && Boolean.TRUE.equals(warden.getAttached(Fabricators.WARDEN)), "it starts passive");
				helper.assertTrue(warden.isPersistenceRequired(), "it never despawns");
				player[0] = TestPlayers.survival(helper);
				BlockPos near = site.floorBeacon().east(2);
				player[0].snapTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
			} else if (t == 50) {
				Warden warden = wardens.getFirst();
				helper.assertFalse(warden.isNoAi(), "it heard the player at the beacon and woke; " + state(level, site) + " player at " + player[0].blockPosition() + " in level " + level.players().contains(player[0]));
				helper.assertTrue(warden.getAngerManagement().getActiveAnger(player[0]) >= 80, "angry at them");
				helper.getLevel().getServer().getPlayerList().remove(player[0]);
				done(helper, site);
			}
		});
	}

	/**
	 * The passive Warden, set facing away from the pad, turns to watch it through vanilla's look control: never more than
	 * its head speed (10 degrees) a tick, and within 2 s of being re-aimed it faces what it watches, its body following.
	 */
	@GameTest(maxTicks = SETTLE + 140)
	public void passiveWardenTurnsGraduallyToWatchThePad(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		float[] last = new float[1];
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			List<Warden> wardens = Fabricators.wardens(level, site);
			if (wardens.isEmpty()) {
				helper.assertTrue(t < 40, "no Warden spawned");
				return;
			}
			Warden warden = wardens.getFirst();
			Fabricators.Running running = Fabricators.running(level, site);
			if (last[0] == 0.0F && running != null && running.watchAt() != null) {
				float away = yawTo(warden, running.watchAt()) + 180.0F;
				warden.setYRot(away);
				warden.setYHeadRot(away);
				warden.setYBodyRot(away);
				last[0] = away + 0.001F;
				return;
			}
			if (last[0] == 0.0F) {
				return;
			}
			float step = Math.abs(net.minecraft.util.Mth.wrapDegrees(warden.getYHeadRot() - last[0]));
			helper.assertTrue(step <= 10.01F, "head turned " + step + " degrees in one tick (snapped)");
			last[0] = warden.getYHeadRot();
			if (t >= 100) {
				float want = yawTo(warden, running.watchAt());
				float head = Math.abs(net.minecraft.util.Mth.wrapDegrees(warden.getYHeadRot() - want));
				float body = Math.abs(net.minecraft.util.Mth.wrapDegrees(warden.yBodyRot - want));
				helper.assertTrue(head < 20.0F && body < 30.0F, "facing what it watches: head off by " + head + ", body by " + body);
				done(helper, site);
			}
		});
	}

	private static float yawTo(Entity from, net.minecraft.world.phys.Vec3 at) {
		return (float) (Math.atan2(at.z - from.getZ(), at.x - from.getX()) * 180.0 / Math.PI) - 90.0F;
	}

	/**
	 * Built over a chunk that hasn't ticked yet (worldgen's sculk sensor still a pending tag under the pad): no pending
	 * block entity is left for vanilla to promote onto the new blocks later (its "DUMMY block entity" warning).
	 */
	@GameTest(maxTicks = 40)
	public void placingLeavesNoPendingBlockEntities(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = new BlockPos(ORIGIN_X + NEXT.getAndIncrement() * SPACING, 40, ORIGIN_Z);
		chunks(level, origin, true);
		FabricatorSite site = FabricatorSites.addSite(level, new FabricatorSite(origin, Rotation.NONE, 4242L, FactoryDesign.Mob.SPIDER, null));
		TestCleanup.whenDone(helper, () -> cleanUp(level, site));
		BlockPos pad = site.pad();
		net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pad);
		level.setBlock(pad, Blocks.SCULK_SENSOR.defaultBlockState(), 2);
		chunk.removeBlockEntity(pad);
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putInt("x", pad.getX());
		tag.putInt("y", pad.getY());
		tag.putInt("z", pad.getZ());
		tag.putString("id", "DUMMY");
		chunk.setBlockEntityNbt(tag);
		helper.assertTrue(chunk.getBlockEntitiesPos().size() > chunk.getBlockEntities().size(), "set up: a pending block entity under the pad");
		site.design().place(level, origin, Rotation.NONE);
		helper.assertValueEqual(chunk.getBlockEntitiesPos().size(), chunk.getBlockEntities().size(), "block entities with pending ones left");
		helper.succeed();
	}

	/**
	 * Built chunk by chunk as worldgen builds it (each slice with its own box, in an order that puts later chunks on
	 * both sides of borders): every wall and bar is settled against its neighbours across chunk borders, no sculk vein
	 * hangs on nothing, and every shrieker is can't-summon (specs/mob-factory/worldgen.md "Placement").
	 */
	@GameTest(maxTicks = 40)
	public void builtChunkByChunkItSettlesAcrossBorders(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = new BlockPos(ORIGIN_X + NEXT.getAndIncrement() * SPACING, 40, ORIGIN_Z);
		chunks(level, origin, true);
		FabricatorSite site = FabricatorSites.addSite(level, new FabricatorSite(origin, Rotation.CLOCKWISE_90, 5151L, FactoryDesign.Mob.ZOMBIE, null));
		TestCleanup.whenDone(helper, () -> cleanUp(level, site));
		net.minecraft.world.level.levelgen.structure.BoundingBox box = site.box();
		List<int[]> order = new java.util.ArrayList<>();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				order.add(new int[] { cx, cz });
			}
		}
		order.sort(java.util.Comparator.comparingInt((int[] c) -> (c[0] * 7 + c[1] * 3) & 3)); // a checkerboard-ish order
		for (int[] c : order) {
			var chunk = new net.minecraft.world.level.levelgen.structure.BoundingBox(c[0] << 4, level.getMinY(), c[1] << 4, (c[0] << 4) + 15,
					level.getMaxY(), (c[1] << 4) + 15);
			site.design().placeIn(level, level.getChunkSource().getGenerator(), origin, site.rotation(), chunk, net.minecraft.util.RandomSource.create(c[0] * 31L ^ c[1]));
		}
		List<String> unsettled = new java.util.ArrayList<>();
		List<String> loose = new java.util.ArrayList<>();
		List<String> summoning = new java.util.ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			var state = level.getBlockState(pos);
			if (state.getBlock() instanceof net.minecraft.world.level.block.WallBlock || state.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock) {
				if (net.minecraft.world.level.block.Block.updateFromNeighbourShapes(state, level, pos) != state) {
					unsettled.add(pos.toShortString());
				}
			} else if (state.is(Blocks.SCULK_VEIN)) {
				for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
					if (net.minecraft.world.level.block.MultifaceBlock.hasFace(state, d) && !level.getBlockState(pos.relative(d)).isFaceSturdy(level, pos.relative(d), d.getOpposite())) {
						loose.add(pos.toShortString() + " " + d);
					}
				}
			} else if (state.is(Blocks.SCULK_SHRIEKER) && state.getValue(net.minecraft.world.level.block.SculkShriekerBlock.CAN_SUMMON)) {
				summoning.add(pos.toShortString());
			}
		}
		helper.assertTrue(unsettled.isEmpty(), unsettled.size() + " walls or bars not joined to their neighbours, e.g. " + unsettled.subList(0, Math.min(8, unsettled.size())));
		helper.assertTrue(loose.isEmpty(), loose.size() + " sculk vein faces on nothing, e.g. " + loose.subList(0, Math.min(8, loose.size())));
		helper.assertTrue(summoning.isEmpty(), "shriekers that can summon a Warden: " + summoning);
		helper.succeed();
	}

	/** First run on Peaceful: no Warden yet, and none marked spawned; once the difficulty allows monsters, it comes. */
	@GameTest(environment = "bubbas_reworked_mobs-test:fabricator_peaceful", maxTicks = SETTLE + 80)
	public void wardenWaitsForADifficultyThatAllowsIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			if (t == 1) {
				helper.assertTrue(Fabricators.wardens(level, site).isEmpty(), "a Warden spawned on Peaceful");
				helper.assertFalse(FabricatorSites.has(level, site, FabricatorSites.WARDEN_SPAWNED), "marked spawned on Peaceful");
				level.getServer().setDifficulty(Difficulty.NORMAL, true);
			} else if (t == 45) {
				helper.assertValueEqual(Fabricators.wardens(level, site).size(), 1, "Wardens once the difficulty allows them");
				helper.assertTrue(FabricatorSites.has(level, site, FabricatorSites.WARDEN_SPAWNED), "marked spawned");
				done(helper, site);
			}
		});
	}

	/**
	 * A woken Warden with no one near that would dig away (its dig cooldown run out) digs, then stands passive under its
	 * office window again instead of leaving.
	 */
	@GameTest(maxTicks = SETTLE + 400)
	public void wokenWardenDigsHomeNotAway(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Warden[] warden = new Warden[1];
		boolean[] dug = new boolean[1];
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			if (t == 1) {
				Fabricators.force(level, site, false);
				warden[0] = Fabricators.wardens(level, site).getFirst();
				warden[0].setAttached(Fabricators.WARDEN, false);
				warden[0].setNoAi(false);
				BlockPos out = site.pad().above();
				warden[0].teleportTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5);
				warden[0].getBrain().eraseMemory(MemoryModuleType.DIG_COOLDOWN);
				return;
			}
			if (warden[0] == null) {
				return;
			}
			helper.assertFalse(warden[0].isRemoved(), "it dug away (removed: " + warden[0].getRemovalReason() + ")");
			dug[0] |= warden[0].hasPose(Pose.DIGGING);
			if (dug[0] && warden[0].isNoAi()) {
				helper.assertTrue(Boolean.TRUE.equals(warden[0].getAttached(Fabricators.WARDEN)), "passive again");
				BlockPos spot = site.wardenSpot();
				helper.assertTrue(warden[0].position().closerThan(Vec3.atBottomCenterOf(spot), 1.0), "at its window " + spot + ", not " + warden[0].blockPosition());
				done(helper, site);
			}
		});
	}

	/**
	 * With Infused Gems, the office chests' spare gems carry their effect (bug 2026-11-16: the entries used the old
	 * "functions" key, which 26.3 ignores, so they came out blank). Rolls the table until a few gems turn up.
	 */
	/** No standing skull or head in a Fabricator looks straight into a solid block. */
	@GameTest(maxTicks = SETTLE + 40)
	public void skullsFaceOpenAir(GameTestHelper helper) {
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			if (t != 0) {
				return;
			}
			ServerLevel level = helper.getLevel();
			net.minecraft.world.level.levelgen.structure.BoundingBox box = site.box();
			java.util.List<String> faults = new java.util.ArrayList<>();
			int seen = 0;
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
				if (!state.hasProperty(net.minecraft.world.level.block.SkullBlock.ROTATION)) {
					continue;
				}
				seen++;
				net.minecraft.core.Direction face = io.github.bubba8587.bubbas_reworked_mobs.world.Skulls.faceOf(state.getValue(net.minecraft.world.level.block.SkullBlock.ROTATION));
				BlockPos front = pos.relative(face);
				if (level.getBlockState(front).isCollisionShapeFullBlock(level, front)) {
					faults.add(pos.subtract(site.origin()).toShortString() + " faces " + face + " into " + level.getBlockState(front).getBlock().getName().getString());
				}
			}
			helper.assertTrue(seen > 0, "no skulls found");
			helper.assertTrue(faults.isEmpty(), faults.size() + " of " + seen + " skulls face a wall: " + faults);
			done(helper, site);
		});
	}

	@GameTest
	public void officeGemsCarryTheirEffect(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var table = level.getServer().reloadableRegistries().getLootTable(io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.OFFICE);
		var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
				.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
				.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
		var gemItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("bubbas_infused_gems:gem"));
		var gemComponent = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(net.minecraft.resources.Identifier.parse("bubbas_infused_gems:gem"));
		int gems = 0;
		for (int i = 0; i < 300 && gems < 5; i++) {
			for (var stack : table.getRandomItems(params, net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(0x5EED01L * 100000L + i))) {
				if (stack.is(gemItem)) {
					gems++;
					helper.assertTrue(gemComponent != null && stack.has(gemComponent), "an office gem without its effect: " + stack.getComponents());
				}
			}
		}
		helper.assertTrue(gems > 0, "office chests should hold spare gems (none in 300 rolls)");
		helper.succeed();
	}

	/** The office table holds its harmful-gem pool behind a chance. */
	@GameTest
	public void officeTableHoldsAGemPool(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var gems = io.github.bubba8587.shared.test.LootLook.matching(level, io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.OFFICE,
				e -> e.item().equals("bubbas_infused_gems:gem"));
		helper.assertTrue(!gems.isEmpty() && gems.stream().allMatch(e -> e.chance() > 0.0F && e.chance() < 1.0F),
				"the office gem pool, behind a chance: " + gems.stream().map(io.github.bubba8587.shared.test.LootLook.Entry::chance).toList());
		helper.succeed();
	}

	/**
	 * No loot table or item modifier of ours uses a pre-26.x key ("conditions" lists, "functions"/"function" outside a
	 * sequence), which 26.3 silently ignores.
	 */
	@GameTest
	public void lootFilesUseCurrentKeys(GameTestHelper helper) {
		var manager = helper.getLevel().getServer().getResourceManager();
		List<String> bad = new java.util.ArrayList<>();
		int files = 0;
		for (String dir : List.of("loot_table", "item_modifier")) {
			for (var entry : manager.listResources(dir, id -> id.getPath().endsWith(".json")).entrySet()) {
				if (!entry.getKey().getNamespace().startsWith("bubbas_")) {
					continue;
				}
				files++;
				try (var reader = entry.getValue().openAsReader()) {
					legacyKeys(com.google.gson.JsonParser.parseReader(reader), entry.getKey().toString(), bad);
				} catch (java.io.IOException e) {
					bad.add(entry.getKey() + ": " + e);
				}
			}
		}
		helper.assertTrue(files > 10, "found our loot files (" + files + ")");
		helper.assertTrue(bad.isEmpty(), "old loot keys: " + bad);
		helper.succeed();
	}

	private static void legacyKeys(com.google.gson.JsonElement element, String where, List<String> bad) {
		if (element.isJsonArray()) {
			element.getAsJsonArray().forEach(e -> legacyKeys(e, where, bad));
			return;
		}
		if (!element.isJsonObject()) {
			return;
		}
		var object = element.getAsJsonObject();
		if (object.has("function")) {
			bad.add(where + ": \"function\"");
		}
		if (object.has("functions") && !(object.has("type") && object.get("type").getAsString().equals("minecraft:sequence"))) {
			bad.add(where + ": \"functions\"");
		}
		if (object.has("conditions") && object.get("conditions").isJsonArray()) {
			bad.add(where + ": \"conditions\"");
		}
		for (var entry : object.entrySet()) {
			if (!entry.getKey().equals("fabric:load_conditions")) {
				legacyKeys(entry.getValue(), where, bad);
			}
		}
	}

	/**
	 * The Fabricator chest tables (specs/mob-factory/README.md): rejects and buried chests both roll items, reject armor and
	 * weapons come out damaged (the 26.3 "modifier" key works), and every office chest holds valuables and a treasure.
	 * No Fabricator needed: the tables are rolled directly.
	 */
	@GameTest
	public void chestTablesRollTheirLoot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
				.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
				.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
		boolean damaged = false;
		for (int i = 0; i < 20; i++) {
			var rejects = level.getServer().reloadableRegistries().getLootTable(io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.REJECTS).getRandomItems(params, net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(0x5EED03L * 100000L + i));
			var buried = level.getServer().reloadableRegistries().getLootTable(io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.BURIED).getRandomItems(params, net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(0x5EED04L * 100000L + i));
			helper.assertTrue(!rejects.isEmpty() && !buried.isEmpty(), "both tables roll items");
			for (var stack : rejects) {
				damaged |= stack.isDamageableItem() && stack.getDamageValue() > 0;
			}
		}
		helper.assertTrue(damaged, "reject armor and weapons come out damaged");
		// Office chests are the Warden's hoard (owner, 2026-11-22: "it should be rewarding"): every one holds valuables
		// and a treasure (an enchanted book or diamond gear, a template, a totem, a god apple, a compass or a disc).
		for (int i = 0; i < 20; i++) {
			var office = level.getServer().reloadableRegistries().getLootTable(io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.OFFICE).getRandomItems(params, net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(0x5EED05L * 100000L + i));
			helper.assertTrue(office.stream().anyMatch(s -> s.isEnchanted() || s.has(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS)
					|| s.has(net.minecraft.core.component.DataComponents.JUKEBOX_PLAYABLE) || s.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)
					|| s.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE) || s.is(net.minecraft.world.item.Items.RECOVERY_COMPASS)
					|| s.is(net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE) || s.is(net.minecraft.world.item.Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE)
					|| s.is(net.minecraft.world.item.Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE)), "every office chest holds a treasure: " + office);
			helper.assertTrue(office.stream().anyMatch(s -> s.is(net.minecraft.world.item.Items.DIAMOND) || s.is(net.minecraft.world.item.Items.EMERALD)
					|| s.is(net.minecraft.world.item.Items.GOLD_INGOT) || s.is(net.minecraft.world.item.Items.IRON_INGOT)
					|| s.is(net.minecraft.world.item.Items.ECHO_SHARD) || s.is(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE)), "and valuables: " + office);
		}
		helper.succeed();
	}

	/**
	 * The generated area's secrets stand as built (specs/mob-factory/README.md): the reject vault's tell over a ladder, its
	 * chest and the buried chests with their tables, the intake's throat of twisting vines from a chain, and the
	 * spawner still hidden on all six sides. Checked on the debuffs test's Fabricator, as soon as it runs.
	 */
	private static void assertSecretsBuilt(GameTestHelper helper, FabricatorSite site) {
		ServerLevel level = helper.getLevel();
		FactoryDesign d = site.design();
		helper.assertTrue(d.rejectTell() != null && level.getBlockState(site.world(d.rejectTell())).is(Blocks.CHISELED_DEEPSLATE), "the vault's tell is chiseled");
		helper.assertTrue(level.getBlockState(site.world(d.rejectTell()).below()).is(Blocks.LADDER), "a ladder under the tell");
		helper.assertTrue(!d.rejectChests().isEmpty() && d.buriedChests().size() >= 2, "a reject chest and buried chests, got " + d.buriedChests().size());
		for (BlockPos p : d.rejectChests()) {
			helper.assertTrue(level.getBlockEntity(site.world(p)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
					&& io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.REJECTS.equals(c.getLootTable()), "reject chest table at " + p);
		}
		for (BlockPos p : d.buriedChests()) {
			helper.assertTrue(level.getBlockEntity(site.world(p)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
					&& io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLoot.BURIED.equals(c.getLootTable()), "buried chest table at " + p);
			helper.assertFalse(level.getBlockState(site.world(p).above()).isRedstoneConductor(level, site.world(p).above()), "a buried chest opens at " + p);
		}
		helper.assertTrue(d.throat() != null, "the intake has a throat");
		helper.assertTrue(level.getBlockState(site.world(d.throat())).is(Blocks.TWISTING_VINES_PLANT), "twisting vines climb the throat");
		helper.assertTrue(level.getBlockState(site.world(d.intakeFloor()).above()).isAir(), "the intake chamber is open");
		BlockPos spawner = site.spawner();
		helper.assertTrue(level.getBlockState(spawner).is(Blocks.SPAWNER), "the spawner is where the design says");
		for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
			helper.assertFalse(level.getBlockState(spawner.relative(dir)).isAir(), "the spawner stays hidden (" + dir + ")");
		}
	}

	/**
	 * The floor beacon (its Infused Gems gem, through Reworked Beacons) gives players in the area Mining Fatigue.
	 * Its Fabricator also stands in for the secrets check ({@link #assertSecretsBuilt}), so that needs no build of its own.
	 */
	@GameTest(maxTicks = SETTLE + 120)
	public void floorBeaconDebuffsPlayers(GameTestHelper helper) {
		ServerPlayer[] player = new ServerPlayer[1];
		run(helper, FactoryDesign.Mob.SPIDER, (site, t) -> {
			if (t == 0) {
				assertSecretsBuilt(helper, site);
				player[0] = TestPlayers.survival(helper);
				BlockPos at = site.pad().south(6);
				player[0].snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
			} else if (t == 90) {
				var breakSpeed = net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED;
				helper.assertTrue(player[0].getAttributeValue(breakSpeed) < player[0].getAttributeBaseValue(breakSpeed),
						"Mining Fatigue from the floor beacon's gem: break speed " + player[0].getAttributeValue(breakSpeed));
				helper.getLevel().getServer().getPlayerList().remove(player[0]);
				done(helper, site);
			}
		});
	}

	/** Ancient Fabricators generate as real structures on a normal overworld, match locate_offset, and round-trip through NBT. */
	@GameTest(maxTicks = 40)
	public void realStructureGeneratesOnNormalOverworldAndRoundTrips(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var registries = level.registryAccess();
		var structure = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getOrThrow(Fabricators.STRUCTURE_KEY);
		var set = registries.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).getValueOrThrow(Fabricators.STRUCTURE_SET);
		helper.assertTrue(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement,
				"ancient_fabricators uses random_spread");
		var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
		long seed = 20261116L;
		var preset = registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
				.getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL);
		var gen = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator) preset.value().overworld().orElseThrow().generator();
		var randomState = net.minecraft.world.level.levelgen.RandomState.create(
				registries.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE), seed, gen.generatorSettings().value());
		var climate = randomState.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
		int found = 0;
		io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorPiece sample = null;
		for (int gx = -12; gx <= 12; gx++) {
			for (int gz = -12; gz <= 12; gz++) {
				var chunk = placement.getPotentialStructureChunk(seed, gx * placement.spacing(), gz * placement.spacing());
				var start = structure.value().generate(structure, net.minecraft.world.level.Level.OVERWORLD, registries, gen,
						gen.getBiomeSource(), climate, randomState, level.getServer().getStructureTemplateManager(),
						seed, chunk, 0, level, structure.value().biomes()::contains);
				if (start.isValid() && !start.getPieces().isEmpty()
						&& start.getPieces().getFirst() instanceof io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorPiece piece) {
					found++;
					if (sample == null) {
						sample = piece;
						BlockPos locatePos = placement.getLocatePos(chunk);
						helper.assertTrue(locatePos.getX() == piece.site().origin().getX() && locatePos.getZ() == piece.site().origin().getZ(),
								"locate_offset matches piece origin X/Z: " + locatePos + " vs " + piece.site().origin());
					}
				}
			}
		}
		helper.assertTrue(found > 0, "at least one Ancient Fabricator structure generated in 25x25 cells");
		// Round-trip both standalone and city-linked pieces through NBT.
		var ctx = new net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext(
				level.getServer().getResourceManager(), registries, level.getServer().getStructureTemplateManager());
		for (FabricatorSite s : List.of(sample.site(),
				FabricatorSites.forCity(new BlockPos(100, FabricatorSites.DECK_Y, 200), 999L, FactoryDesign.Mob.CREEPER, new BlockPos(250, -51, 200)))) {
			var p = new io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorPiece(s);
			var tag = p.createTag(ctx);
			var copy = new io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorPiece(tag);
			helper.assertTrue(copy.site().origin().equals(s.origin()), "origin round-trips");
			helper.assertTrue(copy.site().rotation() == s.rotation(), "rotation round-trips");
			helper.assertTrue(copy.site().seed() == s.seed(), "seed round-trips");
			helper.assertTrue(copy.site().mob() == s.mob(), "mob round-trips");
			helper.assertTrue(java.util.Objects.equals(copy.site().cityLocal(), s.cityLocal()), "cityLocal round-trips");
		}
		helper.succeed();
	}
}
