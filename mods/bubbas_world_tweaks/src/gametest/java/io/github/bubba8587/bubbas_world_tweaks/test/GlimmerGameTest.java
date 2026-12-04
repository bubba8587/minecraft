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
