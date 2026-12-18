// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;

/**
 * The sanctuary's isles as block maps, computed without a world: the plaza island, Heart Altar, plinths, bridges,
 * the three gate islands, the dissolving south and Finality's bridge and island
 * (specs/totems-artifacts/the-beginning.md, "The isles").
 */
final class BeginningIsles {
	private BeginningIsles() {
	}

	/** Structural blocks first, then details that hang from or stand on them (so building never pops one off). */
	private static final class Plan {
		final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
		final Map<BlockPos, BlockState> details = new LinkedHashMap<>();

		void put(BlockPos pos, BlockState state) {
			blocks.put(pos.immutable(), state);
		}

		void put(BlockPos pos, Block block) {
			put(pos, block.defaultBlockState());
		}

		void detail(BlockPos pos, BlockState state) {
			if (!blocks.containsKey(pos)) {
				details.put(pos.immutable(), state);
			}
		}

		boolean has(BlockPos pos) {
			return blocks.containsKey(pos);
		}

		Map<BlockPos, BlockState> done() {
			Map<BlockPos, BlockState> out = new LinkedHashMap<>(blocks);
			details.forEach((p, s) -> {
				if (!out.containsKey(p)) {
					out.put(p, s);
				}
			});
			return out;
		}
	}

	/** One band of an island's underside: blocks down to {@code depth} below the deck. */
	private record Tier(int depth, Block main, Block alt, double altChance, Block rare, double rareChance) {
		static Tier of(int depth, Block main) {
			return new Tier(depth, main, main, 0, main, 0);
		}

		static Tier of(int depth, Block main, Block alt, double altChance) {
			return new Tier(depth, main, alt, altChance, main, 0);
		}
	}

	/** What hangs from an island's underside. */
	private interface Hang {
		void at(Plan plan, BlockPos below, int depth, double roll, double roll2);
	}

	private static final Map<Block, Block> STAIRS = Map.ofEntries(
			Map.entry(Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ_STAIRS),
			Map.entry(Blocks.POLISHED_TUFF, Blocks.POLISHED_TUFF_STAIRS),
			Map.entry(Blocks.TUFF, Blocks.TUFF_STAIRS),
			Map.entry(Blocks.STONE, Blocks.STONE_STAIRS),
			Map.entry(Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS),
			Map.entry(Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_STAIRS),
			Map.entry(Blocks.BLACKSTONE, Blocks.BLACKSTONE_STAIRS),
			Map.entry(Blocks.END_STONE_BRICKS, Blocks.END_STONE_BRICK_STAIRS));

	static final Block PLINTH_BLOCK = Blocks.CHISELED_TUFF_BRICKS;

	/** The canonical sanctuary (Finality excluded). */
	static Map<BlockPos, BlockState> sanctuary() {
		Plan plan = new Plan();
		plaza(plan);
		heartAltar(plan);
		for (BeginningSanctuaryBuilder.Plinth p : BeginningSanctuaryBuilder.PLINTHS) {
			plan.put(p.plinthPos().below(), p.accentBlock());
			plan.put(p.plinthPos(), PLINTH_BLOCK);
		}
		plan.put(BeginningSanctuaryBuilder.siftingPlinth().statuePos(), BeginningSanctuaryBuilder.siftingStatue());

		int end = BeginningTuning.GATE_DISTANCE - BeginningTuning.PLATFORM_HALF;
		for (BeginningSanctuaryBuilder.CardinalGate gate : BeginningSanctuaryBuilder.GATES) {
			for (int step = BeginningTuning.PLAZA_RADIUS; step <= end; step++) {
				bridgeSlice(plan, gate.cardinal(), step, gate.dimensionId());
			}
		}
		dissolvingSouth(plan);
		plazaUnderside(plan);
		for (BeginningSanctuaryBuilder.CardinalGate gate : BeginningSanctuaryBuilder.GATES) {
			gateIsland(plan, gate);
		}
		return plan.done();
	}

	// ---------------------------------------------------------------- plaza

