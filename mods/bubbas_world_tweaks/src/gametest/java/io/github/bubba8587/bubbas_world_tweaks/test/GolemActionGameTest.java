// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.SectionPos;
import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * Golem action tests (specs/mob-behavior.md "Checking"): a player breaks a golem's station mid-task, walls in its target, leashes
 * it or hits it, and the golem leaves the state it was in within that state's limit.
 */
public class GolemActionGameTest {
	/** Ticks of slack on top of a limit (rule: within its limit plus a second). */
	private static final int SECOND = 20;

	private static @Nullable BarrelBlockEntity barrelWithDiamonds(GameTestHelper helper) {
		for (int x = 0; x < 24; x++) {
			for (int z = 0; z < 24; z++) {
				for (int y = 0; y < 4; y++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BarrelBlockEntity barrel
							&& barrel.getItem(0).is(Items.DIAMOND) && barrel.getItem(0).getCount() == 64) {
						return barrel;
					}
				}
			}
		}
		return null;
	}

	private static void assertFullBarrel(GameTestHelper helper, @Nullable BarrelBlockEntity barrel, String where) {
		helper.assertTrue(barrel != null, "no barrel with the diamonds " + where);
		for (int i = 1; i < barrel.getContainerSize(); i++) {
			helper.assertTrue(barrel.getItem(i).is(Items.COBBLESTONE) && barrel.getItem(i).getCount() == 64, "slot " + i + " lost " + where);
		}
	}

	// --- Scuttler Golem ---

	/**
	 * The pickup's sculk is broken while it carries the barrel to a blocked drop-off: it brings the barrel back, can't put it on the
	 * pickup, and sets it down beside itself within its wait limit, every item still inside.
	 */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 2400)
	public void scuttlerSetsTheBarrelDownWhenThePickupSculkIsGone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = ScuttlerRouteGameTest.route(helper, true, true);
		long[] waitingSince = {-1};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the barrel"))
				.thenExecute(() -> {
					helper.setBlock(ScuttlerRouteGameTest.DROPOFF.above(), Blocks.BARREL);
					helper.setBlock(ScuttlerRouteGameTest.PICKUP.below(), Blocks.STONE);
				})
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerRouteGameTest.inTransit(helper, golem), "never dug in"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerRouteGameTest.live(helper, golem) != null, "did not come up at the drop-off"))
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerRouteGameTest.inTransit(helper, golem), "never headed back with the barrel"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = ScuttlerRouteGameTest.live(helper, golem);
					helper.assertTrue(g != null && g.isReturning() && g.isCarrying() && g.phase() == ScuttlerGolem.State.WAITING,
							"not waiting at the pickup it can't put the barrel back on");
					waitingSince[0] = helper.getTick();
				})
				.thenWaitUntil(() -> {
					ScuttlerGolem g = ScuttlerRouteGameTest.live(helper, golem);
					helper.assertTrue(g != null && !g.isCarrying(), "still carrying the barrel");
				})
				.thenExecute(() -> {
					long waited = helper.getTick() - waitingSince[0];
					helper.assertTrue(waited <= WorldTweaksTuning.SCUTTLER_RETURN_TICKS + SECOND, "set it down after " + waited + " ticks");
					ScuttlerGolem g = ScuttlerRouteGameTest.live(helper, golem);
					helper.assertTrue(g.phase() == ScuttlerGolem.State.IDLE && !g.isReturning(), "not resting after setting it down: " + g.phase());
					assertFullBarrel(helper, barrelWithDiamonds(helper), "after setting it down");
				})
				.thenSucceed();
	}

	/** It lifts the barrel and the drop-off's patch is covered before it digs in: it waits its limit, puts the barrel back, and leaves it until the patch is clear. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1500)
	public void scuttlerPutsTheBarrelBackWhenItCantSetOff(GameTestHelper helper) {
		ScuttlerGolem golem = ScuttlerRouteGameTest.route(helper, true, true);
		long[] waitingSince = {-1};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the barrel"))
				.thenExecute(() -> ScuttlerRouteGameTest.patch(helper, ScuttlerRouteGameTest.DROPOFF_PATCH.above(), Blocks.STONE))
				.thenWaitUntil(() -> {
					helper.assertTrue(golem.phase() == ScuttlerGolem.State.WAITING, "not waiting for a way to the drop-off");
					waitingSince[0] = helper.getTick();
				})
				.thenWaitUntil(() -> {
					helper.assertBlockPresent(Blocks.BARREL, ScuttlerRouteGameTest.PICKUP);
					helper.assertFalse(golem.isCarrying(), "still carrying");
				})
				.thenExecute(() -> {
					long took = helper.getTick() - waitingSince[0];
					helper.assertTrue(took <= WorldTweaksTuning.SCUTTLER_RETURN_TICKS + 10 * SECOND, "put it back after " + took + " ticks");
					assertFullBarrel(helper, helper.getBlockEntity(ScuttlerRouteGameTest.PICKUP, BarrelBlockEntity.class), "on the pickup");
					helper.assertFalse(ScuttlerRouteGameTest.inTransit(helper, golem), "dug in with nowhere to come up");
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertFalse(golem.isCarrying(), "lifted the barrel again while the drop-off patch is covered");
					ScuttlerRouteGameTest.patch(helper, ScuttlerRouteGameTest.DROPOFF_PATCH.above(), Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take it again once the patch was clear"))
				.thenSucceed();
	}

	/** Leashed with a barrel on its way to dig in: it stops and holds still with the barrel; let go, it carries on and digs in. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 900)
	public void scuttlerHoldsStillOnALead(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = ScuttlerRouteGameTest.route(helper, true, true);
		BlockPos fence = ScuttlerRouteGameTest.PICKUP.offset(2, 0, -2);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying() && golem.phase() == ScuttlerGolem.State.GOING, "not on its way with the barrel"))
				.thenExecute(() -> {
					helper.setBlock(fence, Blocks.OAK_FENCE);
					golem.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(level, helper.absolutePos(fence)), true);
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(golem.phase() == ScuttlerGolem.State.HELD, "not held on the lead: " + golem.phase()))
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertTrue(golem.phase() == ScuttlerGolem.State.HELD && golem.isCarrying(), "let go of the barrel or the hold");
					helper.assertFalse(ScuttlerRouteGameTest.inTransit(helper, golem), "dug in on a lead");
					golem.dropLeash();
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(golem.phase() != ScuttlerGolem.State.HELD, "still held after the lead came off"))
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerRouteGameTest.inTransit(helper, golem), "never carried on after the lead came off"))
				.thenExecute(() -> ScuttlerTransit.get(level).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** Saved and loaded mid-dig: it comes back as far under as it was, and finishes the dig in the time it had left. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 900)
	public void scuttlerResumesItsDigAfterAReload(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = ScuttlerRouteGameTest.route(helper, true, true);
		ScuttlerGolem[] copy = {null};
		long[] dueBy = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.phase() == ScuttlerGolem.State.SINKING && golem.sunk(0.0F) >= 0.4F, "never half sunk"))
				.thenExecute(() -> {
					float sunk = golem.sunk(0.0F);
					ScuttlerGolem loaded;
					try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(golem.problemPath(), LogUtils.getLogger())) {
						TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
						helper.assertTrue(golem.save(output), "golem not saved");
						golem.discard();
						loaded = (ScuttlerGolem) EntityType.loadEntityRecursive(output.buildResult(), level,
								new EntitySpawnRequest(EntitySpawnReason.LOAD, true), EntityProcessor.NOP);
					}
					helper.assertTrue(loaded != null && loaded.phase() == ScuttlerGolem.State.SINKING, "not sinking after the reload");
					helper.assertTrue(Math.abs(loaded.sunk(0.0F) - sunk) < 0.01F, "reloaded " + loaded.sunk(0.0F) + " sunk, was " + sunk);
					level.addFreshEntity(loaded);
					copy[0] = loaded;
					dueBy[0] = helper.getTick() + Math.round((1.0F - sunk) * WorldTweaksTuning.SCUTTLER_SINK_TICKS) + SECOND;
				})
				.thenWaitUntil(() -> helper.assertTrue(ScuttlerRouteGameTest.inTransit(helper, copy[0]), "never finished the dig"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getTick() <= dueBy[0], "dug in again from the start (" + helper.getTick() + " > " + dueBy[0] + ")");
					ScuttlerTransit.get(level).forget(copy[0].getUUID());
				})
				.thenSucceed();
	}

	// --- Stoker Golem ---

	private static final BlockPos STOKER_CHEST = new BlockPos(2, 1, 2);
	private static final BlockPos STOKER_FURNACE = new BlockPos(14, 1, 2);

	private static StokerGolem stokerSite(GameTestHelper helper, ItemStack... items) {
		ScuttlerRouteGameTest.floor(helper);
		helper.setBlock(STOKER_CHEST, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(STOKER_CHEST, ChestBlockEntity.class);
		for (int i = 0; i < items.length; i++) {
			chest.setItem(i, items[i]);
		}
		helper.setBlock(STOKER_FURNACE, Blocks.FURNACE);
		StokerGolem golem = helper.spawn(StokerGolems.STOKER_GOLEM, new BlockPos(14, 1, 10));
		golem.setWorkRange(16);
		golem.setHomeTo(helper.absolutePos(new BlockPos(14, 1, 10)), 4);
		return golem;
	}

	private static boolean headingFor(GameTestHelper helper, StokerGolem golem, BlockPos rel) {
		StokerWork.Task task = golem.task();
		return task != null && task.pos().equals(helper.absolutePos(rel));
	}

	/** Its chest is broken while it walks to it: it gives up at once (well inside its trip limit), shrugs, and doesn't walk there again. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 900)
	public void stokerGivesUpWhenItsChestIsRemoved(GameTestHelper helper) {
		StokerGolem golem = stokerSite(helper, new ItemStack(Items.RAW_IRON, 4), new ItemStack(Items.COAL));
		long[] removedAt = {-1};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.state() == StokerGolem.State.GOING && headingFor(helper, golem, STOKER_CHEST)
						&& golem.position().distanceTo(helper.absoluteVec(Vec3.atCenterOf(STOKER_CHEST))) > 3.0, "not walking to the chest"))
				.thenExecute(() -> {
					helper.setBlock(STOKER_CHEST, Blocks.AIR);
					removedAt[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(golem.state() != StokerGolem.State.GOING, "still walking to a chest that's gone"))
				.thenExecute(() -> {
					long took = helper.getTick() - removedAt[0];
					helper.assertTrue(took <= SECOND, "gave up after " + took + " ticks");
					helper.assertTrue(golem.state() == StokerGolem.State.GIVING_UP && golem.task() == null, "not giving up: " + golem.state());
				})
				.thenIdle(WorldTweaksTuning.STOKER_GIVE_UP_TICKS + 40)
				.thenExecute(() -> {
					helper.assertFalse(headingFor(helper, golem, STOKER_CHEST), "heading for the chest spot again");
					helper.assertTrue(golem.state() == StokerGolem.State.IDLE, "not resting with nothing to do: " + golem.state());
				})
				.thenSucceed();
	}

	/** Its furnace is broken while it carries raw iron to it: it keeps the stack and puts it back in the chest. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 1200)
	public void stokerKeepsTheStackWhenItsFurnaceIsRemoved(GameTestHelper helper) {
		StokerGolem golem = stokerSite(helper, new ItemStack(Items.RAW_IRON, 4), new ItemStack(Items.COAL));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.getMainHandItem().is(Items.RAW_IRON) && headingFor(helper, golem, STOKER_FURNACE)
						&& golem.state() == StokerGolem.State.GOING, "not carrying raw iron to the furnace"))
				.thenExecute(() -> helper.setBlock(STOKER_FURNACE, Blocks.AIR))
				.thenWaitUntil(() -> helper.assertTrue(golem.state() != StokerGolem.State.GOING || !headingFor(helper, golem, STOKER_FURNACE),
						"still walking to a furnace that's gone"))
				.thenWaitUntil(() -> {
					ChestBlockEntity chest = helper.getBlockEntity(STOKER_CHEST, ChestBlockEntity.class);
					helper.assertTrue(chest.countItem(Items.RAW_IRON) == 4 && golem.getMainHandItem().isEmpty(), "raw iron not back in the chest");
				})
				.thenSucceed();
	}

	// --- Amethyst Golem ---

	/** Its jukebox is walled in: it can't path to the top, lets the jukebox go within its tries, and doesn't take it back for a while. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 900)
	public void amethystLetsGoOfAWalledInJukebox(GameTestHelper helper) {
		ScuttlerRouteGameTest.floor(helper);
		BlockPos jukebox = new BlockPos(12, 1, 12);
		helper.setBlock(jukebox, Blocks.JUKEBOX);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = 1; y <= 3; y++) {
					if (dx != 0 || dz != 0) {
						helper.setBlock(jukebox.offset(dx, y - 1, dz), Blocks.GLASS);
					}
				}
			}
		}
		helper.setBlock(jukebox.above(2), Blocks.GLASS);
		AmethystGolem golem = helper.spawn(AmethystGolems.AMETHYST_GOLEM, new BlockPos(4, 1, 4));
		long[] claimedAt = {-1};
		helper.startSequence()
				.thenExecute(() -> golem.checkJukebox(helper.getLevel()))
				.thenWaitUntil(() -> {
					helper.assertTrue(helper.absolutePos(jukebox).equals(golem.jukebox()), "never claimed the jukebox");
					claimedAt[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(golem.jukebox() == null, "still holding a jukebox it can't reach"))
				.thenExecute(() -> {
					long took = helper.getTick() - claimedAt[0];
					int limit = WorldTweaksTuning.GOLEM_PATH_TRIES * 20 + SECOND;
					helper.assertTrue(took <= limit, "let go after " + took + " ticks (limit " + limit + ")");
					helper.assertTrue(golem.state() == AmethystGolem.State.IDLE, "not idle after letting go: " + golem.state());
					golem.checkJukebox(helper.getLevel());
					helper.assertTrue(golem.jukebox() == null, "took the walled-in jukebox straight back");
				})
				.thenSucceed();
	}

	/** A jukebox the POI data doesn't list (as one placed before the mod was installed) is found once its chunk loads. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 100)
	public void amethystFindsAJukeboxFromBeforeTheMod(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerRouteGameTest.floor(helper);
		BlockPos jukebox = helper.absolutePos(new BlockPos(8, 1, 8));
		helper.setBlock(new BlockPos(8, 1, 8), Blocks.JUKEBOX);
		PoiManager poi = level.getPoiManager();
		poi.remove(jukebox);
		AmethystGolem golem = helper.spawn(AmethystGolems.AMETHYST_GOLEM, new BlockPos(4, 1, 4));
		golem.checkJukebox(level);
		helper.assertTrue(golem.jukebox() == null, "claimed a jukebox the POI data doesn't list");
		poi.checkConsistencyWithBlocks(SectionPos.of(jukebox), level.getChunkAt(jukebox).getSection(level.getSectionIndex(jukebox.getY())));
		golem.checkJukebox(level);
		helper.assertTrue(jukebox.equals(golem.jukebox()), "chunk load didn't index the jukebox: claimed " + golem.jukebox());
		helper.succeed();
	}

	// --- Every golem ---

	/** Hit by a player: each golem stops and looks within a second, runs, and is back to its own business within its limit. */
	@GameTest(structure = DeepseaTestPieces.YARD, maxTicks = 400)
	public void golemsAreStartledWhenHit(GameTestHelper helper) {
		ScuttlerRouteGameTest.floor(helper);
		ServerLevel level = helper.getLevel();
		ScuttlerGolem scuttler = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, new BlockPos(4, 1, 4));
		StokerGolem stoker = helper.spawn(StokerGolems.STOKER_GOLEM, new BlockPos(12, 1, 4));
		stoker.setWorkRange(2);
		AmethystGolem amethyst = helper.spawn(AmethystGolems.AMETHYST_GOLEM, new BlockPos(20, 1, 4));
		TetherGolem tether = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(12, 2, 20));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 stand = helper.absoluteVec(new Vec3(12.5, 1.0, 14.5));
		player.snapTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					scuttler.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
					stoker.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
					amethyst.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
					tether.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
				})
				.thenExecuteAfter(1, () -> {
					helper.assertTrue(scuttler.phase() == ScuttlerGolem.State.STARTLED, "scuttler not startled: " + scuttler.phase());
					helper.assertTrue(stoker.state() == StokerGolem.State.STARTLED, "stoker not startled: " + stoker.state());
					helper.assertTrue(amethyst.state() == AmethystGolem.State.STARTLED, "amethyst golem not startled: " + amethyst.state());
					helper.assertTrue(tether.state() == TetherGolem.State.STARTLED, "tether golem not startled: " + tether.state());
				})
				.thenIdle(WorldTweaksTuning.GOLEM_STARTLED_TICKS + SECOND)
				.thenExecute(() -> {
					helper.assertTrue(scuttler.phase() != ScuttlerGolem.State.STARTLED, "scuttler still startled");
					helper.assertTrue(stoker.state() != StokerGolem.State.STARTLED, "stoker still startled");
					helper.assertTrue(amethyst.state() != AmethystGolem.State.STARTLED, "amethyst golem still startled");
					helper.assertTrue(tether.state() == TetherGolem.State.PARKED, "tether golem should park again: " + tether.state());
				})
				.thenSucceed();
	}
}
