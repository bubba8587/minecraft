// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerLights;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Server GameTests for The Glimmer: Allay transform, open-space scoring, 3-stage light ramp, park, and spacing. */
public class GlimmerGameTest {

	@GameTest(maxTicks = 40)
	public void allayTransformsIntoGlimmer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Allay allay = helper.spawn(EntityTypes.ALLAY, new BlockPos(2, 2, 2));
		GlimmerEntity glimmer = Glimmers.transformAllay(level, allay, player);
		helper.assertTrue(glimmer != null && glimmer.isAlive(), "expected Glimmer entity");
		helper.assertTrue(!allay.isAlive(), "original Allay should be replaced");
		helper.assertTrue(player.getUUID().equals(glimmer.ownerUuid()), "Glimmer should bind to owner");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void openDarkSpaceOutscoresTightCorner(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Build a 2-wall corner at (0,2,0)
		helper.setBlock(new BlockPos(0, 2, 1), Blocks.STONE);
		helper.setBlock(new BlockPos(1, 2, 0), Blocks.STONE);
		helper.setBlock(new BlockPos(0, 3, 0), Blocks.STONE);

		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 2, 2));
		Vec3 origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
		double cornerScore = glimmer.scoreSpot(level, helper.absolutePos(new BlockPos(0, 2, 0)), origin);
		double openScore = glimmer.scoreSpot(level, helper.absolutePos(new BlockPos(3, 2, 3)), origin);
		helper.assertTrue(openScore > cornerScore,
				"open dark spot (" + openScore + ") should outscore tight corner (" + cornerScore + ")");
		helper.succeed();
	}

	@GameTest(maxTicks = 240)
	public void searchesRoundItsSpotThenSettlesAndKeepsItsLightWhenToldToStay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 2, 2));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 1, 3))));
		glimmer.setOwner(player.getUUID());
		BlockPos spot = helper.absolutePos(new BlockPos(2, 3, 2));
		glimmer.settleAt(spot);
		helper.assertTrue(glimmer.state() == GlimmerEntity.State.APPROACHING, "sent to a spot it should fly to it first");
		int[] searched = {0};
		double[] farthest = {0.0};
		boolean[] parked = {false};
		helper.succeedWhen(() -> {
			if (glimmer.state() == GlimmerEntity.State.SEARCHING) {
				searched[0]++;
				farthest[0] = Math.max(farthest[0], glimmer.position().distanceTo(Vec3.atCenterOf(spot)));
				helper.assertTrue(glimmer.lightStage() == 0 && glimmer.litPos() == null, "a searching Glimmer should not be lit yet");
			}
			helper.assertTrue(glimmer.state() != GlimmerEntity.State.FOLLOWING, "it should not give its spot up");
			helper.assertTrue(glimmer.lightStage() == 3 && level.getBlockState(spot).is(Blocks.LIGHT), "waiting to settle and reach full light, state=" + glimmer.state());
			helper.assertTrue(farthest[0] > 0.6, "it should have flitted round its spot before settling, farthest=" + farthest[0]);
			helper.assertTrue(searched[0] >= io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.GLIMMER_FLIT_MIN_TICKS - 1, "its whole search should happen at the spot, searched for " + searched[0]);
			helper.assertTrue(glimmer.position().distanceTo(new Vec3(spot.getX() + 0.5, spot.getY() + 0.25, spot.getZ() + 0.5)) < 0.5, "settled, it should be on its spot");
			if (!parked[0]) {
				parked[0] = true;
				glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			}
			helper.assertTrue(glimmer.state() == GlimmerEntity.State.PARKED, "right-click should tell a settled Glimmer to stay");
			helper.assertTrue(glimmer.lightStage() == 3 && level.getBlockState(spot).is(Blocks.LIGHT)
					&& level.getBlockState(spot).getValue(LightBlock.LEVEL) == 15, "told to stay, it should keep its full light");
		});
	}

	@GameTest(environment = "bubbas_world_tweaks-test:night", maxTicks = 200)
	public void aGlimmerStillLooksForASpotBesideAnotherGlimmersLight(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		GlimmerEntity first = helper.spawn(Glimmers.GLIMMER, new BlockPos(1, 2, 1));
		first.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		GlimmerEntity[] second = {null};
		helper.succeedWhen(() -> {
			helper.assertTrue(first.lightStage() == 3 && first.litPos() != null, "waiting for the first Glimmer to light up");
			if (second[0] == null) {
				second[0] = helper.spawn(Glimmers.GLIMMER, new BlockPos(3, 2, 3));
			}
			helper.assertTrue(level.getMaxLocalRawBrightness(second[0].blockPosition()) > io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.GLIMMER_DARK_LIGHT
					|| second[0].state() != GlimmerEntity.State.FOLLOWING, "the second Glimmer should be standing in the first's light");
			helper.assertTrue(second[0].state() != GlimmerEntity.State.FOLLOWING && second[0].targetPos() != null,
					"in another Glimmer's light it should still look for a spot, state=" + second[0].state());
			double spacing = io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.GLIMMER_SPOT_SPACING;
			helper.assertTrue(second[0].targetPos().distSqr(first.litPos()) >= spacing * spacing, "and pick one away from the first's");
		});
	}

	@GameTest(maxTicks = 20)
	public void twoGlimmersNeverPickSpotsNearEachOther(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GlimmerEntity first = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 2, 2));
		GlimmerEntity second = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 2, 3));
		Vec3 origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2)));
		BlockPos alone = second.findBestSettleSpot(level, origin);
		helper.assertTrue(alone != null, "there should be a spot to pick");
		first.settleAt(alone);
		BlockPos shared = second.findBestSettleSpot(level, origin);
		double spacing = io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.GLIMMER_SPOT_SPACING;
		helper.assertTrue(shared != null && shared.distSqr(alone) >= spacing * spacing,
				"the second Glimmer should pick a spot at least " + spacing + " blocks from the first's " + alone + ", picked " + shared);
		helper.succeed();
	}

	@GameTest(maxTicks = 120)
	public void settledGlimmerRampsLightTo15AndClearsWhenToldToFollow(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 2, 2));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		// Right-click to park so it immediately ramps 1 -> 2 -> 3 (light 5 -> 10 -> 15)
		glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertTrue(glimmer.state() == GlimmerEntity.State.PARKED, "right-click should park Glimmer");

		boolean[] reachedMax = {false};
		BlockPos[] litSpot = {null};
		helper.succeedWhen(() -> {
			if (!reachedMax[0]) {
				BlockPos lp = glimmer.litPos();
				if (glimmer.lightStage() == 3 && lp != null
						&& level.getBlockState(lp).is(Blocks.LIGHT)
						&& level.getBlockState(lp).getValue(LightBlock.LEVEL) == 15) {
					reachedMax[0] = true;
					litSpot[0] = lp;
					// Told to follow again, its light goes out
					glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
				}
				helper.assertTrue(false, "waiting for Glimmer to ramp to stage 3 / light 15 (stage=" + glimmer.lightStage() + ")");
			}
			helper.assertTrue(glimmer.state() == GlimmerEntity.State.FOLLOWING, "right-click again should send it following, state=" + glimmer.state());
			helper.assertTrue(glimmer.lightStage() == 0, "a following Glimmer should fade to stage 0");
			helper.assertTrue(level.getBlockState(litSpot[0]).isAir(), "a following Glimmer should clear its light block");
		});
	}

	@GameTest(maxTicks = 120)
	public void aGlimmerThatChangesDimensionPutsOutItsOldLightAndForgetsItsSpot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 2, 2));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		BlockPos[] lit = {null};
		String[] arrived = {null};
		helper.succeedWhen(() -> {
			if (lit[0] == null) {
				BlockPos at = glimmer.litPos();
				helper.assertTrue(glimmer.lightStage() == 3 && at != null && level.getBlockState(at).is(Blocks.LIGHT), "waiting for full light");
				lit[0] = at;
				ServerLevel nether = level.getServer().getLevel(Level.NETHER);
				helper.assertTrue(nether != null, "the test server should have a Nether");
				Entity copy = glimmer.teleport(new TeleportTransition(nether, new Vec3(0.5, 100.0, 0.5), Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING));
				if (copy instanceof GlimmerEntity g) {
					arrived[0] = "lit=" + g.litPos() + " target=" + g.targetPos() + " state=" + g.state() + " stage=" + g.lightStage();
					g.discard();
				}
			}
			helper.assertTrue(arrived[0] != null, "the Glimmer should arrive in the Nether");
			helper.assertTrue(!level.getBlockState(lit[0]).is(Blocks.LIGHT), "its light should go out in the Overworld");
			helper.assertTrue(arrived[0].equals("lit=null target=null state=FOLLOWING stage=0"),
					"in the Nether it should follow again, unlit, with no Overworld light or spot, " + arrived[0]);
		});
	}

	/** A light let go of in an unloaded chunk is not loaded to clear: it goes out the next time its chunk loads. */
	@GameTest(maxTicks = 200)
	public void aLightLetGoOfInAnUnloadedChunkGoesOutWhenItLoads(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = new BlockPos(1_000_000, 100, 1_000_000);
		int cx = far.getX() >> 4;
		int cz = far.getZ() >> 4;
		helper.assertTrue(!level.isLoaded(far), "the far spot should start unloaded");
		GlimmerLights.putOut(level, far);
		helper.assertTrue(!level.isLoaded(far), "putting a light out should not load its chunk");
		helper.assertTrue(GlimmerLights.get(level).isPending(far), "a light in an unloaded chunk should wait for it to load");
		level.setChunkForced(cx, cz, true);
		level.getChunk(cx, cz);
		level.setBlockAndUpdate(far, Blocks.LIGHT.defaultBlockState());
		helper.succeedWhen(() -> {
			helper.assertTrue(!level.getBlockState(far).is(Blocks.LIGHT), "the light should go out once its chunk is loaded");
			helper.assertTrue(!GlimmerLights.get(level).isPending(far), "the light should no longer be waiting");
			level.setChunkForced(cx, cz, false);
		});
	}

	/** A Glimmer lights only air or its own light: a waterlogged or player-placed light block is left as it was. */
	@GameTest(maxTicks = 120)
	public void aGlimmerNeverTakesOverALightItDidNotPlace(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos spot = new BlockPos(2, 2, 2);
		BlockState placed = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 3).setValue(LightBlock.WATERLOGGED, true);
		helper.setBlock(spot, placed);
		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, spot);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(helper.getBlockState(spot).equals(placed), "the player's waterlogged light should be untouched, is " + helper.getBlockState(spot));
			glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(helper.getBlockState(spot).equals(placed), "following again, it should not clear the player's light");
				helper.succeed();
			});
		});
	}
}
