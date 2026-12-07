// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueEffects;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/**
 * The Totem of the Beginning in a beacon and as a statue: one rhythm window's pulse reverts part of a dug-out hole.
 * Milestone. Each source is called at its real interval (a beacon every 80 ticks, a statue every 20) for a whole
 * window, so it pulses exactly once, as in play.
 */
public class BeginningAreaGameTest {
	private static final String FIELD = TestSupport.FIELD;

	/** Beacon: one pulse reverts some of a dug hole, about BEGINNING_PULSE_CHANCE of it; ore spots only ever get ore. */
	@GameTest(structure = FIELD, maxTicks = TotemsTuning.BEGINNING_AREA_PULSE_TICKS + 200)
	public void beginningBeaconRevertsAHole(GameTestHelper helper) {
		run(helper, 5, io.github.bubba8587.bubbas_reworked_beacons.api.BeaconContext.PULSE_TICKS,
				() -> WithBeacons.pulse(helper, helper.absolutePos(new BlockPos(12, 1, 8))));
	}

	/** Statue: the same within the statue's radius. */
	@GameTest(structure = FIELD, maxTicks = TotemsTuning.BEGINNING_AREA_PULSE_TICKS + 200)
	public void beginningStatueRevertsAHole(GameTestHelper helper) {
		helper.assertTrue(StatueEffects.pulses(TotemType.BEGINNING), "a Beginning statue doesn't pulse");
		BlockPos at = helper.absolutePos(new BlockPos(12, 1, 8));
		run(helper, TotemsTuning.STATUE_RADIUS - 1, TotemsTuning.STATUE_PULSE_TICKS,
				() -> StatueEffects.pulse(helper.getLevel(), at, TotemType.BEGINNING));
	}

	private static void run(GameTestHelper helper, int r, int every, Runnable source) {
		Runnable undo = WithMobs.field(helper);
		int period = TotemsTuning.BEGINNING_AREA_PULSE_TICKS;
		for (int t = every; t <= period + every; t += every) {
			helper.runAfterDelay(t, () -> source.run());
		}
		helper.runAfterDelay(period + 110, () -> {
			try {
				int cells = 0;
				int filled = 0;
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						if (dx * dx + dz * dz > r * r) {
							continue;
						}
						for (int y : new int[] {0, -1}) {
							cells++;
							filled += helper.getBlockState(new BlockPos(12 + dx, y, 8 + dz)).isAir() ? 0 : 1;
						}
						BlockState ore = helper.getBlockState(new BlockPos(12 + dx, -2, 8 + dz));
						helper.assertTrue(ore.isAir() || ore.is(Blocks.IRON_ORE), "an ore spot became " + ore);
					}
				}
				double expected = cells * (double) TotemsTuning.BEGINNING_PULSE_CHANCE;
				helper.assertTrue(filled > 0 && filled < expected * 3, "one pulse filled " + filled + " of " + cells
						+ " dug cells, expected about " + Math.round(expected));
			} finally {
				undo.run();
			}
			helper.succeed();
		});
	}

	/** Touches Reworked Mobs internals. */
	private static final class WithMobs {
		/** Generated grass at the floor, iron ore two under it, stone elsewhere; real ground dug out 4 deep. */
		static Runnable field(GameTestHelper helper) {
			ServerLevel level = helper.getLevel();
			int floor = helper.absolutePos(BlockPos.ZERO).getY();
			BoundingBox box = BoundingBox.fromCorners(helper.absolutePos(new BlockPos(4, -8, 0)), helper.absolutePos(new BlockPos(20, 9, 16)));
			Runnable undo = io.github.bubba8587.bubbas_reworked_mobs.enderman.TargetWorld.overrideTerrain(level, box,
					pos -> pos.getY() > floor ? Blocks.AIR.defaultBlockState() : pos.getY() == floor ? Blocks.GRASS_BLOCK.defaultBlockState()
							: pos.getY() == floor - 2 ? Blocks.IRON_ORE.defaultBlockState() : Blocks.STONE.defaultBlockState(),
					(x, z) -> floor);
			io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, undo);
			for (int x = 5; x <= 19; x++) {
				for (int z = 1; z <= 15; z++) {
					for (int y = -7; y <= 8; y++) {
						helper.setBlock(new BlockPos(x, y, z), y > -4 ? Blocks.AIR : Blocks.STONE);
					}
				}
			}
			return undo;
		}
	}

	/** Touches the beacons API. */
	private static final class WithBeacons {
		static void pulse(GameTestHelper helper, BlockPos beacon) {
			ServerLevel level = helper.getLevel();
			var payload = new io.github.bubba8587.bubbas_totems_artifacts.compat.BeginningBeaconPayload();
			ItemStack stack = new ItemStack(ModItems.TOTEM_OF_THE_BEGINNING);
			var context = new io.github.bubba8587.bubbas_reworked_beacons.api.BeaconContext(level, beacon,
					io.github.bubba8587.bubbas_reworked_beacons.api.BeaconMode.SKY, 1, payload.power(stack), new AABB(beacon).inflate(7));
			payload.apply(level, stack, context);
		}
	}
}
