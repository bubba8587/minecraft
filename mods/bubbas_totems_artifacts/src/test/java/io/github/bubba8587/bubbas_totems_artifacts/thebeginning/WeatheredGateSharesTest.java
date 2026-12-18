// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

/** A world's Weathered Ruined Gates always add up to the whole Overworld pattern, each one still a ruin. */
class WeatheredGateSharesTest {
	private static final int SEEDS = 20_000;

	private static int count(boolean[] keep) {
		int n = 0;
		for (boolean k : keep) {
			n += k ? 1 : 0;
		}
		return n;
	}

	@Test
	void anyGateOfEachHalfCoversAllFourteenRunes() {
		for (long seed = -SEEDS / 2; seed < SEEDS / 2; seed++) {
			long worldSeed = seed * 0x2545F4914F6CDD1DL;
			assertEquals(BeginningTuning.WEATHERED_GATE_HALF, count(WeatheredGateShares.halfRunes(worldSeed, 0)));
			for (int pair = 0; pair < 4; pair++) {
				boolean[] a = WeatheredGateShares.kept(worldSeed, 0, seed * 31 + pair);
				boolean[] b = WeatheredGateShares.kept(worldSeed, 1, seed * 17 - pair);
				for (int i = 0; i < a.length; i++) {
					assertTrue(a[i] || b[i], "seed " + worldSeed + ": rune " + i + " on neither gate");
				}
			}
		}
	}

