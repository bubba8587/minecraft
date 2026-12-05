// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;

/** Server GameTests for The Glimmer: Allay transform, open-space scoring, 3-stage light ramp, park, and fear. */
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

	@GameTest(maxTicks = 80)
	public void aFrightenedGlimmerFliesAwayFromWhatFrightensIt(GameTestHelper helper) {
		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, new BlockPos(2, 4, 2));
		var creeper = helper.spawn(net.minecraft.world.entity.EntityTypes.CREEPER, new BlockPos(4, 2, 2));
		creeper.setNoAi(true);
		double start = glimmer.distanceTo(creeper);
		helper.runAfterDelay(45, () -> {
			double now = glimmer.distanceTo(creeper);
			helper.assertTrue(now > start + 2.0, "frightened in open air it should fly away from the creeper, went from " + start + " to " + now);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void aCreeperBehindAWallDoesNotFrightenIt(GameTestHelper helper) {
		for (int y = 1; y <= 4; y++) {
			for (int z = 0; z <= 4; z++) {
				helper.setBlock(new BlockPos(2, y, z), Blocks.STONE);
			}
		}
		GlimmerEntity glimmer = helper.spawn(Glimmers.GLIMMER, new BlockPos(0, 2, 2));
		var creeper = helper.spawn(net.minecraft.world.entity.EntityTypes.CREEPER, new BlockPos(4, 2, 2));
		creeper.setNoAi(true);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(glimmer.distanceTo(creeper) < io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.GLIMMER_FEAR_RADIUS, "the creeper should be within its fear radius");
			helper.assertTrue(glimmer.state() != GlimmerEntity.State.SPOOKED, "a creeper it cannot see should not frighten it");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void settledGlimmerRampsLightTo15AndClearsWhenSpooked(GameTestHelper helper) {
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
					// Unpark and spawn a Creeper nearby -> should spook and clear the light block
					glimmer.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
					helper.spawn(EntityTypes.CREEPER, new BlockPos(3, 2, 2));
				}
				helper.assertTrue(false, "waiting for Glimmer to ramp to stage 3 / light 15 (stage=" + glimmer.lightStage() + ")");
			}
			helper.assertTrue(glimmer.state() == GlimmerEntity.State.SPOOKED, "Creeper should spook unparked Glimmer, state=" + glimmer.state());
			helper.assertTrue(glimmer.lightStage() == 0, "spooked Glimmer should fade to stage 0");
			helper.assertTrue(level.getBlockState(litSpot[0]).isAir(), "spooked Glimmer should clear its light block");
		});
	}
}
