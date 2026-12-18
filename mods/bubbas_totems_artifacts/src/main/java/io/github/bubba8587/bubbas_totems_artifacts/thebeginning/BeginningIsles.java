// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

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

	
	static final Block PLINTH_BLOCK = Blocks.CHISELED_TUFF_BRICKS;

	/** The canonical sanctuary (Finality excluded). */
	static Map<BlockPos, BlockState> sanctuary() {
		Plan plan = new Plan();
		plaza(plan);
		heartAltar(plan);
		for (BeginningSanctuaryBuilder.Plinth p : BeginningSanctuaryBuilder.PLINTHS) {
			// Each plinth stands on its accent block in a chiseled quartz pad
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					plan.put(p.plinthPos().below().offset(dx, 0, dz), Blocks.CHISELED_QUARTZ_BLOCK);
				}
			}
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
		lip(plan, 0, BeginningTuning.PLAZA_Y, 0, BeginningTuning.PLAZA_RADIUS, true);
		plazaUnderside(plan);
		for (BeginningSanctuaryBuilder.CardinalGate gate : BeginningSanctuaryBuilder.GATES) {
			gateIsland(plan, gate);
		}
		return plan.done();
	}

	// ---------------------------------------------------------------- plaza

	/** The core is all quartz: a quartz brick field, quartz block bodies, pillar rims and drums, chiseled quartz at key points. */
	static final Block FIELD = Blocks.QUARTZ_BRICKS;
	static final Block FIELD_STAIRS = Blocks.QUARTZ_STAIRS;
	static final Block FIELD_SLAB = Blocks.QUARTZ_SLAB;
	/** The undersides' block: plain quartz, which its stairs match. */
	static final Block BODY = Blocks.QUARTZ_BLOCK;
	static final Block GLOW_GLASS = Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.LIGHT_BLUE);
	/** Beginning light is cold: the core's visible lamp. */
	static final Block COLD_LIGHT = Blocks.PEARLESCENT_FROGLIGHT;

	/** A quartz pillar laid along a core island's rim (tangent to the circle), its trim line. */
	static BlockState rimPillar(int dx, int dz) {
		return Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
				Math.abs(dz) >= Math.abs(dx) ? Direction.Axis.X : Direction.Axis.Z);
	}

	/** Whether a plaza floor cell is glass over a sea lantern (the four rays out from the altar). */
	static boolean plazaGlass(int dx, int dz) {
		int along = Math.abs(dx + dz);
		return (dx == 0 || dz == 0) && along >= 4 && Math.hypot(dx, dz) < BeginningTuning.PLAZA_RADIUS - 0.8;
	}

	private static boolean besideDisc(Plan plan, BlockPos p, int cx, int cz, int r) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos n = p.relative(d);
			if (Math.hypot(n.getX() - cx, n.getZ() - cz) <= r + 0.35 && plan.has(n)) {
				return true;
			}
		}
		return false;
	}

	/** A half-block quartz lip round a disc of radius r, the crisp edge of a core island. */
	private static void lip(Plan plan, int cx, int y, int cz, int r, boolean dissolvingSouth) {
		for (int dx = -r - 2; dx <= r + 2; dx++) {
			for (int dz = -r - 2; dz <= r + 2; dz++) {
				double dist = Math.hypot(dx, dz);
				BlockPos p = new BlockPos(cx + dx, y, cz + dz);
				if (dist <= r + 0.35 || dist > r + 1.3 || plan.has(p) || !besideDisc(plan, p, cx, cz, r)
						|| (dissolvingSouth && dz >= 6 && Math.abs(dx) > 1)) {
					continue;
				}
				plan.put(p, FIELD_SLAB);
			}
		}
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
				if (dist >= r - 0.65) {
					plan.put(p, rimPillar(dx, dz));
				} else {
					plan.put(p, plazaGlass(dx, dz) ? GLOW_GLASS : FIELD);
				}
			}
		}
	}

	private static void heartAltar(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				BlockPos p = new BlockPos(dx, y + 1, dz);
				int cheb = Math.max(Math.abs(dx), Math.abs(dz));
				boolean corner = Math.abs(dx) == cheb && Math.abs(dz) == cheb;
				if (cheb == 2) {
					plan.put(p, corner ? FIELD_SLAB.defaultBlockState() : stair(FIELD_STAIRS, inward(dx, dz), Half.BOTTOM));
				} else if (cheb == 0) {
					plan.put(p, Blocks.EMERALD_BLOCK);
				} else if (corner) {
					plan.put(p, COLD_LIGHT);
				} else {
					plan.put(p, Blocks.GOLD_BLOCK);
				}
			}
		}
		plan.put(BeginningSanctuaryBuilder.HEART_ALTAR_BASE, Blocks.CHISELED_QUARTZ_BLOCK);
	}

	/** The plaza's underside: four quartz drums stepping in, the second a glowing glass band, ending in a spire. */
	private static void plazaUnderside(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		int r = BeginningTuning.PLAZA_RADIUS;
		coreTiers(plan, 0, y, 0, new Drum[] {new Drum(r + 0.35, 2, Drum.PILLARS), new Drum(8.35, 2, Drum.GLASS),
				new Drum(5.35, 2, Drum.PILLARS), new Drum(2.5, 2, Drum.QUARTZ)}, 6, 4);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				if (plazaGlass(dx, dz) && plan.has(new BlockPos(dx, y, dz))) {
					plan.put(new BlockPos(dx, y - 1, dz), Blocks.SEA_LANTERN);
				}
			}
		}
	}

	/** One drum of a core underside: a vertical wall of this radius and height, of pillars, glass over light, or quartz. */
	private record Drum(double radius, int height, int kind) {
		static final int PILLARS = 0, GLASS = 1, QUARTZ = 2;
	}

	/** A core island's underside: drums stepping in like an upturned stack, a spire, froglights on the diagonals. */
	private static void coreTiers(Plan plan, int cx, int topY, int cz, Drum[] drums, int hang, int spire) {
		int k = 0;
		for (int t = 0; t < drums.length; t++) {
			Drum drum = drums[t];
			double inner = t + 1 < drums.length ? drums[t + 1].radius() : -1;
			int span = (int) Math.ceil(drum.radius());
			for (int h = 1; h <= drum.height(); h++) {
				int layer = k + h;
				boolean soffit = h == drum.height();
				for (int dx = -span; dx <= span; dx++) {
					for (int dz = -span; dz <= span; dz++) {
						double dist = Math.hypot(dx, dz);
						boolean wall = dist <= drum.radius() && dist > drum.radius() - 1;
						if (dist > drum.radius() || (!wall && !(soffit && dist > inner))) {
							continue;
						}
						// Under a rim block the dissolving south broke away, the top drum's wall goes too
						if (t == 0 && !plan.has(new BlockPos(cx + dx, topY, cz + dz))) {
							continue;
						}
						BlockState state = !wall || drum.kind() == Drum.QUARTZ ? BODY.defaultBlockState()
								: drum.kind() == Drum.GLASS ? GLOW_GLASS.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState();
						plan.put(new BlockPos(cx + dx, topY - layer, cz + dz), state);
						if (wall && drum.kind() == Drum.GLASS && dist > 1) {
							// The light just inside the glass band
							double f = (dist - 1) / dist;
							int lx = (int) Math.round(dx * f), lz = (int) Math.round(dz * f);
							if (Math.hypot(lx, lz) <= drum.radius() - 1) {
								plan.put(new BlockPos(cx + lx, topY - layer, cz + lz), Blocks.SEA_LANTERN);
							}
						}
					}
				}
			}
			k += drum.height();
		}
		BlockPos point = new BlockPos(cx, topY - k - 1, cz);
		plan.put(point, Blocks.CHISELED_QUARTZ_BLOCK);
		for (int i = 1; i <= spire; i++) {
			plan.put(point.below(i), i == spire ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.QUARTZ_PILLAR);
		}
		for (int sx : new int[] {-hang, hang}) {
			for (int sz : new int[] {-hang, hang}) {
				hangLight(plan, new BlockPos(cx + sx, topY - drums[0].height() - 1, cz + sz), 3);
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

	/** One 3-wide slice of a bridge: a thin quartz deck with a half-block lip, a glass lamp over a tucked-in sea lantern. */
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
		boolean lamp = isLampStep(step);
		BlockState edge = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, out.getAxis());
		for (int side = -1; side <= 1; side++) {
			BlockPos p = c.relative(right, side);
			if (side == 0) {
				plan.put(p, lamp ? GLOW_GLASS : FIELD);
				if (lamp) {
					plan.put(p.below(), Blocks.SEA_LANTERN);
				}
			} else {
				// Edges: quartz pillars laid along the bridge, chiseled where the lamp is and where a piece ends
				boolean mark = lamp || isGapStep(step - 1) || isGapStep(step + 1);
				plan.put(p, mark ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : edge);
			}
		}
		if (step > BeginningTuning.PLAZA_RADIUS) {
			for (int side : new int[] {-2, 2}) {
				plan.put(c.relative(right, side), FIELD_SLAB);
			}
		}
	}

	// ---------------------------------------------------------------- the dissolving south

	/**
	 * The south quadrant, where the Sift's gate will one day stand: the plaza's rim wears to teeth and the bridge stub
	 * comes apart in an ordered sequence of pieces drifting off.
	 */
	private static void dissolvingSouth(Plan plan) {
		int y = BeginningTuning.PLAZA_Y;
		int r = BeginningTuning.PLAZA_RADIUS;
		BlockState brickSlab = FIELD_SLAB.defaultBlockState();
		BlockState quartz = BODY.defaultBlockState();
		BlockState slab = FIELD_SLAB.defaultBlockState();
		BlockState slabTop = slab.setValue(SlabBlock.TYPE, SlabType.TOP);

		// Plaza rim: the outer ring on the south side loses blocks and breaks into slabs
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = 6; dz <= r; dz++) {
				BlockPos pos = new BlockPos(dx, y, dz);
				double dist = Math.hypot(dx, dz);
				if (Math.abs(dx) <= 1 || dist < r - 0.8 || dist > r + 0.35 || !plan.has(pos)) {
					continue;
				}
				// Teeth: every other rim block gone, the ones between worn to slabs
				if (Math.abs(dx) % 2 == 0) {
					plan.blocks.remove(pos);
				} else {
					plan.put(pos, brickSlab);
				}
			}
		}

		// The stub, coming apart in order: whole, then pieces thinning to slabs and sinking, the last ones parting
		// left and right as they drift down, mirror-symmetric and on the grid
		for (int z = r; z <= 15; z++) {
			for (int side = -1; side <= 1; side++) {
				plan.put(new BlockPos(side, y, z), side == 0 ? (isLampStep(z) ? GLOW_GLASS.defaultBlockState() : FIELD.defaultBlockState())
						: Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
			}
			if (isLampStep(z)) {
				plan.put(new BlockPos(0, y - 1, z), Blocks.SEA_LANTERN);
			}
			if (z > r) {
				plan.put(new BlockPos(-2, y, z), slab);
				plan.put(new BlockPos(2, y, z), slab);
			}
		}
		// {z, half width, y offset, slab}
		int[][] pieces = {{17, 1, 0, 0}, {18, 1, 0, 0}, {20, 1, 0, 1}, {22, 0, -1, 0}, {24, 0, -1, 1}, {26, 0, -2, 1}};
		for (int[] pc : pieces) {
			for (int side = -pc[1]; side <= pc[1]; side++) {
				plan.put(new BlockPos(side, y + pc[2], pc[0]), pc[3] == 1 ? slab : quartz);
			}
		}
		// {x, y offset, z}: pairs parting from the axis, lower and further apart the further out
		int[][] drift = {{2, -1, 21}, {3, -2, 24}, {4, -3, 27}, {5, -5, 30}};
		for (int[] d : drift) {
			plan.put(new BlockPos(d[0], y + d[1], d[2]), d[1] <= -3 ? slab : quartz);
			plan.put(new BlockPos(-d[0], y + d[1], d[2]), d[1] <= -3 ? slab : quartz);
		}
		plan.put(new BlockPos(0, y - 4, 29), slabTop);
		plan.put(new BlockPos(0, y - 6, 32), slab);
	}

	// ---------------------------------------------------------------- gate islands

	/** A gate's island: a square cut of its dimension in a quartz frame, its strata showing, on a quartz stand. */
	private static void gateIsland(Plan plan, BeginningSanctuaryBuilder.CardinalGate gate) {
		int y = BeginningTuning.PLAZA_Y;
		int d = BeginningTuning.GATE_DISTANCE;
		int half = BeginningTuning.PLATFORM_HALF;
		int cx = gate.cardinal().getStepX() * d;
		int cz = gate.cardinal().getStepZ() * d;
		Identifier dim = gate.dimensionId();
		boolean overworld = BeginningTuning.OVERWORLD_ID.equals(dim);
		boolean nether = BeginningTuning.NETHER_ID.equals(dim);
		Direction out = gate.cardinal();
		Direction right = out.getClockWise();

		for (int u = -half; u <= half; u++) {
			for (int v = -half; v <= half; v++) {
				int x = cx + right.getStepX() * u + out.getStepX() * v;
				int z = cz + right.getStepZ() * u + out.getStepZ() * v;
				BlockPos p = new BlockPos(x, y, z);
				boolean edgeU = Math.abs(u) == half, edgeV = Math.abs(v) == half;
				if (edgeU && edgeV) {
					plan.put(p, Blocks.CHISELED_QUARTZ_BLOCK);
				} else if (edgeU || edgeV) {
					// The frame: pillars laid along each side; the bridge comes in through a chiseled threshold
					boolean threshold = v == -half && Math.abs(u) <= 1;
					plan.put(p, threshold ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()
							: Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
									(edgeV ? right : out).getAxis()));
				} else if (u == 0 && v == 0) {
					plan.put(p, overworld ? Blocks.SEA_LANTERN : nether ? Blocks.SHROOMLIGHT : Blocks.PURPUR_BLOCK);
				} else if (Math.abs(u) <= 1) {
					plan.put(p, pathFor(dim));
				} else {
					plan.put(p, groundFor(dim, u));
					specimenDetail(plan, dim, p.above(), u, v);
				}
			}
		}

		// Corner lamps on the frame
		for (int su : new int[] {-half, half}) {
			for (int sv : new int[] {-half, half}) {
				BlockPos base = new BlockPos(cx + right.getStepX() * su + out.getStepX() * sv, y + 1,
						cz + right.getStepZ() * su + out.getStepZ() * sv);
				if (overworld) {
					plan.put(base, Blocks.MOSSY_STONE_BRICK_WALL);
					plan.put(base.above(), Blocks.VERDANT_FROGLIGHT);
				} else if (nether) {
					plan.put(base, Blocks.POLISHED_BLACKSTONE_WALL);
					plan.put(base.above(), Blocks.SHROOMLIGHT);
				} else {
					plan.put(base, Blocks.PURPUR_PILLAR);
					plan.detail(base.above(), Blocks.END_ROD.defaultBlockState());
				}
			}
		}

		putGateFrame(plan, gate);

		// The cut: native strata in clean bands under the top (only the faces are built)
		Block[] strata = overworld ? new Block[] {Blocks.DIRT, Blocks.STONE, Blocks.STONE, Blocks.DEEPSLATE}
				: nether ? new Block[] {Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.BASALT, Blocks.BLACKSTONE}
				: new Block[] {Blocks.END_STONE, Blocks.END_STONE, Blocks.END_STONE, Blocks.OBSIDIAN};
		for (int k = 1; k <= strata.length; k++) {
			for (int dx = -half; dx <= half; dx++) {
				for (int dz = -half; dz <= half; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) == half) {
						BlockState band = strata[k - 1].defaultBlockState();
						if (band.getBlock() instanceof RotatedPillarBlock) {
							band = band.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
						}
						plan.put(new BlockPos(cx + dx, y - k, cz + dz), band);
					}
				}
			}
		}
		// The quartz stand: a full plate under the cut, then square steps in to a spire
		int base = y - strata.length - 1;
		for (int h = half; h >= 1; h--) {
			for (int dx = -h; dx <= h; dx++) {
				for (int dz = -h; dz <= h; dz++) {
					boolean shell = Math.max(Math.abs(dx), Math.abs(dz)) >= h - 1 || h == half;
					if (shell) {
						plan.put(new BlockPos(cx + dx, base - (half - h), cz + dz), h == half && Math.max(Math.abs(dx), Math.abs(dz)) == half
								? Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Math.abs(dx) == half ? Direction.Axis.Z : Direction.Axis.X)
								: BODY.defaultBlockState());
					}
				}
			}
		}
		BlockPos point = new BlockPos(cx, base - half, cz);
		plan.put(point, Blocks.CHISELED_QUARTZ_BLOCK);
		plan.put(point.below(), Blocks.QUARTZ_PILLAR);
		plan.put(point.below(2), Blocks.CHISELED_QUARTZ_BLOCK);
	}

	/** A specimen's ground: its dimension's surface. */
	private static Block groundFor(Identifier dim, int u) {
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			return Blocks.GRASS_BLOCK;
		}
		if (BeginningTuning.NETHER_ID.equals(dim)) {
			return u < 0 ? Blocks.CRIMSON_NYLIUM : Blocks.WARPED_NYLIUM;
		}
		return Blocks.END_STONE;
	}

	/** A specimen's path from the bridge to the gate: its dimension's built stone. */
	private static Block pathFor(Identifier dim) {
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			return Blocks.MOSSY_STONE_BRICKS;
		}
		if (BeginningTuning.NETHER_ID.equals(dim)) {
			return Blocks.POLISHED_BLACKSTONE_BRICKS;
		}
		return Blocks.END_STONE_BRICKS;
	}

	/** A few plants on a specimen's ground, placed in a fixed symmetric pattern. */
	private static void specimenDetail(Plan plan, Identifier dim, BlockPos above, int u, int v) {
		boolean spot = Math.abs(u) == 3 && (v == -2 || v == 2);
		if (!spot) {
			return;
		}
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			plan.detail(above, (v < 0 ? Blocks.LILY_OF_THE_VALLEY : Blocks.CORNFLOWER).defaultBlockState());
		} else if (BeginningTuning.NETHER_ID.equals(dim)) {
			plan.detail(above, (u < 0 ? Blocks.CRIMSON_FUNGUS : Blocks.WARPED_FUNGUS).defaultBlockState());
		} else if (v > 0) {
			chorus(plan, above, 1);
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
			boolean lamp = i % 5 == 2;
			for (int side = -1; side <= 1; side++) {
				BlockPos pos = new BlockPos(side, y, z);
				plan.put(pos, side == 0 ? (lamp ? GLOW_GLASS.defaultBlockState() : FIELD.defaultBlockState())
						: lamp ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()
						: Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
				if (side == 0 && rises) {
					plan.put(pos.above(), stair(FIELD_STAIRS, Direction.NORTH, Half.BOTTOM));
				}
				if (side == 0 && lamp) {
					plan.put(pos.below(), Blocks.SEA_LANTERN);
				}
			}
			if (i > 2 && !rises) {
				plan.put(new BlockPos(-2, y, z), FIELD_SLAB);
				plan.put(new BlockPos(2, y, z), FIELD_SLAB);
			}
		}

		// Elevated Finality Island (circular platform at z = -74, y = 74): quartz bricks, a pillar rim, glass rays, gold at their ends
		for (int dx = -islandR; dx <= islandR; dx++) {
			for (int dz = -islandR; dz <= islandR; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist > islandR + 0.35) {
					continue;
				}
				boolean path = dx == 0 || dz == 0;
				int along = Math.abs(dx + dz);
				BlockPos p = new BlockPos(dx, targetY, islandZ + dz);
				if (path && dist >= islandR - 0.8 && dz != islandR) {
					plan.put(p, Blocks.GOLD_BLOCK);
				} else if (dist >= islandR - 0.65) {
					plan.put(p, rimPillar(dx, dz));
				} else if (path && along >= 2 && dist < islandR - 0.8) {
					plan.put(p, GLOW_GLASS);
				} else {
					plan.put(p, FIELD);
				}
			}
		}
		lip(plan, 0, targetY, islandZ, islandR, false);
		coreTiers(plan, 0, targetY, islandZ, new Drum[] {new Drum(islandR + 0.35, 2, Drum.PILLARS), new Drum(4.35, 2, Drum.GLASS),
				new Drum(2.0, 2, Drum.QUARTZ)}, 4, 3);
		for (int dx = -islandR; dx <= islandR; dx++) {
			for (int dz = -islandR; dz <= islandR; dz++) {
				BlockState top = plan.blocks.get(new BlockPos(dx, targetY, islandZ + dz));
				if (top != null && top.is(GLOW_GLASS)) {
					plan.put(new BlockPos(dx, targetY - 1, islandZ + dz), Blocks.SEA_LANTERN);
				}
			}
		}

		// Four obelisks capped with cold light
		for (int[] o : new int[][] {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
			plan.put(new BlockPos(o[0], targetY + 1, islandZ + o[1]), Blocks.CHISELED_QUARTZ_BLOCK);
			plan.put(new BlockPos(o[0], targetY + 2, islandZ + o[1]), Blocks.QUARTZ_PILLAR);
			plan.put(new BlockPos(o[0], targetY + 3, islandZ + o[1]), Blocks.QUARTZ_PILLAR);
			plan.put(new BlockPos(o[0], targetY + 4, islandZ + o[1]), COLD_LIGHT);
		}

		// The pedestal's dais: stairs rising to it on four sides, cold light flush in the corners
		BlockPos ped = BeginningSanctuaryBuilder.FINALITY_PEDESTAL;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				BlockPos p = ped.offset(dx, 0, dz);
				if (dx != 0 && dz != 0) {
					plan.put(p.below(), COLD_LIGHT);
				} else {
					plan.put(p, stair(FIELD_STAIRS, inward(dx, dz), Half.BOTTOM));
				}
			}
		}

		// Central Finality Pedestal (the Totem of Unending statue is set on top by the builder)
		plan.put(ped, Blocks.CHISELED_QUARTZ_BLOCK);
		return plan.done();
	}

	// ---------------------------------------------------------------- shared pieces

				private static void chorus(Plan plan, BlockPos base, int height) {
		for (int i = 0; i < height; i++) {
			plan.detail(base.above(i), Blocks.CHORUS_PLANT.defaultBlockState()
					.setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true));
		}
		plan.detail(base.above(height), Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
	}

	/** A pearlescent froglight hung on a chain: the core's cold lamp. */
	private static void hangLight(Plan plan, BlockPos top, int chain) {
		for (int i = 0; i < chain; i++) {
			plan.detail(top.below(i), Blocks.IRON_CHAIN.defaultBlockState());
		}
		plan.detail(top.below(chain), COLD_LIGHT.defaultBlockState());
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