	@Test
	void eachGateStaysARuin() {
		int lone = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			for (int half = 0; half < 2; half++) {
				boolean[] keep = WeatheredGateShares.kept(seed, half, seed ^ half);
				int n = count(keep);
				assertTrue(n >= BeginningTuning.WEATHERED_GATE_HALF + BeginningTuning.WEATHERED_GATE_MIN_EXTRA
						&& n <= BeginningTuning.WEATHERED_GATE_HALF + BeginningTuning.WEATHERED_GATE_MAX_EXTRA, "seed " + seed + " keeps " + n);
				boolean[] own = WeatheredGateShares.halfRunes(seed, half);
				for (int i = 0; i < own.length; i++) {
					assertTrue(!own[i] || keep[i], "seed " + seed + ": half rune " + i + " missing");
				}
				int runs = 0;
				for (int i = 0; i < keep.length; i++) {
					if (keep[i] && !keep[(i + keep.length - 1) % keep.length]) {
						runs++;
					}
				}
				lone += runs > 1 ? 1 : 0;
			}
		}
		assertTrue(lone > SEEDS * 2 / 8, "lone stones on " + lone + " gates");
	}

	@Test
	void halvesAlternateRegionByRegion() {
		int s = BeginningTuning.WEATHERED_GATE_SPACING;
		for (int rx = -5; rx <= 5; rx++) {
			for (int rz = -5; rz <= 5; rz++) {
				int here = WeatheredGateShares.half(new ChunkPos(rx * s + 3, rz * s + s - 1));
				assertTrue(here != WeatheredGateShares.half(new ChunkPos((rx + 1) * s, rz * s)));
				assertTrue(here != WeatheredGateShares.half(new ChunkPos(rx * s, (rz + 1) * s + 5)));
				assertEquals(here, WeatheredGateShares.half(new ChunkPos((rx + 1) * s + 7, (rz + 1) * s + 2)));
			}
		}
	}

	@Test
	void runesWakeAsAPlayerNears() {
		assertEquals(0.0F, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.gateGlow(40.0));
		assertEquals(0.0F, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.gateGlow(24.0));
		assertEquals(1.0F, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.gateGlow(8.0));
		assertEquals(1.0F, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.gateGlow(2.0));
		assertEquals(0.5F, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.gateGlow(16.0), 1e-6);
		float was = 0.0F;
		for (double d = 30.0; d >= 0.0; d -= 0.25) {
			float now = io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning.gateGlow(d);
			assertTrue(now >= was && now - was < 0.05F, "glow at " + d + " jumps from " + was + " to " + now);
			was = now;
		}
	}

	@Test
	void runeZoneIsTwoBlocksBeforeAndBehindEveryFace() {
		BlockPos origin = new BlockPos(100, 64, -30);
		for (Direction front : Direction.Plane.HORIZONTAL) {
			List<BlockPos> zone = WeatheredGateShares.runeZone(origin, front);
			assertEquals(2 * BeginningTuning.WEATHERED_GATE_RUNE_CLEARANCE * BeginningPatterns.WIDTH * BeginningPatterns.HEIGHT,
					new java.util.HashSet<>(zone).size());
			List<BlockPos> frame = BeginningPatterns.allFramePositions(origin, BeginningPatterns.axisFacing(front));
			for (BlockPos p : frame) {
				for (int d = 1; d <= BeginningTuning.WEATHERED_GATE_RUNE_CLEARANCE; d++) {
					assertTrue(zone.contains(p.relative(front, d)) && zone.contains(p.relative(front, -d)), front + " " + p + " at " + d);
				}
			}
		}
	}

	@Test
	void nothingFloats() {
		int top = BeginningPatterns.HEIGHT - 1;
		int right = BeginningPatterns.WIDTH - 1;
		for (long seed = 0; seed < 2_000; seed++) {
			for (int slot = 0; slot < 2; slot++) {
				boolean[] keep = WeatheredGateShares.kept(seed, slot, seed * 7 + slot);
				for (Direction front : Direction.Plane.HORIZONTAL) {
					boolean[] keepSlot = new boolean[BeginningPatterns.RUNES];
					for (int i = 0; i < keep.length; i++) {
						keepSlot[BeginningPatterns.slotReadFrom(front, i)] = keep[i];
					}
					boolean[] stand = WeatheredGateShares.standing(keepSlot);
					for (int s = 0; s < stand.length; s++) {
						assertTrue(stand[s] || !keepSlot[s], "kept stone fell");
						if (!stand[s]) {
							continue;
						}
						int u = BeginningPatterns.RUNE_SLOTS[s][0];
						int v = BeginningPatterns.RUNE_SLOTS[s][1];
						// A lintel stone hangs from its nearer corner; a column stone stands on the one below
						int column = v == top && u > 0 && u < right ? (u < 2 ? 0 : right) : u;
						assertTrue(column == u || stand[WeatheredGateShares.slotAt(column, top)], "seed " + seed + ": lintel " + u + " hangs from nothing");
						for (int y = 0; y < (column == u ? v : top); y++) {
							assertTrue(stand[WeatheredGateShares.slotAt(column, y)],
									"seed " + seed + " " + front + ": stone " + u + "," + v + " floats over " + column + "," + y);
						}
					}
				}
			}
		}
	}

	@Test
	void sharesAreDeterministic() {
		assertArrayEquals(WeatheredGateShares.kept(42L, 1, 9L), WeatheredGateShares.kept(42L, 1, 9L));
	}

	@Test
	void patternReadsLeftToRightFromTheFront() {
		BlockPos origin = new BlockPos(100, 64, -30);
		for (Direction front : Direction.Plane.HORIZONTAL) {
			Direction.Axis axis = BeginningPatterns.axisFacing(front);
			assertTrue(front.getAxis() != axis, front.toString());
			// The viewer stands on the front side looking back at it: their right hand points front.getCounterClockWise()
			Direction right = front.getCounterClockWise();
			List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
			BlockPos leftCorner = frame.stream().filter(p -> p.getY() == origin.getY())
					.min((a, b) -> Integer.compare(a.get(right.getAxis()) * right.getAxisDirection().getStep(),
							b.get(right.getAxis()) * right.getAxisDirection().getStep()))
					.orElseThrow();
			for (int i = 0; i < BeginningPatterns.RUNES; i++) {
				int[] uv = BeginningPatterns.RUNE_SLOTS[i];
				BlockPos seen = leftCorner.relative(right, uv[0]).above(uv[1]);
				assertEquals(seen, frame.get(BeginningPatterns.slotReadFrom(front, i)), front + " rune " + i);
			}
		}
	}

	@Test
	void structureSetHoldsTheTunedSpread() throws Exception {
		String path = "/data/bubbas_totems_artifacts/worldgen/structure_set/weathered_gates.json";
		try (InputStream in = WeatheredGateSharesTest.class.getResourceAsStream(path)) {
			assertNotNull(in, path);
			JsonObject placement = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
					.getAsJsonObject("placement");
			assertEquals("minecraft:random_spread", placement.get("type").getAsString());
			assertEquals(BeginningTuning.WEATHERED_GATE_SPACING, placement.get("spacing").getAsInt());
			assertEquals(BeginningTuning.WEATHERED_GATE_SEPARATION, placement.get("separation").getAsInt());
		}
	}
}