	/** The core's three materials: a smooth quartz field, light blue glazed terracotta rosettes, glass over hidden light. */
	static final Block FIELD = Blocks.SMOOTH_QUARTZ;
	static final Block INLAY = Blocks.GLAZED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.LIGHT_BLUE);
	static final Block GLOW_GLASS = Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.LIGHT_BLUE);

	/** A glazed terracotta tile turned so every 2x2 block of them makes one rosette. */
	static BlockState inlay(int x, int z) {
		Direction[][] turn = {{Direction.NORTH, Direction.EAST}, {Direction.WEST, Direction.SOUTH}};
		return INLAY.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,
				turn[Math.floorMod(z, 2)][Math.floorMod(x, 2)]);
	}

	/** Whether a plaza floor cell is glass over a sea lantern (the four rays out from the altar). */
	static boolean plazaGlass(int dx, int dz) {
		double dist = Math.hypot(dx, dz);
		int along = Math.abs(dx + dz);
		return (dx == 0 || dz == 0) && along >= 4 && dist < BeginningTuning.PLAZA_RADIUS - 0.8 && Math.abs(dist - 8.0) >= 0.75;
	}

	private static void plaza(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		int r = BeginningTuning.PLAZA_RADIUS;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist > r + 0.35) {
					continue;
				}
				BlockPos p = new BlockPos(dx, y, dz);
				if (dist >= r - 0.8 || Math.abs(dist - 8.0) < 0.75) {
					plan.put(p, inlay(dx, dz));
				} else if (plazaGlass(dx, dz)) {
					plan.put(p, GLOW_GLASS);
				} else {
					plan.put(p, FIELD);
				}
			}
		}
	}

	private static void heartAltar(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		BlockState candles = Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				BlockPos p = new BlockPos(dx, y + 1, dz);
				int cheb = Math.max(Math.abs(dx), Math.abs(dz));
				boolean corner = Math.abs(dx) == cheb && Math.abs(dz) == cheb;
				if (cheb == 2) {
					plan.put(p, corner ? Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState()
							: stair(Blocks.SMOOTH_QUARTZ_STAIRS, inward(dx, dz), Half.BOTTOM));
				} else if (cheb == 0) {
					plan.put(p, Blocks.EMERALD_BLOCK);
				} else if (corner) {
					plan.put(p, Blocks.GOLD_BLOCK);
					plan.detail(p.above(), candles);
				} else {
					plan.put(p, Blocks.SMOOTH_QUARTZ);
				}
			}
		}
		plan.put(BeginningSanctuaryBuilder.HEART_ALTAR_BASE, Blocks.CHISELED_QUARTZ_BLOCK);
	}

	/** The plaza's underside: an inverted dome of quartz, calcite and tuff narrowing to dripstone, a geode at its heart. */
	private static void plazaUnderside(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		int r = BeginningTuning.PLAZA_RADIUS;
		Map<Long, Double> inset = new HashMap<>();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist <= r + 0.35 && plan.has(new BlockPos(dx, y, dz))) {
					double e = r + 0.5 - dist;
					if (dz >= 6 && Math.abs(dx) <= 8) {
						// The dissolving south: the dome is broken away under the cracked rim
						e -= 2.5 * BeginningSanctuaryBuilder.crumble(dx, 0, dz, 7);
					}
					inset.put(key(dx, dz), e);
				}
			}
		}
		Tier[] tiers = {
				Tier.of(1, Blocks.SMOOTH_QUARTZ),
				Tier.of(2, Blocks.CALCITE),
				Tier.of(4, Blocks.CALCITE, Blocks.TUFF, 0.18),
				Tier.of(7, Blocks.TUFF, Blocks.CALCITE, 0.22),
				Tier.of(10, Blocks.TUFF, Blocks.DRIPSTONE_BLOCK, 0.4),
				Tier.of(99, Blocks.DRIPSTONE_BLOCK, Blocks.TUFF, 0.2)};
		Map<Long, Integer> depth = underside(plan, inset, y, 1.05, 13, tiers, 11, (p, below, d, roll, roll2) -> {
			if (d >= 4 && roll < 0.42) {
				dripstone(p, below, 1 + (int) (roll2 * 3.0));
			}
		});
		// The light under the glass rays
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				if (plazaGlass(dx, dz) && plan.has(new BlockPos(dx, y, dz))) {
					plan.put(new BlockPos(dx, y - 1, dz), Blocks.SEA_LANTERN);
				}
			}
		}
		// Under the altar: the dome's point carries a lantern on a long chain
		hangHeart(plan, new BlockPos(0, y, 0), depth.getOrDefault(key(0, 0), 1), 3);
		// Four lanterns on chains under the dome, between the bridges
		for (int[] c : new int[][] {{5, -5}, {-5, -5}, {5, 5}, {-5, 5}}) {
			int d = depth.getOrDefault(key(c[0], c[1]), 0);
			if (d > 0) {
				hangLantern(plan, new BlockPos(c[0], y - d - 1, c[1]), 2, Blocks.LANTERN);
			}
		}
	}

	// ---------------------------------------------------------------- bridges

	/** Finality's bridge: the steps (from its start) left open over barriers, where the bridge doesn't rise. */
	static boolean isFinalityGap(int i) {
		return (i >= 5 && i <= 7) || (i >= 12 && i <= 15) || (i >= 19 && i <= 23);
	}

	/** A gate bridge's lamp steps: one in the middle of each visible segment. */
	static boolean isLampStep(int step) {
		return step == 13 || step == 20 || step == 26;
	}

	/**
	 * A gate bridge's open steps, walked on invisible barriers: three gaps, each wider than the last, the final approach
	 * to the island the widest.
	 */
	static boolean isGapStep(int step) {
		return (step >= 16 && step <= 17) || (step >= 22 && step <= 24) || (step >= 28 && step <= 31);
	}

	/** One 3-wide slice of a bridge: a stark quartz deck on a molding, glass lamps over piers, end rods at the gaps. */
	private static void bridgeSlice(Plan plan, Direction out, int step, Identifier dim) {
		int y = BeginningTuning.PLAZA_Y;
		BlockPos c = new BlockPos(out.getStepX() * step, y, out.getStepZ() * step);
		Direction right = out.getClockWise();
		if (isGapStep(step)) {
			for (int side = -1; side <= 1; side++) {
				plan.put(c.relative(right, side), Blocks.BARRIER);
			}
			return;
		}
		int end = BeginningTuning.GATE_DISTANCE - BeginningTuning.PLATFORM_HALF;
		boolean lamp = isLampStep(step);
		boolean nearPier = isLampStep(step - 1) || isLampStep(step + 1);
		boolean segmentEnd = isGapStep(step - 1) || isGapStep(step + 1);
		double blend = Math.max(0, (step - (end - 6)) / 7.0);
		for (int side = -1; side <= 1; side++) {
			BlockPos p = c.relative(right, side);
			if (side == 0) {
				plan.put(p, lamp ? GLOW_GLASS : FIELD);
				if (lamp) {
					plan.put(p.below(), Blocks.SEA_LANTERN);
					plan.put(p.below(2), Blocks.SMOOTH_QUARTZ);
					plan.put(p.below(3), Blocks.CALCITE);
					hangLantern(plan, p.below(4), 1, Blocks.LANTERN);
				} else if (nearPier && step > BeginningTuning.PLAZA_RADIUS) {
					plan.put(p.below(), Blocks.SMOOTH_QUARTZ);
					Direction toPier = isLampStep(step + 1) ? out : out.getOpposite();
					plan.put(p.below(2), stair(Blocks.SMOOTH_QUARTZ_STAIRS, toPier, Half.TOP));
				} else {
					plan.put(p.below(), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
				}
			} else {
				Direction in = side > 0 ? right.getOpposite() : right;
				boolean worn = BeginningSanctuaryBuilder.crumble(p.getX(), y, p.getZ(), 5) < blend;
				plan.put(p, worn ? trimFor(dim) : FIELD);
				plan.put(p.below(), stair(Blocks.SMOOTH_QUARTZ_STAIRS, in, Half.TOP));
			}
		}
		if (segmentEnd) {
			// A pair of end rods on quartz corbels marks each edge of a gap
			for (int side : new int[] {-2, 2}) {
				BlockPos post = c.relative(right, side);
				Direction in = side > 0 ? right.getOpposite() : right;
				plan.put(post.below(), stair(Blocks.SMOOTH_QUARTZ_STAIRS, in, Half.TOP));
				plan.put(post, Blocks.SMOOTH_QUARTZ);
				plan.detail(post.above(), Blocks.END_ROD.defaultBlockState());
			}
		}
	}

	// ---------------------------------------------------------------- the dissolving south

	/**
	 * The south quadrant, where the Sift's gate will one day stand: the plaza's rim cracks, the bridge stub thins out,
	 * gaps widening and blocks breaking into slabs, with loose fragments and little islets drifting off.
	 */
	private static void dissolvingSouth(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		int r = BeginningTuning.PLAZA_RADIUS;
		BlockState bricks = Blocks.SMOOTH_QUARTZ.defaultBlockState();
		BlockState brickSlab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
		BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
		BlockState slab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
		BlockState slabTop = slab.setValue(SlabBlock.TYPE, SlabType.TOP);

		// Plaza rim: the outer ring on the south side loses blocks and breaks into slabs
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = 6; dz <= r; dz++) {
				BlockPos pos = new BlockPos(dx, y, dz);
				double dist = Math.hypot(dx, dz);
				if (Math.abs(dx) <= 1 || dist < r - 0.8 || dist > r + 0.35 || !plan.has(pos)) {
					continue;
				}
				double c = BeginningSanctuaryBuilder.crumble(dx, y, dz, 1);
				if (c < 0.28) {
					plan.blocks.remove(pos);
				} else if (c < 0.55) {
					plan.put(pos, brickSlab);
				}
			}
		}

		// The stub: whole for three steps, then thinning out to nothing by STUB_END
		for (int z = r; z <= BeginningTuning.SOUTH_STUB_END; z++) {
			double t = Math.max(0, z - (r + 2)) / (double) (BeginningTuning.SOUTH_STUB_END - (r + 2));
			for (int side = -1; side <= 1; side++) {
				BlockPos pos = new BlockPos(side, y, z);
				boolean centre = side == 0;
				double keep = centre ? 1.0 - 0.85 * t : 1.0 - 1.35 * t;
				if (BeginningSanctuaryBuilder.crumble(side, y, z, 2) >= keep) {
					continue;
				}
				boolean broken = BeginningSanctuaryBuilder.crumble(side, y, z, 3) < t * 0.9;
				BlockState block = centre
						? (isLampStep(z) && !broken ? Blocks.SEA_LANTERN.defaultBlockState() : (broken ? slab : quartz))
						: (broken ? brickSlab : bricks);
				plan.put(pos, block);
				if (broken || BeginningSanctuaryBuilder.crumble(side, y - 1, z, 4) >= 1.0 - t) {
					continue;
				}
				plan.put(pos.below(), centre ? slabTop
						: stair(Blocks.SMOOTH_QUARTZ_STAIRS, side > 0 ? Direction.WEST : Direction.EAST, Half.TOP));
			}
		}

		// Loose fragments drifting off past the stub's end, smaller and sparser the further out
		int[][] fragments = {
				{2, 1, 16}, {-2, -1, 18}, {1, -2, 20}, {-3, 1, 21}, {3, -1, 23},
				{0, 2, 24}, {-1, -3, 25}, {2, 3, 27}, {-2, 1, 28}, {1, -2, 30}
		};
		for (int i = 0; i < fragments.length; i++) {
			int[] f = fragments[i];
			BlockState block = switch (i % 4) {
				case 0 -> i < 5 ? bricks : brickSlab;
				case 1 -> slab;
				case 2 -> i < 5 ? Blocks.CALCITE.defaultBlockState() : slabTop;
				default -> stair(Blocks.SMOOTH_QUARTZ_STAIRS, i % 8 == 3 ? Direction.EAST : Direction.WEST, Half.BOTTOM);
			};
			plan.put(new BlockPos(f[0], y + f[1], f[2]), block);
		}

		// Islets: torn-off clods of the plaza, a calcite top over tuff, a dripstone hanging from the larger ones
		int[][] islets = {{5, -2, 17, 2}, {-6, -1, 23, 2}, {4, -4, 29, 1}, {-3, 2, 33, 1}, {7, 1, 26, 0}};
		for (int[] is : islets) {
			int ix = is[0], iy = y + is[1], iz = is[2], size = is[3];
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					int ring = Math.abs(dx) + Math.abs(dz);
					if (ring > size || (ring == 2 && BeginningSanctuaryBuilder.crumble(ix + dx, iy, iz + dz, 8) < 0.5)) {
						continue;
					}
					BlockPos top = new BlockPos(ix + dx, iy, iz + dz);
					plan.put(top, ring == 0 ? Blocks.CALCITE.defaultBlockState()
							: BeginningSanctuaryBuilder.crumble(top.getX(), iy, top.getZ(), 9) < 0.5 ? quartz : Blocks.CALCITE.defaultBlockState());
					if (ring == 0 && size > 0) {
						plan.put(top.below(), Blocks.TUFF);
						if (size > 1) {
							plan.put(top.below(2), Blocks.TUFF);
							dripstone(plan, top.below(3), 2);
						} else {
							dripstone(plan, top.below(2), 1);
						}
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- gate islands

	/** A gate's island: the 9x9 deck and gate, a ragged native rim, corner lamps, and an underside of its own stone. */
	private static void gateIsland(Plan plan, BeginningSanctuaryBuilder.CardinalGate gate) {
		int y = BeginningTuning.PLAZA_Y;
		int d = BeginningTuning.GATE_DISTANCE;
		int half = BeginningTuning.PLATFORM_HALF;
		int cx = gate.cardinal().getStepX() * d;
		int cz = gate.cardinal().getStepZ() * d;
		Identifier dim = gate.dimensionId();
		boolean overworld = BeginningTuning.OVERWORLD_ID.equals(dim);
		boolean nether = BeginningTuning.NETHER_ID.equals(dim);

		Map<Long, Double> inset = new HashMap<>();
		Set<Long> cols = new HashSet<>();
		// Deck
		for (int dx = -half; dx <= half; dx++) {
			for (int dz = -half; dz <= half; dz++) {
				boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
				boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
				int x = cx + dx, z = cz + dz;
				double roll = BeginningSanctuaryBuilder.crumble(x, y, z, 11);
				Block block;
				if (corner) {
					block = gate.accentBlock();
				} else if (edge) {
					block = trimFor(dim);
				} else if (dx == 0 && dz == 0) {
					block = overworld ? Blocks.SEA_LANTERN : nether ? Blocks.SHROOMLIGHT : Blocks.PURPUR_BLOCK;
				} else if (overworld) {
					block = roll < 0.3 ? Blocks.MOSSY_STONE_BRICKS : roll < 0.38 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
				} else if (nether) {
					block = roll < 0.12 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS;
				} else {
					block = roll < 0.14 ? Blocks.END_STONE : Blocks.END_STONE_BRICKS;
				}
				plan.put(new BlockPos(x, y, z), block);
				cols.add(key(x, z));
			}
		}

		// Rim: a ragged ring of the dimension's ground round the deck, open where the bridge comes in and behind
		Direction out = gate.cardinal();
		Direction right = out.getClockWise();
		for (int ring = half + 1; ring <= half + 2; ring++) {
			for (int u = -ring; u <= ring; u++) {
				for (int v = -ring; v <= ring; v++) {
					if (Math.max(Math.abs(u), Math.abs(v)) != ring) {
						continue;
					}
					// u across the bridge, v along it (v < 0 toward the plaza)
					if (Math.abs(u) <= 1) {
						continue;
					}
					int x = cx + right.getStepX() * u + out.getStepX() * v;
					int z = cz + right.getStepZ() * u + out.getStepZ() * v;
					BlockPos top = new BlockPos(x, y, z);
					if (plan.has(top)) {
						continue;
					}
					double roll = BeginningSanctuaryBuilder.crumble(x, y, z, 12);
					boolean keep;
					if (ring == half + 1) {
						keep = roll < 0.8 && !(Math.abs(u) == ring && Math.abs(v) == ring && roll > 0.4);
					} else {
						int iu = u - Integer.signum(u) * (Math.abs(u) == ring ? 1 : 0);
						int iv = v - Integer.signum(v) * (Math.abs(v) == ring ? 1 : 0);
						int ix = cx + right.getStepX() * iu + out.getStepX() * iv;
						int iz = cz + right.getStepZ() * iu + out.getStepZ() * iv;
						keep = roll < 0.3 && Math.abs(u) != Math.abs(v) && cols.contains(key(ix, iz));
					}
					if (!keep) {
						continue;
					}
					plan.put(top, rimFor(dim, x, z, u));
					cols.add(key(x, z));
					rimDetail(plan, dim, top.above(), roll, u, v);
				}
			}
		}

		// Corner lamps
		for (int sx : new int[] {-half, half}) {
			for (int sz : new int[] {-half, half}) {
				BlockPos base = new BlockPos(cx + sx, y + 1, cz + sz);
				if (overworld) {
					plan.put(base, Blocks.MOSSY_STONE_BRICK_WALL);
					plan.detail(base.above(), Blocks.LANTERN.defaultBlockState());
				} else if (nether) {
					plan.put(base, Blocks.POLISHED_BLACKSTONE_WALL);
					plan.detail(base.above(), Blocks.SOUL_LANTERN.defaultBlockState());
				} else {
					plan.put(base, Blocks.PURPUR_PILLAR);
					plan.detail(base.above(), Blocks.END_ROD.defaultBlockState());
				}
			}
		}

		putGateFrame(plan, gate);

		// Underside
		for (long k : cols) {
			int x = (int) (k >> 32), z = (int) k;
			inset.put(k, insetIn(cols, x, z));
		}
		Tier[] tiers;
		Hang hang;
		double slope;
		if (overworld) {
			tiers = new Tier[] {
					Tier.of(1, Blocks.DIRT, Blocks.COARSE_DIRT, 0.2),
					Tier.of(2, Blocks.DIRT, Blocks.ROOTED_DIRT, 0.45),
					new Tier(4, Blocks.STONE, Blocks.COBBLESTONE, 0.2, Blocks.COPPER_ORE, 0.07),
					new Tier(6, Blocks.STONE, Blocks.TUFF, 0.3, Blocks.EMERALD_ORE, 0.05),
					Tier.of(99, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, 0.35)};
			slope = 1.6;
			hang = (p, below, dd, roll, roll2) -> {
				if (dd <= 2 && roll < 0.55) {
					p.detail(below, Blocks.HANGING_ROOTS.defaultBlockState());
				} else if (dd >= 3 && roll < 0.35) {
					dripstone(p, below, 1 + (int) (roll2 * 2.0));
				}
			};
		} else if (nether) {
			tiers = new Tier[] {
					Tier.of(1, Blocks.BLACKSTONE),
					new Tier(3, Blocks.NETHERRACK, Blocks.BLACKSTONE, 0.35, Blocks.NETHER_GOLD_ORE, 0.06),
					new Tier(5, Blocks.BASALT, Blocks.BLACKSTONE, 0.3, Blocks.MAGMA_BLOCK, 0.1),
					new Tier(99, Blocks.BLACKSTONE, Blocks.BASALT, 0.3, Blocks.MAGMA_BLOCK, 0.12)};
			slope = 1.5;
			hang = (p, below, dd, roll, roll2) -> {
				if (roll < 0.14) {
					p.put(below.above(), Blocks.SHROOMLIGHT);
				} else if (roll < 0.42) {
					weepingVines(p, below, 1 + (int) (roll2 * 3.0));
				}
			};
		} else {
			tiers = new Tier[] {
					Tier.of(1, Blocks.END_STONE_BRICKS),
					Tier.of(99, Blocks.END_STONE)};
			slope = 1.5;
			hang = (p, below, dd, roll, roll2) -> {
				if (dd >= 5) {
					p.put(below.above(), Blocks.OBSIDIAN);
				}
				if (roll < 0.1) {
					p.detail(below, Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN));
				}
			};
		}
		underside(plan, inset, y, slope, 9, overworld || nether ? 2.0 : 0.9, tiers, 13 + gate.cardinal().ordinal(), hang);
	}

	/** Distance from a column to the nearest column outside its island, less half a block. */
	private static double insetIn(Set<Long> cols, int x, int z) {
		double best = 8;
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = -7; dz <= 7; dz++) {
				if (!cols.contains(key(x + dx, z + dz))) {
					best = Math.min(best, Math.hypot(dx, dz));
				}
			}
		}
		return best - 0.5;
	}

	private static Block rimFor(Identifier dim, int x, int z, int u) {
		double roll = BeginningSanctuaryBuilder.crumble(x, 0, z, 14);
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			return roll < 0.72 ? Blocks.GRASS_BLOCK : Blocks.MOSS_BLOCK;
		}
		if (BeginningTuning.NETHER_ID.equals(dim)) {
			return roll < 0.15 ? Blocks.BLACKSTONE : u < 0 ? Blocks.CRIMSON_NYLIUM : Blocks.WARPED_NYLIUM;
		}
		return Blocks.END_STONE;
	}

	private static void rimDetail(Plan plan, Identifier dim, BlockPos above, double roll, int u, int v) {
		double r2 = BeginningSanctuaryBuilder.crumble(above.getX(), above.getY(), above.getZ(), 15);
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			if (r2 < 0.22) {
				plan.detail(above, Blocks.SHORT_GRASS.defaultBlockState());
			} else if (r2 < 0.3) {
				plan.detail(above, (r2 < 0.26 ? Blocks.LILY_OF_THE_VALLEY : Blocks.CORNFLOWER).defaultBlockState());
			}
		} else if (BeginningTuning.NETHER_ID.equals(dim)) {
			boolean crimson = u < 0;
			if (r2 < 0.2) {
				plan.detail(above, (crimson ? Blocks.CRIMSON_ROOTS : Blocks.WARPED_ROOTS).defaultBlockState());
			} else if (r2 < 0.26) {
				plan.detail(above, (crimson ? Blocks.CRIMSON_FUNGUS : Blocks.WARPED_FUNGUS).defaultBlockState());
			}
		} else if (v > 2 && r2 < 0.3) {
			// Chorus only behind the gate, so it never hides the frame from the bridge
			chorus(plan, above, 1 + (int) (roll * 2.0));
		}
	}

	/** Standing 5x5 Rune Gate frame: accent corners, plain keystones, frame blocks between. */
	private static void putGateFrame(Plan plan, BeginningSanctuaryBuilder.CardinalGate gate) {
		int last = BeginningPatterns.WIDTH - 1;
		for (int[] uv : BeginningPatterns.RUNE_SLOTS) {
			boolean corner = (uv[0] == 0 || uv[0] == last) && (uv[1] == 0 || uv[1] == BeginningPatterns.HEIGHT - 1);
			plan.put(BeginningPatterns.at(gate.origin(), gate.axis(), uv[0], uv[1]), corner ? gate.accentBlock() : gate.frameBlock());
		}
		for (BlockPos kp : BeginningPatterns.keystonePositions(gate.origin(), gate.axis())) {
			plan.put(kp, gate.keystoneBlock());
		}
	}

	/** A gate island's deck trim, and the stone its bridge wears into near the island. */
	static Block trimFor(Identifier dim) {
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			return Blocks.MOSSY_STONE_BRICKS;
		}
		if (BeginningTuning.NETHER_ID.equals(dim)) {
			return Blocks.POLISHED_BLACKSTONE;
		}
		return Blocks.PURPUR_BLOCK;
	}

	// ---------------------------------------------------------------- Finality

	/** The Finality bridge and island's canonical blocks (the statue excluded). */
	static Map<BlockPos, BlockState> finality() {
		Plan plan = new Plan();
		int startZ = BeginningTuning.FINALITY_BRIDGE_START_Z;
		int startY = BeginningTuning.PLAZA_Y;
		int targetY = BeginningTuning.FINALITY_ISLAND_Y;
		int islandZ = BeginningTuning.FINALITY_ISLAND_Z;
		int islandR = BeginningTuning.FINALITY_ISLAND_RADIUS;
		int bridgeEndZ = islandZ + islandR;

		// Ascending 5th bridge (z from -41 to -67, rising 10 blocks), broken by barrier gaps on its level steps
		int totalSteps = startZ - bridgeEndZ;
		for (int i = 0; i <= totalSteps; i++) {
			int z = startZ - i;
			int y = startY + (i * (targetY - startY)) / totalSteps;
			int nextY = (i < totalSteps) ? startY + ((i + 1) * (targetY - startY)) / totalSteps : y;
			boolean rises = nextY > y;
			if (isFinalityGap(i) && !rises) {
				for (int side = -1; side <= 1; side++) {
					plan.put(new BlockPos(side, y, z), Blocks.BARRIER);
				}
				continue;
			}
			for (int side = -1; side <= 1; side++) {
				BlockPos pos = new BlockPos(side, y, z);
				if (side == 0) {
					plan.put(pos, (i % 5 == 2) ? GLOW_GLASS : FIELD);
					if (rises) {
						plan.put(pos.above(), stair(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.NORTH, Half.BOTTOM));
					}
					plan.put(pos.below(), (i % 5 == 2) ? Blocks.SEA_LANTERN.defaultBlockState()
							: Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
				} else {
					plan.put(pos, FIELD);
					plan.put(pos.below(), stair(Blocks.SMOOTH_QUARTZ_STAIRS, side > 0 ? Direction.WEST : Direction.EAST, Half.TOP));
				}
			}
		}

		// Elevated Finality Island (circular platform at z = -74, y = 74)
		Map<Long, Double> inset = new HashMap<>();
		for (int dx = -islandR; dx <= islandR; dx++) {
			for (int dz = -islandR; dz <= islandR; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist > islandR + 0.35) {
					continue;
				}
				boolean path = dx == 0 || dz == 0;
				int along = Math.abs(dx + dz);
				BlockPos p = new BlockPos(dx, targetY, islandZ + dz);
				if (dist >= islandR - 0.8) {
					plan.put(p, path && dz != islandR ? Blocks.GOLD_BLOCK.defaultBlockState() : inlay(dx, islandZ + dz));
				} else if (path && along == 4) {
					plan.put(p, Blocks.GOLD_BLOCK);
				} else if (Math.abs(dist - 4.0) < 0.75) {
					plan.put(p, inlay(dx, islandZ + dz));
				} else if (path && along >= 2) {
					plan.put(p, GLOW_GLASS);
				} else {
					plan.put(p, FIELD);
				}
				inset.put(key(dx, islandZ + dz), islandR + 0.5 - dist);
			}
		}
		Tier[] tiers = {
				Tier.of(1, Blocks.SMOOTH_QUARTZ),
				Tier.of(3, Blocks.CALCITE),
				Tier.of(5, Blocks.CALCITE, Blocks.TUFF, 0.25),
				Tier.of(99, Blocks.TUFF, Blocks.DRIPSTONE_BLOCK, 0.35)};
		Map<Long, Integer> depth = underside(plan, inset, targetY, 1.2, 9, tiers, 21, (p, below, d, roll, roll2) -> {
			if (d >= 3 && roll < 0.4) {
				dripstone(p, below, 1 + (int) (roll2 * 3.0));
			}
		});
		for (long k : inset.keySet()) {
			BlockPos top = new BlockPos((int) (k >> 32), targetY, (int) k);
			if (plan.blocks.get(top).is(GLOW_GLASS)) {
				plan.put(top.below(), Blocks.SEA_LANTERN);
			}
		}
		hangHeart(plan, new BlockPos(0, targetY, islandZ), depth.getOrDefault(key(0, islandZ), 1), 2);

		// Four obelisks on tuff plinths, end rods for flames
		for (int[] o : new int[][] {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
			plan.put(new BlockPos(o[0], targetY + 1, islandZ + o[1]), Blocks.CHISELED_QUARTZ_BLOCK);
			plan.put(new BlockPos(o[0], targetY + 2, islandZ + o[1]), Blocks.QUARTZ_PILLAR);
			plan.put(new BlockPos(o[0], targetY + 3, islandZ + o[1]), Blocks.QUARTZ_PILLAR);
			plan.detail(new BlockPos(o[0], targetY + 4, islandZ + o[1]), Blocks.END_ROD.defaultBlockState());
		}

		// The pedestal's dais: stairs rising to it on four sides, white candles on gold in the corners
		BlockState candles = Blocks.DYED_CANDLE.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState()
				.setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true);
		BlockPos ped = BeginningSanctuaryBuilder.FINALITY_PEDESTAL;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				BlockPos p = ped.offset(dx, 0, dz);
				if (dx != 0 && dz != 0) {
					plan.put(p.below(), Blocks.GOLD_BLOCK);
					plan.detail(p, candles);
				} else {
					plan.put(p, stair(Blocks.SMOOTH_QUARTZ_STAIRS, inward(dx, dz), Half.BOTTOM));
				}
			}
		}

		// Central Finality Pedestal (the Totem of Unending statue is set on top by the builder)
		plan.put(ped, Blocks.CHISELED_QUARTZ_BLOCK);
		return plan.done();
	}

	// ---------------------------------------------------------------- shared pieces

	/** An island's tapering underside through the tiers, details hung below; returns each column's depth. */
	private static Map<Long, Integer> underside(Plan plan, Map<Long, Double> inset, int topY, double slope, int maxDepth,
			Tier[] tiers, int salt, Hang hang) {
		return underside(plan, inset, topY, slope, maxDepth, 2.0, tiers, salt, hang);
	}

	private static Map<Long, Integer> underside(Plan plan, Map<Long, Double> inset, int topY, double slope, int maxDepth,
			double ragged, Tier[] tiers, int salt, Hang hang) {
		Map<Long, Integer> depth = new HashMap<>();
		inset.forEach((k, e) -> {
			int x = (int) (k >> 32), z = (int) k.longValue();
			double jitter = (BeginningSanctuaryBuilder.crumble(x, salt, z, 16) - 0.5) * ragged;
			depth.put(k, Math.max(1, Math.min(maxDepth, (int) Math.floor(e * slope + jitter))));
		});
		for (Map.Entry<Long, Integer> col : depth.entrySet()) {
			int x = (int) (col.getKey() >> 32), z = (int) (col.getKey().longValue());
			int dd = col.getValue();
			for (int k = 1; k <= dd; k++) {
				Tier tier = tiers[tiers.length - 1];
				for (Tier t : tiers) {
					if (k <= t.depth()) {
						tier = t;
						break;
					}
				}
				double roll = BeginningSanctuaryBuilder.crumble(x, topY - k, z, salt);
				Block block = roll < tier.rareChance() ? tier.rare() : roll < tier.rareChance() + tier.altChance() ? tier.alt() : tier.main();
				BlockPos pos = new BlockPos(x, topY - k, z);
				BlockState state = block.defaultBlockState();
				if (block instanceof RotatedPillarBlock) {
					state = state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
				}
				if (k == dd && STAIRS.containsKey(block)) {
					Direction in = deepestNeighbour(depth, x, z, k);
					if (in != null) {
						state = stair(STAIRS.get(block), in, Half.TOP);
					}
				}
				plan.put(pos, state);
			}
			BlockState bottom = plan.blocks.get(new BlockPos(x, topY - dd, z));
			if (bottom != null && !(bottom.getBlock() instanceof StairBlock)) {
				hang.at(plan, new BlockPos(x, topY - dd - 1, z), dd,
						BeginningSanctuaryBuilder.crumble(x, topY - dd - 1, z, salt + 1),
						BeginningSanctuaryBuilder.crumble(x, topY - dd - 1, z, salt + 2));
			}
		}
		return depth;
	}

	/** The side toward the deepest neighbouring column, if the outline steps in here (some neighbour is shallower). */
	private static Direction deepestNeighbour(Map<Long, Integer> depth, int x, int z, int k) {
		Direction best = null;
		int bestDepth = -1;
		boolean stepsIn = false;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			int n = depth.getOrDefault(key(x + dir.getStepX(), z + dir.getStepZ()), 0);
			if (n < k) {
				stepsIn = true;
			}
			if (n > bestDepth) {
				bestDepth = n;
				best = dir;
			}
		}
		return stepsIn && bestDepth >= k ? best : null;
	}

	private static void dripstone(Plan plan, BlockPos top, int length) {
		for (int i = 0; i < length; i++) {
			int fromTip = length - 1 - i;
			SpeleothemThickness thickness = fromTip == 0 ? SpeleothemThickness.TIP
					: fromTip == 1 ? SpeleothemThickness.FRUSTUM
					: i == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE;
			plan.detail(top.below(i), Blocks.POINTED_DRIPSTONE.defaultBlockState()
					.setValue(SpeleothemBlock.TIP_DIRECTION, Direction.DOWN)
					.setValue(SpeleothemBlock.THICKNESS, thickness));
		}
	}

	private static void weepingVines(Plan plan, BlockPos top, int length) {
		for (int i = 0; i < length; i++) {
			plan.detail(top.below(i), (i == length - 1 ? Blocks.WEEPING_VINES : Blocks.WEEPING_VINES_PLANT).defaultBlockState());
		}
	}

	private static void chorus(Plan plan, BlockPos base, int height) {
		for (int i = 0; i < height; i++) {
			plan.detail(base.above(i), Blocks.CHORUS_PLANT.defaultBlockState()
					.setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true));
		}
		plan.detail(base.above(height), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
	}

	/** A lantern on a chain under an island's centre column, in place of whatever hung there. */
	private static void hangHeart(Plan plan, BlockPos top, int depth, int chain) {
		BlockPos below = top.below(depth + 1);
		for (int i = 0; i <= chain + 3; i++) {
			plan.details.remove(below.below(i));
		}
		hangLantern(plan, below, chain, Blocks.LANTERN);
	}

	private static void hangLantern(Plan plan, BlockPos top, int chain, Block lantern) {
		for (int i = 0; i < chain; i++) {
			plan.detail(top.below(i), Blocks.IRON_CHAIN.defaultBlockState());
		}
		plan.detail(top.below(chain), lantern.defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	private static BlockState stair(Block stairs, Direction facing, Half half) {
		return stairs.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
	}

	/** The horizontal direction from (dx, dz) back toward the centre. */
	private static Direction inward(int dx, int dz) {
		if (Math.abs(dx) >= Math.abs(dz)) {
			return dx > 0 ? Direction.WEST : Direction.EAST;
		}
		return dz > 0 ? Direction.NORTH : Direction.SOUTH;
	}

	static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
