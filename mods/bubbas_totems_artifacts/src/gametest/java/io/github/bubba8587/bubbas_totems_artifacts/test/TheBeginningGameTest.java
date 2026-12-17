// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.ApparitionSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningGates;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningPatterns;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Server game tests for The Beginning dimension, 14-rune gates, progression state, and Apparitions. */
public class TheBeginningGameTest {
	/** Core smoke test (wired in BubbasTotemsArtifactsCoreGameTest): 14-rune gate ignites and collapses. */
	public void fourteenRuneGateIgnitesAndCollapses(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 4));
		int[] pattern = BeginningPatterns.pattern(level.getServer().overworld().getSeed(), level.dimension().identifier());

		// Build 4x5 stone frame (any carvable full blocks work)
		var frame = BeginningPatterns.framePositions(origin, Direction.Axis.X);
		for (BlockPos fp : frame) {
			level.setBlock(fp, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
		}
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, Direction.Axis.X)) {
			level.setBlock(ip, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		// Carve all 14 runes on the south face
		for (int i = 0; i < frame.size(); i++) {
			Runes.set(level, frame.get(i), Direction.SOUTH, pattern[i]);
			BeginningGates.onRuneCarved(level, null, frame.get(i), Direction.SOUTH);
		}

		// All 6 interior blocks must be lit Beginning Portal blocks
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, Direction.Axis.X)) {
			BlockState s = level.getBlockState(ip);
			if (!s.is(ModBlocks.BEGINNING_PORTAL)) {
				helper.fail(Component.literal("Expected Beginning Portal at " + ip + ", found " + s));
				return;
			}
		}

		// Breaking one frame block must collapse the portal
		level.setBlock(frame.getFirst(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		BeginningGates.collapseBrokenPortalsNear(level, frame.getFirst());
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, Direction.Axis.X)) {
			if (!level.getBlockState(ip).isAir()) {
				helper.fail(Component.literal("Expected portal to collapse at " + ip));
				return;
			}
		}
		helper.succeed();
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 80)
	public void progressionStateAndApparitions(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BeginningState state = BeginningState.get(level.getServer());

		// 1. Double-back progression state: reveal -> link -> allAvailableDimensionsLinked
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.OVERWORLD_ID, new BlockPos(0, 70, 0));
		if (!state.isRevealed(BeginningTuning.OVERWORLD_ID) || !state.isLinked(BeginningTuning.OVERWORLD_ID)) {
			helper.fail(Component.literal("Overworld should be revealed and linked"));
			return;
		}
		BeginningSanctuary.onDimensionVisited(level.getServer(), BeginningTuning.NETHER_ID);
		if (!state.isRevealed(BeginningTuning.NETHER_ID) || state.isLinked(BeginningTuning.NETHER_ID)) {
			helper.fail(Component.literal("Nether should be revealed only (not linked) after first visit"));
			return;
		}
		if (state.allAvailableDimensionsLinked()) {
			helper.fail(Component.literal("Should not report all dimensions linked before Nether and End are linked"));
			return;
		}
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.NETHER_ID, new BlockPos(10, 64, 10));
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.END_ID, new BlockPos(20, 64, 20));
		if (!state.allAvailableDimensionsLinked()) {
			helper.fail(Component.literal("All available dimensions should be linked now"));
			return;
		}

		// 2. If running on a server with datapack dimensions loaded, also check the live sanctuary & Finality
		ServerLevel beginning = BeginningSanctuary.level(level.getServer());
		if (beginning != null) {
			BeginningSanctuary.ensureReady(beginning);
			for (var plinth : BeginningSanctuaryBuilder.PLINTHS) {
				beginning.setBlock(plinth.statuePos(), TotemStatueBlock.stateFor(plinth.type()), Block.UPDATE_ALL);
				BeginningSanctuary.onStatuePlaced(beginning, plinth.statuePos(), plinth.type());
			}
			beginning.setBlock(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), Block.UPDATE_ALL);
			BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemType.BEGINNING);
			BlockState finalityStatue = beginning.getBlockState(BeginningSanctuaryBuilder.FINALITY_STATUE);
			if (!finalityStatue.is(ModBlocks.TOTEM_STATUE) || TotemStatueBlock.type(finalityStatue) != TotemType.UNENDING) {
				helper.fail(Component.literal("Expected Totem of Unending statue on Finality Island"));
				return;
			}
		}

		// 3. Gem-Armored Apparition spawns with socketed Infused Gems and drops nothing
		Mob apparition = ApparitionSpawner.spawnAt(level, helper.absolutePos(new BlockPos(5, 2, 5)), null);
		if (apparition == null || !ApparitionSpawner.isApparition(apparition)) {
			helper.fail(Component.literal("Failed to spawn Apparition"));
			return;
		}
		ItemStack chest = apparition.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.isEmpty() || Sockets.gems(chest).size() == 0) {
			helper.fail(Component.literal("Apparition chestplate should be socketed with Infused Gems"));
			return;
		}
		if (apparition.shouldDropExperience()) {
			helper.fail(Component.literal("Apparition should drop no experience"));
			return;
		}
		apparition.discard();
		helper.succeed();
	}
}
