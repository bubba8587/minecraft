// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.spider.NestSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderNest;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderNestFeature;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderTuning;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Cave nests (specs/spiders/README.md). The room: 9x16x9, stone floor (y 0) and ceiling (y 15), 14 blocks of air between.
 */
public class SpiderGameTest {
	public static final String ROOM = "bubbas_reworked_mobs-test:nest_room";
	/** Spider tests run as their own batch, so their rooms don't shift the big Fabricator tests' layout. */
	public static final String ENV = "bubbas_reworked_mobs-test:spiders";
	/** Air just under the ceiling, middle of the room. */
	private static final BlockPos TOP = new BlockPos(4, 14, 4);

	/** A nest with one sleeper hanging over the middle; returns the sleeper. */
	private static NestSpider nest(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(TOP, Blocks.COBWEB);
		helper.setBlock(TOP.east(), Blocks.COBWEB);
		helper.setBlock(TOP.west(), Blocks.COBWEB);
		helper.setBlock(TOP.north(), Blocks.COBWEB);
		SpiderNest nest = Spiders.SPIDER_NEST.create(level, EntitySpawnReason.STRUCTURE);
		Vec3 centre = helper.absoluteVec(Vec3.atCenterOf(TOP));
		nest.setPos(centre.x, centre.y, centre.z);
		nest.setDepth(14);
		level.addFreshEntity(nest);
		NestSpider spider = Spiders.NEST_SPIDER.create(level, EntitySpawnReason.STRUCTURE);
		spider.hangFrom(helper.absoluteVec(new Vec3(TOP.getX() + 0.5, TOP.getY() + 1.0, TOP.getZ() + 0.5)));
		level.addFreshEntity(spider);
		return spider;
	}

