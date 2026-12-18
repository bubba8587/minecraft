// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpunWeb;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Giant spiders and spun webs (specs/spiders/README.md). In the 9x16x9 nest room, with two spruce trunks 6 apart. */
public class GiantSpiderGameTest {
	private static void trunks(GameTestHelper helper) {
		for (int y = 1; y <= 12; y++) {
			helper.setBlock(new BlockPos(1, y, 4), Blocks.SPRUCE_LOG);
			helper.setBlock(new BlockPos(7, y, 4), Blocks.SPRUCE_LOG);
		}
	}

	private static GiantSpider giant(GameTestHelper helper, double x, double z) {
		ServerLevel level = helper.getLevel();
		GiantSpider giant = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(x, 1.0, z));
		giant.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		giant.setPersistenceRequired(); // other tests' players are far off: don't let vanilla despawn it first
		level.addFreshEntity(giant);
		return giant;
	}

	/** Spins, then gives up the territory it claimed, so tests running beside this one can still spin (territories span 2x2 chunks). */
	static int spinFree(GiantSpider giant, ServerLevel level) {
		int strands = giant.spin(level);
		io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories.release(level, giant.getUUID());
		return strands;
	}

	private static AABB room(GameTestHelper helper) {
		return new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(9, 16, 9);
	}

	/**
	 * A test structure's floor floats over the test world's ground with a 2-block gap under it: stroll spots under the floor
	 * look like ground to vanilla's spot pickers and can't be reached. Fills the gap under {@code sizeX} by {@code sizeZ} for
	 * the test, then puts it back, so the floor is solid ground as in a real world.
	 */
	static void fillGapUnder(GameTestHelper helper, int sizeX, int sizeZ) {
		ServerLevel level = helper.getLevel();
		java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> before = new java.util.HashMap<>();
		for (BlockPos rel : BlockPos.betweenClosed(new BlockPos(0, -2, 0), new BlockPos(sizeX - 1, -1, sizeZ - 1))) {
			BlockPos abs = helper.absolutePos(rel);
			before.put(abs.immutable(), level.getBlockState(abs));
			level.setBlock(abs, Blocks.STONE.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> before.forEach((pos, state) -> level.setBlock(pos, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS)));
	}

	/** The owner's playtest spot: a short spruce (8 logs) and a tall one (14) 7 apart, with leafy crowns, in the territory field. */
	static void shortAndTallTree(GameTestHelper helper) {
		tree(helper, 6, 10, 8);
		tree(helper, 13, 10, 14);
		fillGapUnder(helper, 20, 20);
	}

	private static void tree(GameTestHelper helper, int x, int z, int logs) {
		var leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
		for (int y = 1; y <= logs; y++) {
			helper.setBlock(new BlockPos(x, y, z), Blocks.SPRUCE_LOG);
		}
		for (int y = logs - 1; y <= logs + 1; y++) {
			int r = y > logs ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
					boolean trunk = dx == 0 && dz == 0 && y <= logs;
					if (!corner && !trunk) {
						helper.setBlock(new BlockPos(x + dx, y, z + dz), leaves);
					}
				}
			}
		}
	}

	/**
	 * Fills a giant's territory up to its web cap with small placeholder webs high over the field (in its loaded chunks),
	 * so it wanders round its home web as a settled giant does; they and the claim are cleaned up when the test ends.
	 */
	static void fillTerritory(GameTestHelper helper, GiantSpider giant) {
		ServerLevel level = helper.getLevel();
		var t = io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories.of(level, giant.getUUID());
		helper.assertTrue(t != null, "the giant claimed no territory");
		List<SpunWeb> placed = new java.util.ArrayList<>();
		int need = SpiderTuning.TERRITORY_WEBS - t.webs().size();
		for (int x = 1; x < 20 && placed.size() < need; x += 6) {
			for (int z = 1; z < 20 && placed.size() < need; z += 6) {
				Vec3 at = helper.absoluteVec(new Vec3(x + 0.5, 30.0, z + 0.5));
				if (!t.contains(BlockPos.containing(at))) {
					continue;
				}
				SpunWeb web = Spiders.SPUN_WEB.create(level, EntitySpawnReason.COMMAND);
				web.setPos(at.x, at.y, at.z);
				web.setStrands(List.of(new SpunWeb.Strand(new Vec3(-1.5, 0, 0), new Vec3(1.5, 0, 0)), new SpunWeb.Strand(new Vec3(0, 0, -1.5), new Vec3(0, 0, 1.5))));
				level.addFreshEntity(web);
				io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories.addWeb(level, t, web);
				placed.add(web);
			}
		}
		helper.assertTrue(t.webs().size() == SpiderTuning.TERRITORY_WEBS, "territory webs " + t.webs().size());
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> {
			placed.forEach(SpunWeb::discard);
			io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTerritories.release(level, giant.getUUID());
		});
	}

	/** A creative player 24 blocks over the field's middle: in range to keep vanilla's idle timer at 0, never a target. */
	static void onlooker(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.connected(helper, net.minecraft.world.level.GameType.CREATIVE);
		Vec3 at = helper.absoluteVec(new Vec3(10.0, 25.0, 10.0));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		player.getAbilities().flying = true;
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
	}

	/** A giant at {@code start} with a web it spun between the two trees and a full territory, so it wanders round that web. */
	static GiantSpider giantAtItsWeb(GameTestHelper helper, Vec3 start) {
		ServerLevel level = helper.getLevel();
		GiantSpider giant = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.COMMAND);
		giant.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);
		giant.setPersistenceRequired();
		level.addFreshEntity(giant);
		helper.assertTrue(giant.spin(level) > 0, "no web between the trees");
		fillTerritory(helper, giant);
		return giant;
	}

	/** Body turning per block moved, sampled once a tick; a flip is a turn of over 45 degrees in one tick. */
	static final class TurnMeter {
		private final net.minecraft.world.entity.Mob mob;
		private float lastYaw;
		private Vec3 last;
		double moved;
		double turned;
		double turnedStill;
		int flips;
		int ticks;
		private final java.util.Map<BlockPos, Integer> flipsAt = new java.util.HashMap<>();
		private final Vec3 origin;

		/** Meters {@code mob}; flip spots are kept in the test's coordinates. */
		TurnMeter(GameTestHelper helper, net.minecraft.world.entity.Mob mob) {
			this.mob = mob;
			this.origin = helper.absoluteVec(Vec3.ZERO);
			this.lastYaw = mob.yBodyRot;
			this.last = mob.position();
		}

		void tick() {
			float yaw = mob.yBodyRot;
			double turn = Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - lastYaw));
			Vec3 at = mob.position();
			double step = Math.hypot(at.x - last.x, at.z - last.z);
			moved += step;
			turned += turn;
			if (step < 0.03) {
				turnedStill += turn;
			}
			if (turn > 45.0) {
				flips++;
				flipsAt.merge(BlockPos.containing(at.subtract(origin)), 1, Integer::sum);
			}
			ticks++;
			lastYaw = yaw;
			last = at;
		}

		double perBlock() {
			return turned / Math.max(1.0, moved);
		}

		/** Turning while it walks, per block: turns standing still (vanilla's idle look-around) left out. */
		double walkingPerBlock() {
			return (turned - turnedStill) / Math.max(1.0, moved);
		}

		/** The blocks where it flipped most, with counts. */
		String flipSpots(int n) {
			return String.join(", ", flipsAt.entrySet().stream().sorted(java.util.Map.Entry.<BlockPos, Integer>comparingByValue().reversed()).limit(n)
					.map(e -> e.getKey().toShortString() + " x" + e.getValue()).toList());
		}
	}

	/**
	 * Where it lands coming down off its perch (and the foot it climbs from) is the top of what's under the column, read at
	 * that block: a bottom slab is half a block high, a fence one and a half, past leaves.
	 */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void groundUnderAPerchIsTheTopOfOddShapes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos slab = new BlockPos(2, 1, 2);
		BlockPos fence = new BlockPos(5, 1, 2);
		helper.setBlock(slab, Blocks.STONE_SLAB);
		helper.setBlock(fence, Blocks.OAK_FENCE);
		helper.setBlock(fence.above(3), Blocks.OAK_LEAVES);
		double base = helper.absolutePos(slab).getY();
		helper.assertValueEqual(GiantSpider.groundTop(level, helper.absolutePos(slab.above(6))), base + 0.5, "ground over a bottom slab");
		helper.assertValueEqual(GiantSpider.groundTop(level, helper.absolutePos(fence.above(6))), base + 1.5, "ground over a fence, past leaves");
		helper.succeed();
	}

	/** A giant is vanilla-scaled larger, and spins a web of strands between two trunks. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void giantIsLargeAndSpinsBetweenTrees(GameTestHelper helper) {
		trunks(helper);
		GiantSpider giant = giant(helper, 4.5, 2.5);
		helper.assertTrue(Math.abs(giant.getAttributeValue(Attributes.SCALE) - SpiderTuning.GIANT_SCALE) < 1.0E-6, "scale");
		giant.refreshDimensions(); // the scale attribute resizes the hitbox on its first tick in game
		helper.assertTrue(giant.getBbWidth() > 1.4F * 1.5F, "hitbox not scaled: " + giant.getBbWidth());
		int strands = spinFree(giant, helper.getLevel());
		helper.assertTrue(strands >= 3, "spun " + strands + " strands");
		List<SpunWeb> webs = helper.getLevel().getEntitiesOfClass(SpunWeb.class, room(helper));
		helper.assertTrue(webs.size() == 1, "webs " + webs.size());
		helper.assertTrue(webs.getFirst().strands().stream().allMatch(s -> s.length() >= SpiderTuning.WEB_STRAND_MIN), "a short strand");
		helper.succeed();
	}

	/** Stranded on a canopy (leaves 10 up on a lone trunk, no web to be had), it heads down off it (Stormie's may stop it partway down the trunk; that's fine). */
	@GameTest(environment = SpiderGameTest.ENV, structure = "bubbas_reworked_mobs-test:hearing_field", maxTicks = 600)
	public void strandedInTheCanopyComesDown(GameTestHelper helper) {
		fillGapUnder(helper, 24, 16);
		for (int y = 1; y < 10; y++) {
			helper.setBlock(new BlockPos(12, y, 8), Blocks.SPRUCE_LOG);
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(new BlockPos(12 + dx, 10, 8 + dz), Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
			}
		}
		GiantSpider giant = giant(helper, 12.5, 8.5);
		Vec3 top = helper.absoluteVec(new Vec3(12.5, 11.0, 8.5));
		giant.snapTo(top.x, top.y, top.z, 0.0F, 0.0F);
		double floor = helper.absoluteVec(new Vec3(0.0, 1.0, 0.0)).y;
		helper.succeedWhen(() -> helper.assertTrue(giant.task() == GiantSpider.Task.ROAM && giant.getY() < floor + 9.0, // off the canopy top (11 up); stopping partway down the trunk is fine (owner)
				"still up at y " + (giant.getY() - floor) + " over the floor (" + giant.task() + ")"));
	}

	/** Livestock is a distraction: hunting a player, it turns to a pig close by. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 60)
	public void livestockLuresItOffAPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 4.5);
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 p = helper.absoluteVec(new Vec3(4.5, 1.0, 8.0));
		player.snapTo(p.x, p.y, p.z, 0.0F, 0.0F);
		Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		Vec3 q = helper.absoluteVec(new Vec3(2.5, 1.0, 4.5));
		pig.snapTo(q.x, q.y, q.z, 0.0F, 0.0F);
		pig.setNoAi(true);
		level.addFreshEntity(pig);
		giant.setTarget(player);
		boolean[] lured = {false};
		helper.onEachTick(() -> lured[0] |= giant.getTarget() == pig || pig.getVehicle() == giant);
		helper.succeedWhen(() -> helper.assertTrue(lured[0], "still after " + giant.getTarget()));
	}

	/** Hurt by someone, it calls two little spiders (small, weak); not again until the cooldown is over; capped. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void hurtCallsLittleSpiders(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 4.5);
		ServerPlayer player = TestPlayers.survival(helper);
		int first = giant.callSpiderlings(level, player);
		helper.assertValueEqual(first, SpiderTuning.SPIDERLINGS_PER_CALL, "first call");
		helper.assertValueEqual(giant.callSpiderlings(level, player), 0, "second call in the cooldown");
		List<Spider> small = level.getEntitiesOfClass(Spider.class, room(helper), s -> s.entityTags().contains(GiantSpider.SPIDERLING_TAG));
		helper.assertValueEqual(small.size(), SpiderTuning.SPIDERLINGS_PER_CALL, "spiderlings");
		Spider s = small.getFirst();
		helper.assertTrue(s.getAttributeValue(Attributes.SCALE) < 1.0, "not small");
		helper.assertTrue(s.getMaxHealth() < 16.0F, "not weak");
		helper.succeed();
	}

	/** Spun webs slow what touches them (not spiders), three hits cut one, shears cut one cleanly for string. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void websSlowAndCut(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		spinFree(giant, level);
		SpunWeb web = level.getEntitiesOfClass(SpunWeb.class, room(helper)).getFirst();
		SpunWeb.Strand strand = web.strands().getFirst();
		Vec3 onIt = web.position().add(strand.a().lerp(strand.b(), 0.5));
		Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		pig.snapTo(onIt.x, onIt.y - 0.45, onIt.z, 0.0F, 0.0F);
		helper.assertTrue(web.touching(pig), "a pig on a strand isn't touching it");
		helper.assertTrue(!web.touching(giant) || giant instanceof Spider, "spiders are exempt by type");

		ServerPlayer player = TestPlayers.survival(helper);
		for (int i = 0; i < SpiderTuning.WEB_HITS_TO_CUT; i++) {
			web.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
		}
		helper.assertTrue(web.isRemoved(), "three hits didn't cut it");

		spinFree(giant, level);
		SpunWeb second = level.getEntitiesOfClass(SpunWeb.class, room(helper)).getFirst();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
		Vec3 cutAt = second.position().add(second.strands().getFirst().a().lerp(second.strands().getFirst().b(), 0.5));
		second.interact(player, InteractionHand.MAIN_HAND, cutAt.subtract(second.position())); // vanilla sends it relative
		helper.assertTrue(second.isRemoved(), "shears didn't cut it");
		// The string falls from the cut.
		int string = level.getEntitiesOfClass(ItemEntity.class, new AABB(cutAt, cutAt).inflate(1.0), e -> e.getItem().is(Items.STRING)).stream()
				.mapToInt(e -> e.getItem().getCount()).sum();
		helper.assertValueEqual(string, SpiderTuning.WEB_SHEAR_STRING, "string from shears");
		helper.succeed();
	}

	/** The crosshair, a swing and an arrow pass through the gaps between strands to a block or mob, and hit a strand they aim at. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void webHitsOnlyTheStrands(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SpunWeb web = Spiders.SPUN_WEB.create(level, EntitySpawnReason.COMMAND);
		Vec3 hub = helper.absoluteVec(new Vec3(4.5, 5.0, 4.5));
		web.setPos(hub.x, hub.y, hub.z);
		web.setStrands(List.of(new SpunWeb.Strand(new Vec3(-4, -1.5, 0), new Vec3(4, -1.5, 0)),
				new SpunWeb.Strand(new Vec3(-4, 1.5, 0), new Vec3(4, 1.5, 0)),
				new SpunWeb.Strand(new Vec3(-4, 0, -4), new Vec3(-4, 0, 4))));
		level.addFreshEntity(web);
		helper.setBlock(new BlockPos(4, 5, 8), Blocks.STONE);
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 eye = hub.add(0, 0, -2.5); // inside the web's span, between strands
		Vec3 gapTo = hub.add(0, 0, 3.4); // the stone, straight through the gap
		Vec3 strandTo = hub.add(0, 1.5 * 5.9 / 2.5, 3.4); // through the top strand
		AABB search = new AABB(eye, gapTo).inflate(4.0);
		helper.assertTrue(ProjectileUtil.getEntityHitResult(player, eye, gapTo, search, EntitySelector.CAN_BE_PICKED, 100.0) == null,
				"the crosshair hits the web through a gap");
		EntityHitResult aimed = ProjectileUtil.getEntityHitResult(player, eye, strandTo, search, EntitySelector.CAN_BE_PICKED, 100.0);
		helper.assertTrue(aimed != null && aimed.getEntity() == web, "aiming at a strand misses it");
		helper.assertTrue(Math.abs(aimed.getLocation().z - hub.z) < 0.5, "hit away from the strand: " + aimed.getLocation().subtract(hub));
		Vec3 outside = hub.add(0, 0, -5.0); // outside the span, looking in
		helper.assertTrue(ProjectileUtil.getEntityHitResult(player, outside, gapTo, search.minmax(new AABB(outside, outside)), EntitySelector.CAN_BE_PICKED, 100.0) == null,
				"the crosshair hits the web box from outside");

		Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		pig.snapTo(hub.x, hub.y - 0.4, hub.z + 2.0, 0.0F, 0.0F);
		pig.setNoAi(true);
		level.addFreshEntity(pig);
		EntityHitResult mob = ProjectileUtil.getEntityHitResult(player, eye, gapTo, search, EntitySelector.CAN_BE_PICKED, 100.0);
		helper.assertTrue(mob != null && mob.getEntity() == pig, "a mob behind a gap can't be hit: " + (mob == null ? null : mob.getEntity()));

		Arrow arrow = new Arrow(EntityTypes.ARROW, level);
		arrow.setPos(eye.x, eye.y, eye.z);
		EntityHitResult shot = ProjectileUtil.getEntityHitResult(level, arrow, outside, gapTo, search.minmax(new AABB(outside, outside)), e -> e == web, 0.3F);
		helper.assertTrue(shot == null, "an arrow through a gap hits the web");
		Vec3 low = hub.add(0, -1.5, 0);
		EntityHitResult shotAt = ProjectileUtil.getEntityHitResult(level, arrow, low.add(0, 0, -5), low.add(0, 0, 3), search.inflate(3.0), e -> e == web, 0.3F);
		helper.assertTrue(shotAt != null && shotAt.getEntity() == web, "an arrow along the strand's line misses it");
		helper.succeed();
	}

	private static Pig pig(GameTestHelper helper, double x, double z) {
		Pig pig = EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(x, 1.0, z));
		pig.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		helper.getLevel().addFreshEntity(pig);
		return pig;
	}

	/** A catch goes to the centre of the giant's own web, not to a web another spider spun nearer it; cocooned at the hub. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 400)
	public void haulsToItsOwnWebCentre(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		helper.assertTrue(spinFree(giant, level) >= 3, "no web spun");
		SpunWeb own = giant.ownWebs().getFirst();
		SpunWeb other = Spiders.SPUN_WEB.create(level, EntitySpawnReason.COMMAND);
		Vec3 o = helper.absoluteVec(new Vec3(4.5, 4.0, 2.5));
		other.setPos(o.x, o.y, o.z);
		other.setStrands(List.of(new SpunWeb.Strand(new Vec3(-3, 0, 0), new Vec3(3, 0, 0)), new SpunWeb.Strand(new Vec3(0, -3, 0), new Vec3(0, 3, 0)),
				new SpunWeb.Strand(new Vec3(-3, -3, 0), new Vec3(3, 3, 0))));
		level.addFreshEntity(other);
		Pig pig = pig(helper, 4.5, 3.5);
		helper.assertTrue(giant.snatch(level, pig), "no snatch: giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant) + ", pig " + io.github.bubba8587.shared.test.Explain.entity(helper, pig));
		helper.assertTrue(giant.webLarder(), "not taken to a web");
		helper.assertValueEqual(giant.larder(), BlockPos.containing(own.position()), "larder");
		helper.succeedWhen(() -> {
			helper.assertTrue(giant.task() == GiantSpider.Task.WAIT, "task " + giant.task());
			Vec3 c = giant.cocoon().position();
			helper.assertTrue(Math.hypot(c.x - own.getX(), c.z - own.getZ()) < 1.0 && Math.abs(c.y - own.getY()) < 3.0,
					"cocoon at " + c.subtract(own.position()) + " from the hub");
		});
	}

	/** A giant remembers the webs it spun across a save and load. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void remembersItsWebsAcrossSaves(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		spinFree(giant, level);
		SpunWeb web = giant.ownWebs().getFirst();
		var output = net.minecraft.world.level.storage.TagValueOutput.createWithoutContext(net.minecraft.util.ProblemReporter.DISCARDING);
		giant.saveWithoutId(output);
		GiantSpider loaded = Spiders.GIANT_SPIDER.create(level, EntitySpawnReason.LOAD);
		loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
		helper.assertTrue(loaded.ownWebs().equals(List.of(web)), "loaded webs " + loaded.ownWebs());
		loaded.discard();
		helper.succeed();
	}

	/** After cocooning, it drops off its perch and strolls away from it on the ground, then walks back, climbs and feeds. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 1200)
	public void leavesItsPerchAndComesBackToFeed(GameTestHelper helper) {
		trunks(helper);
		fillGapUnder(helper, 9, 9);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		Pig pig = pig(helper, 4.5, 3.5);
		helper.assertTrue(giant.snatch(level, pig), "no snatch: giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant) + ", pig " + io.github.bubba8587.shared.test.Explain.entity(helper, pig));
		double[] farthest = {0.0};
		boolean[] grounded = {false};
		helper.onEachTick(() -> {
			if (giant.task() == GiantSpider.Task.PROWL) {
				BlockPos l = giant.larder();
				farthest[0] = Math.max(farthest[0], Math.hypot(giant.getX() - l.getX() - 0.5, giant.getZ() - l.getZ() - 0.5));
				grounded[0] |= giant.onGround();
				if (grounded[0] && farthest[0] >= 3.0) {
					giant.endWait();
				}
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(grounded[0], "never came down off its perch: " + io.github.bubba8587.shared.test.Explain.entity(helper, giant));
			helper.assertTrue(farthest[0] >= 3.0, "only wandered " + farthest[0]);
			helper.assertTrue(giant.task() == GiantSpider.Task.FEED, "task " + giant.task());
			helper.assertTrue(pig.getLastHurtByMob() == giant, "not bitten yet: pig " + io.github.bubba8587.shared.test.Explain.entity(helper, pig) + ", giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant));
		});
	}

	/**
	 * Walled off from its perch while it prowls (a glass cell across the room, roofed: spiders climb walls), it tries the
	 * walk back a few times and gives up within its tries, staying in the cell (it never climbs through blocks); after its
	 * last try in a row it gives the cocoon up and roams.
	 */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 1400)
	public void walledOffFromItsPerchGivesUp(GameTestHelper helper) {
		trunks(helper);
		fillGapUnder(helper, 9, 9);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		Pig pig = pig(helper, 4.5, 3.5);
		helper.assertTrue(giant.snatch(level, pig), "no snatch: giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant) + ", pig " + io.github.bubba8587.shared.test.Explain.entity(helper, pig));
		long[] at = new long[1];
		Vec3[] cell = new Vec3[1];
		int giveUp = SpiderTuning.GIANT_BEAT + SpiderTuning.PERCH_TRIES * (SpiderTuning.PERCH_PAUSE_TICKS + 40) + 40;
		helper.onEachTick(() -> {
			if (cell[0] != null && giant.task() == GiantSpider.Task.PROWL && helper.getTick() > at[0] + 1) {
				helper.assertTrue(Math.hypot(giant.getX() - cell[0].x, giant.getZ() - cell[0].z) < 0.6 && Math.abs(giant.getY() - cell[0].y) < 1.5,
						"left its cell: " + helper.relativeVec(giant.position()));
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(giant.task() == GiantSpider.Task.WAIT, "cocoons the pig: " + giant.mind()))
				.thenExecute(giant::endWait)
				.thenWaitUntil(() -> helper.assertTrue(giant.task() == GiantSpider.Task.PROWL && giant.onGround(), "comes down to prowl: " + giant.mind()))
				.thenExecute(() -> {
					BlockPos c = new BlockPos(3, 1, 7);
					for (int dx = -1; dx <= 1; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							for (int dy = 0; dy <= 2; dy++) {
								if (dx != 0 || dz != 0 || dy == 2) {
									helper.setBlock(c.offset(dx, dy, dz), Blocks.GLASS);
								}
							}
						}
					}
					BlockPos abs = helper.absolutePos(c);
					giant.snapTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, giant.getYRot(), 0.0F);
					cell[0] = Vec3.atBottomCenterOf(abs);
					giant.endWait();
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(giant.task() == GiantSpider.Task.PROWL, "gives up walking back: " + giant.mind()))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took <= giveUp, "gives up within " + giveUp + " ticks, took " + took + ": " + giant.mind());
					helper.assertTrue(giant.mind().history().getLast().reason().contains("reach"), "gave up for the wrong reason: " + giant.mind());
				})
				.thenExecute(giant::endWait)
				.thenWaitUntil(() -> helper.assertTrue(giant.task() == GiantSpider.Task.PROWL && helper.getTick() > at[0] + giveUp, "gives up again: " + giant.mind()))
				.thenExecute(giant::endWait)
				.thenWaitUntil(() -> helper.assertTrue(giant.task() == GiantSpider.Task.ROAM, "after its last try it gives the cocoon up: " + giant.mind()))
				.thenExecute(() -> helper.assertTrue(pig.getVehicle() instanceof io.github.bubba8587.bubbas_reworked_mobs.spider.SilkCocoon, "the cocoon stays"))
				.thenSucceed();
	}

	/**
	 * At the owner's playtest spot (a low web between a short and a tall tree), a giant wanders round its web for a minute
	 * turning about as much per block walking as a vanilla spider (MobsReports.giantTurning prints the numbers) and never
	 * spins on the spot.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:spiders_night", structure = "bubbas_reworked_mobs-test:territory_field", maxTicks = 1300)
	public void wandersAtItsWebWithoutSpinning(GameTestHelper helper) {
		shortAndTallTree(helper);
		onlooker(helper);
		GiantSpider giant = giantAtItsWeb(helper, helper.absoluteVec(new Vec3(9.5, 1.0, 7.5)));
		TurnMeter meter = new TurnMeter(helper, giant);
		helper.onEachTick(meter::tick);
		helper.runAtTickTime(1200, () -> {
			helper.assertTrue(meter.moved > 20.0, "it barely wandered: " + Report.num(meter.moved) + " blocks");
			helper.assertTrue(meter.walkingPerBlock() < WANDER_TURN_LIMIT, "turned " + Report.num(meter.walkingPerBlock()) + " degrees a block walking (vanilla spider about 40), over "
					+ Report.num(meter.moved) + " blocks, " + Report.num(meter.turnedStill) + " of " + Report.num(meter.turned) + " degrees standing still, "
					+ meter.flips + " flips; " + io.github.bubba8587.shared.test.MobTrace.minds(giant));
			helper.assertTrue(meter.flips <= WANDER_FLIP_LIMIT, meter.flips + " flips, at " + meter.flipSpots(3));
			helper.succeed();
		});
	}

	/** Turning per block walking, and flips a minute, allowed. */
	private static final double WANDER_TURN_LIMIT = 150.0;
	private static final int WANDER_FLIP_LIMIT = 10;

	/** By day a giant climbs up to its home web and rests at the hub; at nightfall it comes down. */
	@GameTest(environment = "bubbas_reworked_mobs-test:spiders_noon", structure = "bubbas_reworked_mobs-test:territory_field", maxTicks = 1200)
	public void restsInItsWebByDay(GameTestHelper helper) {
		shortAndTallTree(helper);
		GiantSpider giant = giantAtItsWeb(helper, helper.absoluteVec(new Vec3(9.5, 1.0, 7.5)));
		SpunWeb home = giant.restWeb();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.spider.WebSettleGoal.resting(giant)
						&& Math.hypot(giant.getX() - home.getX(), giant.getZ() - home.getZ()) < 2.0 && Math.abs(giant.getY() + giant.getBbHeight() * 0.5 - home.getY()) < 1.0,
						"by day it rests at its web's hub: " + io.github.bubba8587.shared.test.MobTrace.minds(giant)))
				.thenIdle(100)
				.thenExecute(() -> {
					helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.spider.WebSettleGoal.resting(giant), "it stays up by day");
					CreeperGameTest.forceNight(helper);
				})
				.thenWaitUntil(() -> helper.assertTrue(!io.github.bubba8587.bubbas_reworked_mobs.spider.WebSettleGoal.resting(giant)
						&& giant.getY() < helper.absoluteVec(Vec3.ZERO).y + 2.5, "at nightfall it comes down: " + io.github.bubba8587.shared.test.MobTrace.minds(giant)))
				.thenSucceed();
	}

	/** Hits while it hauls loosen its grip; at 0 it drops the animal and roams again. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 300)
	public void aBrokenGripDropsTheAnimal(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		giant.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
		giant.setHealth(500.0F);
		Pig pig = pig(helper, 4.5, 3.5);
		helper.assertTrue(giant.snatch(level, pig), "no snatch: giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant) + ", pig " + io.github.bubba8587.shared.test.Explain.entity(helper, pig));
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 6.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		int[] hits = {0};
		long[] lastHit = {-100};
		helper.onEachTick(() -> {
			if (helper.getTick() - lastHit[0] >= 12 && pig.getVehicle() == giant) {
				giant.hurtServer(level, level.damageSources().playerAttack(player), 9.0F);
				lastHit[0] = helper.getTick();
				hits[0]++;
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(pig.getVehicle() == null && pig.isAlive(), "the pig is still held after " + hits[0] + " hits");
			helper.assertTrue(giant.task() == GiantSpider.Task.ROAM, "it should roam again: " + giant.mind());
			helper.assertTrue(hits[0] >= 3, "let go too easily: " + hits[0] + " hits");
		});
	}

	/** It grabs player A; player B's hits loosen its grip ("anyone's hit loosens the grip") until it lets A go. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 300)
	public void aSecondPlayersHitsFreeTheHeldOne(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		giant.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
		giant.setHealth(500.0F);
		ServerPlayer held = TestPlayers.survivalAt(helper, 4.5, 3.5);
		ServerPlayer rescuer = TestPlayers.survivalAt(helper, 4.5, 6.5);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> {
			TestPlayers.remove(helper, held);
			TestPlayers.remove(helper, rescuer);
		});
		helper.assertTrue(giant.snatch(level, held), "no snatch: giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant) + ", held " + io.github.bubba8587.shared.test.Explain.entity(helper, held));
		rescuer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		int[] hits = {0};
		long[] lastHit = {-100};
		helper.onEachTick(() -> {
			held.setHealth(held.getMaxHealth());
			if (helper.getTick() - lastHit[0] >= 12 && held.getVehicle() == giant) {
				giant.hurtServer(level, level.damageSources().playerAttack(rescuer), 9.0F);
				lastHit[0] = helper.getTick();
				hits[0]++;
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(held.getVehicle() == null && hits[0] >= 1, "player A is still held after " + hits[0] + " of B's hits: " + giant.mind()));
	}

	/** Letting go with a recoil shoves the held player up off its back, and the shove is sent to the player's own game (vanilla's knockback flag). */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 5)
	public void letGoShoveReachesTheHeldPlayer(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 3.5);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		helper.assertTrue(giant.snatch(level, player), "no snatch: giant " + io.github.bubba8587.shared.test.Explain.entity(helper, giant) + ", player " + io.github.bubba8587.shared.test.Explain.entity(helper, player));
		player.syncVelocity = false;
		double before = player.getDeltaMovement().y;
		giant.letGo(true);
		helper.assertTrue(player.getVehicle() == null, "still held after letting go");
		helper.assertTrue(player.getDeltaMovement().y >= before + 0.3 - 1.0E-6, "no shove: " + player.getDeltaMovement());
		helper.assertTrue(player.syncVelocity, "the shove isn't sent to the player's own game");
		helper.succeed();
	}

	/** Without a territory a giant spins no web where AREA_WEB_CAP webs already stand within AREA_RADIUS; with one fewer it does. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM)
	public void spinningStopsAtTheAreaCap(GameTestHelper helper) {
		trunks(helper);
		ServerLevel level = helper.getLevel();
		GiantSpider giant = giant(helper, 4.5, 2.5);
		// The cap counts every web within AREA_RADIUS, past this test's room: webs of neighbouring tests go first.
		for (SpunWeb other : level.getEntitiesOfClass(SpunWeb.class, giant.getBoundingBox().inflate(SpiderTuning.AREA_RADIUS + 2))) {
			other.discard();
		}
		List<SpunWeb> webs = new java.util.ArrayList<>();
		for (int i = 0; i < SpiderTuning.AREA_WEB_CAP; i++) {
			SpunWeb web = Spiders.SPUN_WEB.create(level, EntitySpawnReason.COMMAND);
			Vec3 at = helper.absoluteVec(new Vec3(1.5 + i * 1.5, 14.0, 7.5));
			web.setPos(at.x, at.y, at.z);
			web.setStrands(List.of(new SpunWeb.Strand(new Vec3(-1.5, 0, 0), new Vec3(1.5, 0, 0))));
			level.addFreshEntity(web);
			webs.add(web);
		}
		helper.assertValueEqual(spinFree(giant, level), 0, "strands spun at the cap");
		webs.getFirst().discard();
		helper.assertTrue(spinFree(giant, level) > 0, "one under the cap, it should spin: " + webs.size() + " strands, " + io.github.bubba8587.shared.test.Explain.entity(helper, giant));
		helper.succeed();
	}

	/** A fire under a web burns it away. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 100)
	public void fireBurnsAWeb(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SpunWeb web = Spiders.SPUN_WEB.create(level, EntitySpawnReason.COMMAND);
		Vec3 hub = helper.absoluteVec(new Vec3(4.5, 3.5, 4.5));
		web.setPos(hub.x, hub.y, hub.z);
		web.setStrands(List.of(new SpunWeb.Strand(new Vec3(-3, 0, 0), new Vec3(3, 0, 0)), new SpunWeb.Strand(new Vec3(0, 0, -3), new Vec3(0, 0, 3))));
		level.addFreshEntity(web);
		helper.setBlock(new BlockPos(4, 1, 4), Blocks.NETHERRACK);
		helper.setBlock(new BlockPos(4, 2, 4), Blocks.FIRE);
		helper.succeedWhen(() -> helper.assertTrue(web.isRemoved(), "the web didn't burn"));
	}

	/** A web spun five in-game days ago is ragged (torn to WEB_AGE_TEAR_MAX); a fresh one isn't. */
	@GameTest(environment = SpiderGameTest.ENV, structure = SpiderGameTest.ROOM, maxTicks = 80)
	public void websTearWithAge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SpunWeb fresh = Spiders.SPUN_WEB.create(level, EntitySpawnReason.COMMAND);
		Vec3 hub = helper.absoluteVec(new Vec3(4.5, 8.0, 4.5));
		fresh.setPos(hub.x, hub.y, hub.z);
		fresh.setStrands(List.of(new SpunWeb.Strand(new Vec3(-3, 0, 0), new Vec3(3, 0, 0)), new SpunWeb.Strand(new Vec3(0, 0, -3), new Vec3(0, 0, 3))));
		var output = net.minecraft.world.level.storage.TagValueOutput.createWithoutContext(net.minecraft.util.ProblemReporter.DISCARDING);
		fresh.saveWithoutId(output);
		net.minecraft.nbt.CompoundTag tag = output.buildResult();
		tag.putLong("Born", level.getGameTime() - SpiderTuning.WEB_AGE_TICKS_TO_TATTERS);
		SpunWeb old = Spiders.SPUN_WEB.create(level, EntitySpawnReason.LOAD);
		old.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
		old.setUUID(java.util.UUID.randomUUID());
		level.addFreshEntity(old);
		level.addFreshEntity(fresh);
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(old.tear() >= SpiderTuning.WEB_AGE_TEAR_MAX - 0.02F, "a five-day-old web is only torn " + old.tear());
			helper.assertTrue(fresh.tear() < 0.05F, "a fresh web is torn " + fresh.tear());
			helper.succeed();
		});
	}
}
