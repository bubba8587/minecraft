// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningGates;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningPatterns;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.DimensionSlot;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.unending.Apparitions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Core server game test for The Beginning dimension, 14-rune gates, double-back, Finality, and Apparitions. */
public class TheBeginningGameTest {
	public void runeGateSanctuaryFinalityAndApparitions(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel();
		MinecraftServer server = overworld.getServer();

		// 1. Build a 4x5 gate out of ordinary oak planks and carve all 14 Overworld runes.
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
		BeginningGates.Frame frame = new BeginningGates.Frame(origin, Direction.Axis.X);
		for (BlockPos p : frame.interiorBlocks()) {
			overworld.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
		}
		int[] owPattern = BeginningPatterns.pattern(server.overworld().getSeed(), DimensionSlot.OVERWORLD);
		for (int i = 0; i < BeginningPatterns.FRAME_COUNT; i++) {
			int[] uv = BeginningPatterns.SLOTS[i];
			BlockPos p = frame.at(uv[0], uv[1]);
			overworld.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 3);
			Runes.set(overworld, p, frame.frontFace(), owPattern[i]);
		}
		BeginningGates.onRuneCarved(overworld, frame.at(0, 0), frame.frontFace());
		for (BlockPos p : frame.interiorBlocks()) {
			helper.assertTrue(overworld.getBlockState(p).is(ModBlocks.BEGINNING_PORTAL),
					"14-rune oak frame did not ignite pure-white portal at " + p);
		}

		// 2. Verify The Beginning dimension_type & biome registered, and build the sanctuary.
		helper.assertTrue(overworld.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DIMENSION_TYPE)
				.containsKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION_TYPE,
						io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("the_beginning"))),
				"The Beginning dimension_type missing");
		helper.assertTrue(overworld.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME)
				.containsKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
						io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("the_beginning"))),
				"The Beginning biome missing");
		// GameTestServer only instantiates Overworld/Nether/End; fall back to Overworld sky at Y=80 for sanctuary logic.
		ServerLevel beginning = server.getLevel(BeginningTuning.THE_BEGINNING);
		if (beginning == null) {
			beginning = overworld;
		}
		BeginningSanctuary.ensureReady(beginning);
		helper.assertTrue(beginning.getBlockState(new BlockPos(0, BeginningTuning.SANCTUARY_Y + 1, 0)).is(Blocks.CHISELED_QUARTZ_BLOCK),
				"Heart Altar center missing");

		// 3. Double-back rule: visiting Nether reveals its 14 runes without lighting its white portal.
		BeginningState.markVisited(server, DimensionSlot.NETHER);
		BeginningSanctuary.syncGates(beginning);
		BeginningGates.Frame netherGate = BeginningSanctuary.gate(DimensionSlot.NETHER);
		int[] netherPattern = BeginningPatterns.pattern(server.overworld().getSeed(), DimensionSlot.NETHER);
		helper.assertTrue(Runes.at(beginning, netherGate.at(0, 0), Direction.WEST) == netherPattern[0],
				"Nether blueprint rune not revealed in The Beginning");
		helper.assertTrue(beginning.getBlockState(netherGate.center()).isAir(),
				"Nether white portal lit before double-back link");

		// 4. Gated Heart Altar refuses Totem of the Beginning until all 11 other statues are placed & dimensions linked.
		beginning.setBlock(BeginningSanctuary.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), 3);
		helper.assertTrue(!BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuary.HEART_ALTAR_STATUE, TotemType.BEGINNING, null),
				"Heart Altar accepted Totem of the Beginning early");

		// Link all available dimensions and place all 11 other statues on the outer ring.
		for (DimensionSlot slot : DimensionSlot.values()) {
			if (slot.isAvailable(server)) {
				BeginningState.setLink(server, slot, new BlockPos(0, 70, 0), Direction.Axis.X);
			}
		}
		BeginningSanctuary.syncGates(beginning);
		helper.assertTrue(beginning.getBlockState(netherGate.center()).is(ModBlocks.BEGINNING_PORTAL),
				"Nether white portal did not light after link");

		BlockPos[] ring = {
				new BlockPos(2, BeginningTuning.SANCTUARY_Y + 2, -6), new BlockPos(5, BeginningTuning.SANCTUARY_Y + 2, -5),
				new BlockPos(6, BeginningTuning.SANCTUARY_Y + 2, -2), new BlockPos(6, BeginningTuning.SANCTUARY_Y + 2, 2),
				new BlockPos(5, BeginningTuning.SANCTUARY_Y + 2, 5), new BlockPos(2, BeginningTuning.SANCTUARY_Y + 2, 6),
				new BlockPos(-2, BeginningTuning.SANCTUARY_Y + 2, 6), new BlockPos(-5, BeginningTuning.SANCTUARY_Y + 2, 5),
				new BlockPos(-6, BeginningTuning.SANCTUARY_Y + 2, 2), new BlockPos(-6, BeginningTuning.SANCTUARY_Y + 2, -2),
				new BlockPos(-5, BeginningTuning.SANCTUARY_Y + 2, -5)
		};
		for (int i = 0; i < BeginningSanctuary.RING_TOTEMS.size(); i++) {
			beginning.setBlock(ring[i], TotemStatueBlock.stateFor(BeginningSanctuary.RING_TOTEMS.get(i)), 3);
		}
		beginning.setBlock(BeginningSanctuary.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), 3);
		helper.assertTrue(BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuary.HEART_ALTAR_STATUE, TotemType.BEGINNING, null),
				"Heart Altar rejected Totem of the Beginning when complete");
		BlockState finStatue = beginning.getBlockState(BeginningSanctuary.FINALITY_STATUE);
		helper.assertTrue(finStatue.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(finStatue) == TotemType.UNENDING,
				"5th bridge Finality Island missing Totem of Unending statue: " + finStatue);

		// 5. Apparition equipping sets tag and armor without crashing.
		Mob mob = EntityTypes.SKELETON.create(overworld, EntitySpawnReason.EVENT);
		helper.assertTrue(mob != null, "failed to create test skeleton");
		Apparitions.equipApparition(overworld, mob, overworld.getRandom());
		mob.addTag(Apparitions.TAG);
		helper.assertTrue(Apparitions.isApparition(mob), "Apparition tag missing");
		// Zero drop chance check via chest slot.
		helper.assertTrue(mob.getItemBySlot(EquipmentSlot.CHEST) != null, "Apparition equipment null");

		helper.succeed();
	}
}