	/** Core: a player standing right under the nest is dropped on, latched, reeled up into the nest and cocooned there. */
	public void sleeperDropsLatchesAndReelsUp(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 4.5);
		double floor = player.getY();
		helper.succeedWhen(() -> {
			helper.assertTrue(spider.isAlive() && spider.phase() == NestSpider.Phase.WAITING, "not waiting by a cocoon: " + spider.phase());
			helper.assertTrue(player.getVehicle() instanceof io.github.bubba8587.bubbas_reworked_mobs.spider.SilkCocoon, "player not cocooned: " + player.getVehicle());
			helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "not poisoned");
			helper.assertTrue(player.getY() > floor + 8.0, "player only at " + (player.getY() - floor) + " above the floor");
		});
	}

	/**
	 * A player inside the trigger area but not under the sleeper: it drops, misses, hangs on its thread, and is a
	 * vanilla spider, at full health (a missed drop from a 14-high nest takes no fall damage: owner bug).
	 */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 160)
	public void aMissTurnsItIntoAVanillaSpider(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5 + 2.2, 4.5);
		boolean[] dangled = {false};
		helper.onEachTick(() -> dangled[0] |= !spider.isRemoved() && spider.phase() == NestSpider.Phase.DANGLING);
		helper.succeedWhen(() -> {
			helper.assertTrue(dangled[0], "it never hung on its thread");
			helper.assertTrue(spider.isRemoved(), "nest spider still there: " + spider.phase());
			List<Spider> spiders = helper.getLevel().getEntitiesOfClass(Spider.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12.0),
					s -> s.getType() == EntityTypes.SPIDER);
			helper.assertTrue(spiders.size() == 1, "vanilla spiders: " + spiders.size());
			helper.assertTrue(!spiders.getFirst().isNoAi(), "the vanilla spider has no AI");
			Spider released = spiders.getFirst();
			helper.assertTrue(released.onGround(), "the released spider is still falling");
			helper.assertTrue(released.getHealth() == released.getMaxHealth(), "released spider hurt: " + released.getHealth() + "/" + released.getMaxHealth());
			helper.assertTrue(player.getVehicle() == null, "player held after a miss");
		});
	}

	/**
	 * A nest refills only back to the spiders it started with (its own batch: no other test's player near): one that dropped and is still alive counts, one that's
	 * gone frees its spot (owner bug: dozens of spiders under one nest).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:spider_refill", structure = ROOM, maxTicks = 300)
	public void aNestRefillsOnlyBackToItsStartingCount(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		NestSpider first = nest(helper);
		SpiderNest nest = level.getEntitiesOfClass(SpiderNest.class, helper.getBounds()).getFirst();
		java.util.function.IntSupplier alive = () -> level.getEntitiesOfClass(Spider.class, helper.getBounds(), Spider::isAlive).size();
		java.util.function.IntSupplier refillMany = () -> {
			int hung = 0;
			for (int i = 0; i < 20; i++) {
				hung += nest.refill(level) ? 1 : 0;
			}
			return hung;
		};
		// A nest first counts its spiders once everything round it is loaded: hold the chunks round it, wait for them
		net.minecraft.world.level.ChunkPos home = nest.chunkPosition();
		net.minecraft.world.level.ChunkPos.rangeClosed(home, 1).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper,
				() -> net.minecraft.world.level.ChunkPos.rangeClosed(home, 1).forEach(c -> level.setChunkForced(c.x(), c.z(), false)));
		int[] stage = {0};
		helper.onEachTick(() -> {
			if (stage[0] == 0 && io.github.bubba8587.bubbas_reworked_mobs.world.Absence.aroundLoaded(level, home)) {
				refillMany.getAsInt();
				helper.assertTrue(alive.getAsInt() == SpiderTuning.NEST_SLEEPERS_MIN,
						"a nest that started with one is kept at the least a nest starts with: " + alive.getAsInt() + "; players "
								+ level.players().stream().map(p -> p.getName().getString() + " " + p.position().subtract(nest.position())).toList());
				first.drop(null);
				stage[0] = 1;
			} else if (stage[0] == 1 && first.isRemoved()) {
				List<Spider> dropped = level.getEntitiesOfClass(Spider.class, helper.getBounds(), s -> s.getType() == EntityTypes.SPIDER);
				helper.assertTrue(dropped.size() == 1, "the dropped one isn't a vanilla spider: " + dropped.size());
				int hung = refillMany.getAsInt();
				helper.assertTrue(hung == 0 && alive.getAsInt() == SpiderTuning.NEST_SLEEPERS_MIN,
						"refilled past its start while the dropped one lives: " + hung + " hung, " + alive.getAsInt() + " alive");
				dropped.getFirst().discard();
				stage[0] = 2;
			} else if (stage[0] == 2) {
				int hung = refillMany.getAsInt();
				helper.assertTrue(hung == 1 && alive.getAsInt() == SpiderTuning.NEST_SLEEPERS_MIN,
						"a gone spider didn't free exactly one spot: " + hung + " hung, " + alive.getAsInt() + " alive");
				helper.succeed();
			}
		});
	}

	/**
	 * A player on the floor of its room, off to the side (out of reach of a drop, more than 12 blocks from the nest up
	 * on the ceiling), still keeps the nest from refilling (owner bug: nests refilled and dropped again all visit long).
	 */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 40)
	public void aNestDoesNotRefillWithAPlayerInItsRoom(GameTestHelper helper) {
		nest(helper);
		ServerLevel level = helper.getLevel();
		SpiderNest nest = level.getEntitiesOfClass(SpiderNest.class, helper.getBounds()).getFirst();
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 4.5 + 3.5);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(player.distanceTo(nest) > SpiderTuning.REFILL_QUIET_RADIUS, "the player should stand beyond the old 12-block check");
			for (int i = 0; i < 20; i++) {
				helper.assertFalse(nest.refill(level), "refilled with a player in its room");
			}
			helper.succeed();
		});
	}

	/**
	 * Damage from no one (suffocating, drowning, fire) doesn't make a sleeper drop: only a player below or an attacker
	 * does (owner bug: sleepers hung inside the rock suffocated and dropped on nobody).
	 */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 80)
	public void aSleeperHurtByNoOneStaysAsleep(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		helper.runAfterDelay(5, () -> spider.hurtServer(helper.getLevel(), helper.getLevel().damageSources().inWall(), 3.0F));
		helper.onEachTick(() -> {
			if (!spider.isRemoved() && !spider.sleeping()) {
				helper.fail("woke on tick " + helper.getTick() + ": " + spider.mind().history() + "; last damage " + spider.getLastDamageSource());
			}
		});
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(spider.getHealth() < spider.getMaxHealth(), "never hurt");
			helper.assertTrue(!spider.isRemoved() && spider.sleeping(), "gone or awake: " + (spider.isRemoved() ? "gone" : spider.phase().toString()));
			helper.succeed();
		});
	}

	/**
	 * A nest never hangs a sleeper inside the rock (owner bug: on a bumpy ceiling one in six spots was solid rock):
	 * none while every spot round it is stone, then one in the only spot left open.
	 */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 20)
	public void aNestOnlyHangsSleepersWhereTheyFit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				helper.setBlock(TOP.offset(dx, 0, dz), Blocks.STONE);
			}
		}
		SpiderNest nest = Spiders.SPIDER_NEST.create(level, EntitySpawnReason.STRUCTURE);
		Vec3 centre = helper.absoluteVec(Vec3.atCenterOf(TOP));
		nest.setPos(centre.x, centre.y, centre.z);
		level.addFreshEntity(nest);
		for (int seed = 0; seed < 20; seed++) {
			helper.assertTrue(SpiderNest.hang(level, nest, seed) == null, "hung a sleeper inside the rock (seed " + seed + ")");
		}
		helper.setBlock(TOP.east(), Blocks.AIR);
		NestSpider hung = SpiderNest.hang(level, nest, 7);
		helper.assertTrue(hung != null, "no sleeper in the one open spot");
		helper.assertTrue(hung.blockPosition().equals(helper.absolutePos(TOP.east())), "hung at " + hung.blockPosition() + ", not in the open spot "
				+ helper.absolutePos(TOP.east()));
		helper.succeed();
	}

	/** Hitting a spider that holds you loosens its grip, slowly; at 0 it lets go and becomes a vanilla spider. */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 400)
	public void hitsBreakTheGrip(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 4.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		// Tough enough not to die first: this measures the grip, not the kill (an axe kills a nest spider in two hits).
		spider.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500.0);
		spider.setHealth(500.0F);
		helper.runAfterDelay(40, () -> helper.assertTrue(spider.victim() == player, "not latched after 40 ticks: " + spider.phase()));
		// Full iron axe hits (9) every 22 ticks, an axe's attack speed: (6 + 3 x 9) x 1.5 x GRIP_HIT_FACTOR a hit against
		// a grip that keeps tightening. It takes many (owner: hard to break free), but it does let go.
		int[] hits = {0};
		helper.onEachTick(() -> {
			if (helper.getTick() > 40 && (helper.getTick() - 41) % 22 == 0 && !spider.isRemoved() && spider.victim() == player) {
				spider.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 9.0F);
				hits[0]++;
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(spider.isRemoved(), "still holding, grip " + spider.grip() + " after " + hits[0] + " hits; " + io.github.bubba8587.shared.test.Explain.entity(helper, spider));
			helper.assertTrue(player.getVehicle() == null, "player still held by " + io.github.bubba8587.shared.test.Explain.entity(helper, player.getVehicle()) + "; player " + io.github.bubba8587.shared.test.Explain.entity(helper, player));
			helper.assertTrue(hits[0] >= 3, "broke free too easily: " + hits[0] + " hits");
			helper.assertTrue(player.getY() > helper.absoluteVec(Vec3.ZERO).y + 5.0, "freed too low to matter: " + (player.getY() - helper.absoluteVec(Vec3.ZERO).y));
		});
	}

	/** A connected survival player under the nest (game mode changeable), cleaned up when the test ends. */
	private static ServerPlayer playerUnder(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.connected(helper, net.minecraft.world.level.GameType.SURVIVAL);
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 1.0, 4.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 600, 4));
		return player;
	}

	/** A player held on the thread who goes creative is let go within a second; the spider hangs, then turns vanilla. */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 300)
	public void heldPlayerGoingCreativeIsLetGo(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		ServerPlayer player = playerUnder(helper);
		long[] at = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(spider.victim() == player && player.getVehicle() == spider, "latches on: " + spider.mind()))
				.thenIdle(5)
				.thenExecute(() -> {
					player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(player.getVehicle() == null, "a creative player is still held: " + spider.mind()))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took <= 20, "let go within a second, took " + took);
					helper.assertTrue(spider.isRemoved() || spider.phase() == NestSpider.Phase.DANGLING, "it should dangle: " + spider.mind());
				})
				.thenSucceed();
	}

	/** A broken grip pushes the held player off the thread, and the push is sent to the player's own game (vanilla's knockback flag). */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 200)
	public void releasePushReachesTheHeldPlayer(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		ServerPlayer player = playerUnder(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(spider.victim() == player && player.getVehicle() == spider, "latches on: " + spider.mind()))
				.thenExecute(() -> {
					player.syncVelocity = false;
					((io.github.bubba8587.bubbas_reworked_mobs.test.mixin.NestSpiderInvoker) (Object) spider).brmTest$release(true);
					helper.assertTrue(player.getVehicle() == null, "still held after the release");
					Vec3 push = player.getDeltaMovement();
					helper.assertTrue(push.horizontalDistance() > SpiderTuning.RECOIL_SPEED * 0.99, "no push off the thread: " + push);
					helper.assertTrue(player.syncVelocity, "the push isn't sent to the player's own game");
				})
				.thenSucceed();
	}

	/** A cocooned player who goes creative drops out of the cocoon within a second. */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 400)
	public void cocoonedPlayerGoingCreativeIsLetOut(GameTestHelper helper) {
		NestSpider spider = nest(helper);
		ServerPlayer player = playerUnder(helper);
		long[] at = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(player.getVehicle() instanceof io.github.bubba8587.bubbas_reworked_mobs.spider.SilkCocoon,
						"cocooned: " + spider.mind()))
				.thenExecute(() -> {
					player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(player.getVehicle() == null, "a creative player is still cocooned"))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 20, "let out within a second, took " + (helper.getTick() - at[0])))
				.thenSucceed();
	}

	/** Worldgen: a nest of cobwebs with a brain and sleepers at the top of a tall room; none in a low one. */
	@GameTest(environment = SpiderGameTest.ENV, structure = ROOM, maxTicks = 20)
	public void nestsGenerateAtTheTopOfTallRooms(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos floor = helper.absolutePos(BlockPos.ZERO);
		BlockPos middle = helper.absolutePos(new BlockPos(4, 0, 4));
		int drop = SpiderNestFeature.findCeiling(level, middle.getX(), middle.getZ(), floor.getY() + 15, floor.getY() + 1, RandomSource.create(42));
		helper.assertTrue(drop >= SpiderTuning.NEST_MIN_DROP, "no nest found, drop " + drop);
		int webs = 0;
		for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 12, 0)), helper.absolutePos(new BlockPos(8, 14, 8)))) {
			if (level.getBlockState(pos).is(Blocks.COBWEB)) {
				webs++;
			}
		}
		helper.assertTrue(webs >= SpiderTuning.NEST_MIN_WEBS_ALIVE, "webs " + webs);
		AABB room = new AABB(floor).expandTowards(9, 16, 9);
		helper.assertTrue(level.getEntitiesOfClass(SpiderNest.class, room).size() == 1, "nest brains");
		int sleepers = level.getEntitiesOfClass(NestSpider.class, room, NestSpider::sleeping).size();
		helper.assertTrue(sleepers >= SpiderTuning.NEST_SLEEPERS_MIN, "sleepers " + sleepers);

		// A low room: put a ceiling at y 6 and search below it.
		for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 6, 0)), helper.absolutePos(new BlockPos(8, 6, 8)))) {
			level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
		}
		int low = SpiderNestFeature.findCeiling(level, middle.getX(), middle.getZ(), floor.getY() + 6, floor.getY() + 1, RandomSource.create(7));
		helper.assertTrue(low == Integer.MIN_VALUE, "nest in a low room, drop " + low);
		helper.succeed();
	}
}
