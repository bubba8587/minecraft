// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jspecify.annotations.Nullable;

/**
 * Constructs the open-air floating sanctuary, bridges, 3 cardinal 5x5 gates, the dissolving south quadrant, clouds,
 * and post-Finality 5th bridge & Finality Island in The Beginning
 * (specs/totems-artifacts/the-beginning.md).
 */
public final class BeginningSanctuaryBuilder {
	/** One of the 12 outer ring plinths around the central plaza. */
	public record Plinth(TotemType type, BlockPos plinthPos, BlockPos statuePos, Direction runeFace, Block accentBlock, int runeId) {
	}

	/** One of the 3 standing cardinal dimension gates in The Beginning. */
	public record CardinalGate(Identifier dimensionId, Direction cardinal, BlockPos origin, Direction.Axis axis,
			Direction frontFace, Block frameBlock, Block accentBlock, Block keystoneBlock, BlockPos landingPos) {
	}

	public static final BlockPos PLAZA_SPAWN = new BlockPos(0, BeginningTuning.PLAZA_Y + 1, 4);
	public static final BlockPos HEART_ALTAR_BASE = new BlockPos(0, BeginningTuning.PLAZA_Y + 2, 0);
	public static final BlockPos HEART_ALTAR_STATUE = new BlockPos(0, BeginningTuning.PLAZA_Y + 3, 0);
	public static final BlockPos FINALITY_PEDESTAL = new BlockPos(0, BeginningTuning.FINALITY_ISLAND_Y + 1, BeginningTuning.FINALITY_ISLAND_Z);
	public static final BlockPos FINALITY_STATUE = new BlockPos(0, BeginningTuning.FINALITY_ISLAND_Y + 2, BeginningTuning.FINALITY_ISLAND_Z);

	public static final List<Plinth> PLINTHS = buildPlinthSpecs();
	public static final List<CardinalGate> GATES = buildGateSpecs();

	private BeginningSanctuaryBuilder() {
	}

	private static List<Plinth> buildPlinthSpecs() {
		int y = BeginningTuning.PLAZA_Y;
		List<Plinth> list = new ArrayList<>(12);
		// Three per quadrant, mirror-symmetric round the four bridges, all about 8.5 from the altar
		list.add(plinth(TotemType.WARDING, 3, y, -8, Direction.SOUTH, Blocks.IRON_BLOCK, 22));
		list.add(plinth(TotemType.KEEPING, 6, y, -6, Direction.SOUTH, Blocks.CRYING_OBSIDIAN, 10));
		list.add(plinth(TotemType.GATHERING, 8, y, -3, Direction.WEST, Blocks.COPPER_BLOCK.waxed().oxidized(), 6));
		list.add(plinth(TotemType.FORTIFICATION, 8, y, 3, Direction.WEST, Blocks.POLISHED_BLACKSTONE, 5));
		list.add(plinth(TotemType.GROWTH, 6, y, 6, Direction.NORTH, Blocks.MOSS_BLOCK, 17));
		list.add(plinth(TotemType.SEEKING, 3, y, 8, Direction.NORTH, Blocks.LAPIS_BLOCK, 18));
		list.add(plinth(TotemType.SIFTING, -3, y, 8, Direction.NORTH, Blocks.WARPED_WART_BLOCK, 24));
		list.add(plinth(TotemType.END, -6, y, 6, Direction.NORTH, Blocks.PURPUR_BLOCK, 4));
		list.add(plinth(TotemType.HERDING, -8, y, 3, Direction.EAST, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED), 7));
		list.add(plinth(TotemType.CLEAR_SKIES, -8, y, -3, Direction.EAST, Blocks.QUARTZ_BLOCK, 2));
		list.add(plinth(TotemType.NORTH_WIND, -6, y, -6, Direction.SOUTH, Blocks.PACKED_ICE, 13));
		list.add(plinth(TotemType.UNDYING, -3, y, -8, Direction.SOUTH, Blocks.GOLD_BLOCK, 20));
		return List.copyOf(list);
	}

	/** Statue spots of the 11 plinths before layout version 2 (old-world migration only). */
	private static final Map<TotemType, BlockPos> OLD_STATUE_SPOTS = Map.ofEntries(
			Map.entry(TotemType.WARDING, new BlockPos(4, BeginningTuning.PLAZA_Y + 2, -7)),
			Map.entry(TotemType.KEEPING, new BlockPos(6, BeginningTuning.PLAZA_Y + 2, -5)),
			Map.entry(TotemType.GATHERING, new BlockPos(7, BeginningTuning.PLAZA_Y + 2, -3)),
			Map.entry(TotemType.FORTIFICATION, new BlockPos(7, BeginningTuning.PLAZA_Y + 2, 3)),
			Map.entry(TotemType.GROWTH, new BlockPos(6, BeginningTuning.PLAZA_Y + 2, 5)),
			Map.entry(TotemType.SEEKING, new BlockPos(4, BeginningTuning.PLAZA_Y + 2, 7)),
			Map.entry(TotemType.END, new BlockPos(-4, BeginningTuning.PLAZA_Y + 2, 7)),
			Map.entry(TotemType.HERDING, new BlockPos(-6, BeginningTuning.PLAZA_Y + 2, 5)),
			Map.entry(TotemType.CLEAR_SKIES, new BlockPos(-7, BeginningTuning.PLAZA_Y + 2, 3)),
			Map.entry(TotemType.NORTH_WIND, new BlockPos(-7, BeginningTuning.PLAZA_Y + 2, -3)),
			Map.entry(TotemType.UNDYING, new BlockPos(-5, BeginningTuning.PLAZA_Y + 2, -6)));

	/** The Totem of Sifting's plinth: its statue stands there from the start and can't be taken off. */
	public static Plinth siftingPlinth() {
		for (Plinth p : PLINTHS) {
			if (p.type() == TotemType.SIFTING) {
				return p;
			}
		}
		throw new IllegalStateException("no Sifting plinth");
	}

	/** The pre-placed Sifting statue, looking out over the dissolving south quadrant. */
	public static BlockState siftingStatue() {
		return TotemStatueBlock.stateFor(TotemType.SIFTING).setValue(TotemStatueBlock.FACING, Direction.SOUTH);
	}

	private static Plinth plinth(TotemType type, int x, int y, int z, Direction runeFace, Block accent, int runeId) {
		BlockPos p = new BlockPos(x, y + 1, z);
		return new Plinth(type, p, p.above(), runeFace, accent, runeId);
	}

	private static List<CardinalGate> buildGateSpecs() {
		int y = BeginningTuning.PLAZA_Y;
		int d = BeginningTuning.GATE_DISTANCE;
		return List.of(
				new CardinalGate(BeginningTuning.OVERWORLD_ID, Direction.NORTH, new BlockPos(-2, y + 1, -d - 1), Direction.Axis.X,
						Direction.SOUTH, Blocks.MOSSY_STONE_BRICKS, Blocks.EMERALD_BLOCK, Blocks.CHISELED_STONE_BRICKS, new BlockPos(0, y + 1, -d + 2)),
				new CardinalGate(BeginningTuning.NETHER_ID, Direction.EAST, new BlockPos(d + 1, y + 1, -2), Direction.Axis.Z,
						Direction.WEST, Blocks.POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.CHISELED_POLISHED_BLACKSTONE, new BlockPos(d - 2, y + 1, 0)),
				new CardinalGate(BeginningTuning.END_ID, Direction.WEST, new BlockPos(-d - 1, y + 1, -2), Direction.Axis.Z,
						Direction.EAST, Blocks.PURPUR_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.END_STONE_BRICKS, new BlockPos(-d + 2, y + 1, 0))
		);
	}

	/** Builds the entire initial sanctuary and returns the canonical block map for self-healing. */
	public static Map<BlockPos, BlockState> buildSanctuary(ServerLevel level) {
		Map<BlockPos, BlockState> layout = sanctuaryLayout();
		apply(level, layout);
		for (Plinth p : PLINTHS) {
			reapplyPlinthRune(level, p);
		}
		return layout;
	}

	private static @Nullable Map<BlockPos, BlockState> sanctuaryLayout;
	private static @Nullable Map<BlockPos, BlockState> finalityLayout;

	/** The sanctuary's canonical blocks (plaza, altar, plinths, bridges, platforms, gate frames, clouds). */
	public static synchronized Map<BlockPos, BlockState> sanctuaryLayout() {
		if (sanctuaryLayout == null) {
			sanctuaryLayout = java.util.Collections.unmodifiableMap(computeSanctuaryLayout());
		}
		return sanctuaryLayout;
	}

	/** The Finality bridge and island's canonical blocks (the statue excluded). */
	public static synchronized Map<BlockPos, BlockState> finalityLayout() {
		if (finalityLayout == null) {
			finalityLayout = java.util.Collections.unmodifiableMap(computeFinalityLayout());
		}
		return finalityLayout;
	}

	/** The canonical block at {@code pos}, or null if the sanctuary holds nothing there. */
	public static @Nullable BlockState canonical(BlockPos pos, boolean finality) {
		BlockState s = sanctuaryLayout().get(pos);
		if (s == null && finality) {
			s = finalityLayout().get(pos);
		}
		return s;
	}

	private static void apply(ServerLevel level, Map<BlockPos, BlockState> layout) {
		layout.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
	}

	private static Map<BlockPos, BlockState> computeSanctuaryLayout() {
		Map<BlockPos, BlockState> layout = new LinkedHashMap<>();
		int y = BeginningTuning.PLAZA_Y;

		// Central circular plaza (radius 11)
		int r = BeginningTuning.PLAZA_RADIUS;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist > r + 0.35) {
					continue;
				}
				BlockState floor;
				if (dist >= r - 0.8) {
					floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
				} else if (dx == 0 || dz == 0) {
					floor = (Math.abs(dx) == 5 || Math.abs(dz) == 5)
							? Blocks.SEA_LANTERN.defaultBlockState()
							: Blocks.SMOOTH_QUARTZ.defaultBlockState();
				} else if (Math.abs(dist - 8.0) < 0.75) {
					floor = Blocks.CALCITE.defaultBlockState();
				} else {
					floor = ((dx + dz) & 1) == 0
							? Blocks.SMOOTH_QUARTZ.defaultBlockState()
							: Blocks.QUARTZ_BLOCK.defaultBlockState();
				}
				put(layout, new BlockPos(dx, y, dz), floor);
				if (dist <= r - 1.5) {
					put(layout, new BlockPos(dx, y - 1, dz), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
				}
				if (dist <= 5.2) {
					put(layout, new BlockPos(dx, y - 2, dz), Blocks.DEEPSLATE_TILES.defaultBlockState());
				}
			}
		}
		// Underside crystal lantern core
		put(layout, new BlockPos(0, y - 3, 0), Blocks.AMETHYST_BLOCK.defaultBlockState());
		put(layout, new BlockPos(0, y - 4, 0), Blocks.SEA_LANTERN.defaultBlockState());

		// Central Heart Altar (emerald, amethyst, quartz)
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
				BlockState dais = corner
						? Blocks.AMETHYST_BLOCK.defaultBlockState()
						: (dx == 0 && dz == 0
								? Blocks.EMERALD_BLOCK.defaultBlockState()
								: Blocks.QUARTZ_BRICKS.defaultBlockState());
				put(layout, new BlockPos(dx, y + 1, dz), dais);
			}
		}
		put(layout, HEART_ALTAR_BASE, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
		// Four decorative glowing amethyst accents around the dais
		put(layout, new BlockPos(2, y, 0), Blocks.EMERALD_BLOCK.defaultBlockState());
		put(layout, new BlockPos(-2, y, 0), Blocks.EMERALD_BLOCK.defaultBlockState());
		put(layout, new BlockPos(0, y, 2), Blocks.EMERALD_BLOCK.defaultBlockState());
		put(layout, new BlockPos(0, y, -2), Blocks.EMERALD_BLOCK.defaultBlockState());

		// 12 Outer Ring Plinths; the Sifting statue stands on its own from the start
		for (Plinth p : PLINTHS) {
			put(layout, p.plinthPos().below(), p.accentBlock().defaultBlockState());
			put(layout, p.plinthPos(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
		}
		put(layout, siftingPlinth().statuePos(), siftingStatue());

		// Three narrow floating cardinal bridges (3 wide)
		int bridgeStart = BeginningTuning.PLAZA_RADIUS;
		int bridgeEnd = BeginningTuning.GATE_DISTANCE - BeginningTuning.PLATFORM_HALF;
		for (int step = bridgeStart; step <= bridgeEnd; step++) {
			boolean lamp = isLampStep(step);
			buildBridgeSlice(layout, 0, y, -step, Direction.Axis.Z, lamp);
			buildBridgeSlice(layout, step, y, 0, Direction.Axis.X, lamp);
			buildBridgeSlice(layout, -step, y, 0, Direction.Axis.X, lamp);
		}

		// South: the plaza's edge and a bridge stub crumble away into the void
		buildDissolvingSouth(layout);

		// Three open-air square platforms + standing 5x5 Rune Gates
		for (CardinalGate gate : GATES) {
			buildGatePlatform(layout, gate);
		}

		// Soft blocky clouds floating around the bottom of the void
		buildClouds(layout);

		return layout;
	}

	private static boolean isLampStep(int step) {
		return (step - BeginningTuning.PLAZA_RADIUS) % 7 == 3;
	}

	/** A fixed 0..1 value per block (the same in every world), for the dissolving pattern. */
	static double crumble(int x, int y, int z, int salt) {
		long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ salt * 2654435761L;
		h ^= h >>> 13;
		h *= 0x5bd1e995L;
		h ^= h >>> 15;
		return ((h >>> 8) & 0xFFFF) / 65536.0;
	}

	/**
	 * The south quadrant, where the Sift's gate will one day stand: the plaza's rim cracks, and the bridge stub
	 * thins out, gaps widening and blocks breaking into slabs, with loose fragments drifting off, gone well before
	 * the old platform.
	 */
	private static void buildDissolvingSouth(Map<BlockPos, BlockState> layout) {
		int y = BeginningTuning.PLAZA_Y;
		int r = BeginningTuning.PLAZA_RADIUS;
		BlockState deepslate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
		BlockState deepslateBottom = Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState();
		BlockState deepslateTop = deepslateBottom.setValue(SlabBlock.TYPE, SlabType.TOP);
		BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
		BlockState quartzBottom = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();

		// Plaza rim: the outer ring on the south side loses blocks and breaks into slabs
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = 6; dz <= r; dz++) {
				BlockPos pos = new BlockPos(dx, y, dz);
				double dist = Math.hypot(dx, dz);
				if (Math.abs(dx) <= 1 || dist < r - 0.8 || dist > r + 0.35 || !layout.containsKey(pos)) {
					continue;
				}
				double c = crumble(dx, y, dz, 1);
				if (c < 0.28) {
					layout.remove(pos);
				} else if (c < 0.55) {
					put(layout, pos, deepslateBottom);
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
				double c = crumble(side, y, z, 2);
				if (c >= keep) {
					continue;
				}
				boolean slab = crumble(side, y, z, 3) < t * 0.9;
				BlockState block = centre
						? (isLampStep(z) && !slab ? Blocks.SEA_LANTERN.defaultBlockState() : (slab ? quartzBottom : quartz))
						: (slab ? deepslateBottom : deepslate);
				put(layout, pos, block);
				if (centre && !slab && crumble(0, y - 1, z, 4) < 1.0 - t) {
					put(layout, pos.below(), deepslateTop);
				}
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
				case 0 -> i < 5 ? deepslate : deepslateBottom;
				case 1 -> quartzBottom;
				case 2 -> i < 5 ? quartz : deepslateTop;
				default -> Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState()
						.setValue(StairBlock.FACING, i % 8 == 3 ? Direction.EAST : Direction.WEST);
			};
			put(layout, new BlockPos(f[0], y + f[1], f[2]), block);
		}
	}

	/**
	 * Old worlds (layout before version 2): moves statues from the 11 old plinth spots to the 12 new plinths, clears
	 * the old plinths and the old south bridge, platform and gate, and puts the whole current layout in place.
	 */
	public static void migrateLayout(ServerLevel level, BeginningState state) {
		Map<BlockPos, BlockState> layout = sanctuaryLayout();
		Map<TotemType, BlockState> statues = new java.util.EnumMap<>(TotemType.class);
		for (Map.Entry<TotemType, BlockPos> e : OLD_STATUE_SPOTS.entrySet()) {
			BlockState s = level.getBlockState(e.getValue());
			if (s.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(s) == e.getKey()) {
				statues.put(e.getKey(), s);
			}
			// Statue first, so it can't pop off as an item when its plinth goes
			for (BlockPos p : List.of(e.getValue(), e.getValue().below())) {
				if (!layout.containsKey(p)) {
					level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		// The old south bridge, platform, gate frame and portal
		int y = BeginningTuning.PLAZA_Y;
		int d = BeginningTuning.GATE_DISTANCE;
		int half = BeginningTuning.PLATFORM_HALF;
		for (int z = BeginningTuning.PLAZA_RADIUS - 2; z <= d + half; z++) {
			for (int x = -half; x <= half; x++) {
				for (int dy = -1; dy <= BeginningPatterns.HEIGHT + 1; dy++) {
					BlockPos p = new BlockPos(x, y + dy, z);
					if (!layout.containsKey(p) && !level.getBlockState(p).isAir()) {
						level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		apply(level, layout);
		for (Plinth p : PLINTHS) {
			BlockState s = statues.get(p.type());
			if (s != null) {
				level.setBlock(p.statuePos(), s, Block.UPDATE_ALL);
			}
			reapplyPlinthRune(level, p);
		}
	}

	private static void buildBridgeSlice(Map<BlockPos, BlockState> layout,
			int cx, int y, int cz, Direction.Axis along, boolean lamp) {
		for (int side = -1; side <= 1; side++) {
			BlockPos pos = along == Direction.Axis.Z ? new BlockPos(cx + side, y, cz) : new BlockPos(cx, y, cz + side);
			BlockState state;
			if (side == 0) {
				state = lamp ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
			} else {
				state = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
			}
			put(layout, pos, state);
			if (side == 0) {
				put(layout, pos.below(), Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
			}
		}
	}

	private static void buildGatePlatform(Map<BlockPos, BlockState> layout, CardinalGate gate) {
		int y = BeginningTuning.PLAZA_Y;
		int d = BeginningTuning.GATE_DISTANCE;
		int cx = gate.cardinal().getStepX() * d;
		int cz = gate.cardinal().getStepZ() * d;
		int half = BeginningTuning.PLATFORM_HALF;

		Block deck = deckBlockFor(gate.dimensionId());
		Block trim = trimBlockFor(gate.dimensionId());

		for (int dx = -half; dx <= half; dx++) {
			for (int dz = -half; dz <= half; dz++) {
				boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
				boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
				BlockState state;
				if (corner) {
					state = gate.accentBlock().defaultBlockState();
				} else if (edge) {
					state = trim.defaultBlockState();
				} else if (dx == 0 && dz == 0) {
					state = Blocks.SEA_LANTERN.defaultBlockState();
				} else {
					state = deck.defaultBlockState();
				}
				put(layout, new BlockPos(cx + dx, y, cz + dz), state);
				if (Math.abs(dx) <= half - 1 && Math.abs(dz) <= half - 1) {
					put(layout, new BlockPos(cx + dx, y - 1, cz + dz), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
				}
			}
		}

		putGateFrame(layout, gate);
	}

	/** Standing 5x5 Rune Gate frame: accent corners, plain keystones, frame blocks between. */
	private static void putGateFrame(Map<BlockPos, BlockState> layout, CardinalGate gate) {
		int last = BeginningPatterns.WIDTH - 1;
		for (int[] uv : BeginningPatterns.RUNE_SLOTS) {
			boolean corner = (uv[0] == 0 || uv[0] == last) && (uv[1] == 0 || uv[1] == BeginningPatterns.HEIGHT - 1);
			Block block = corner ? gate.accentBlock() : gate.frameBlock();
			put(layout, BeginningPatterns.at(gate.origin(), gate.axis(), uv[0], uv[1]), block.defaultBlockState());
		}
		for (BlockPos kp : BeginningPatterns.keystonePositions(gate.origin(), gate.axis())) {
			put(layout, kp, gate.keystoneBlock().defaultBlockState());
		}
	}

	private static Block deckBlockFor(Identifier dim) {
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			return Blocks.STONE_BRICKS;
		}
		if (BeginningTuning.NETHER_ID.equals(dim)) {
			return Blocks.POLISHED_BLACKSTONE_BRICKS;
		}
		return Blocks.END_STONE_BRICKS;
	}

	private static Block trimBlockFor(Identifier dim) {
		if (BeginningTuning.OVERWORLD_ID.equals(dim)) {
			return Blocks.MOSSY_STONE_BRICKS;
		}
		if (BeginningTuning.NETHER_ID.equals(dim)) {
			return Blocks.POLISHED_BLACKSTONE;
		}
		return Blocks.PURPUR_BLOCK;
	}

	private static void buildClouds(Map<BlockPos, BlockState> layout) {
		int cy = BeginningTuning.CLOUD_Y;
		int[][] clusters = {
				{-22, cy, -18, 5, 3}, {20, cy - 1, -22, 6, 3}, {-24, cy + 1, 16, 5, 4},
				{22, cy, 20, 6, 3}, {0, cy - 2, -24, 5, 3}, {0, cy - 2, 24, 5, 3},
				{-26, cy - 1, 0, 4, 5}, {26, cy - 1, 0, 4, 5}, {-14, cy - 2, -46, 5, 4},
				{14, cy - 2, -46, 5, 4}, {-10, cy + 1, -68, 5, 3}, {10, cy + 1, -68, 5, 3}
		};
		BlockState cloudShell = Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState();
		BlockState cloudCore = Blocks.SNOW_BLOCK.defaultBlockState();
		for (int[] c : clusters) {
			int cx = c[0], y = c[1], cz = c[2], rx = c[3], rz = c[4];
			for (int dx = -rx; dx <= rx; dx++) {
				for (int dz = -rz; dz <= rz; dz++) {
					double n = (dx * dx) / (double) (rx * rx) + (dz * dz) / (double) (rz * rz);
					if (n <= 1.0) {
						put(layout, new BlockPos(cx + dx, y, cz + dz), n <= 0.45 ? cloudCore : cloudShell);
						if (n <= 0.35) {
							put(layout, new BlockPos(cx + dx, y + 1, cz + dz), cloudShell);
						}
					}
				}
			}
		}
	}

	/** Builds the 5th ascending bridge behind the Overworld Gate and the elevated Finality Island. */
	public static Map<BlockPos, BlockState> buildFinalityBridgeAndIsland(ServerLevel level) {
		Map<BlockPos, BlockState> added = finalityLayout();
		apply(level, added);
		level.setBlock(FINALITY_STATUE, TotemStatueBlock.stateFor(TotemType.UNENDING).setValue(TotemStatueBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		return added;
	}

	private static Map<BlockPos, BlockState> computeFinalityLayout() {
		Map<BlockPos, BlockState> added = new LinkedHashMap<>();
		int startZ = BeginningTuning.FINALITY_BRIDGE_START_Z;
		int startY = BeginningTuning.PLAZA_Y;
		int targetY = BeginningTuning.FINALITY_ISLAND_Y;
		int islandZ = BeginningTuning.FINALITY_ISLAND_Z;
		int islandR = BeginningTuning.FINALITY_ISLAND_RADIUS;
		int bridgeEndZ = islandZ + islandR;

		// Ascending 5th bridge (z from -41 to -67, rising 10 blocks smoothly)
		int totalSteps = startZ - bridgeEndZ;
		for (int i = 0; i <= totalSteps; i++) {
			int z = startZ - i;
			int y = startY + (i * (targetY - startY)) / totalSteps;
			int nextY = (i < totalSteps) ? startY + ((i + 1) * (targetY - startY)) / totalSteps : y;
			boolean rises = nextY > y;
			for (int side = -1; side <= 1; side++) {
				BlockPos pos = new BlockPos(side, y, z);
				BlockState state;
				if (side == 0) {
					state = (i % 5 == 2) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
				} else {
					state = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
				}
				put(added, pos, state);
				if (rises && side == 0) {
					put(added, pos.above(), Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
				}
				if (side == 0) {
					put(added, pos.below(), Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
				}
			}
		}

		// Elevated Finality Island (circular/octagonal platform at z = -74, y = 74)
		for (int dx = -islandR; dx <= islandR; dx++) {
			for (int dz = -islandR; dz <= islandR; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist > islandR + 0.35) {
					continue;
				}
				BlockState floor;
				if (dist >= islandR - 0.8) {
					floor = Blocks.GOLD_BLOCK.defaultBlockState();
				} else if (dx == 0 || dz == 0) {
					floor = Blocks.SEA_LANTERN.defaultBlockState();
				} else if (Math.abs(dist - 4.0) < 0.75) {
					floor = Blocks.AMETHYST_BLOCK.defaultBlockState();
				} else {
					floor = ((dx + dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
				}
				put(added, new BlockPos(dx, targetY, islandZ + dz), floor);
				if (dist <= islandR - 1.5) {
					put(added, new BlockPos(dx, targetY - 1, islandZ + dz), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
				}
			}
		}

		// Four slender glowing corner obelisks on Finality Island
		int[][] obelisks = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
		for (int[] o : obelisks) {
			put(added, new BlockPos(o[0], targetY + 1, islandZ + o[1]), Blocks.QUARTZ_PILLAR.defaultBlockState());
			put(added, new BlockPos(o[0], targetY + 2, islandZ + o[1]), Blocks.QUARTZ_PILLAR.defaultBlockState());
			put(added, new BlockPos(o[0], targetY + 3, islandZ + o[1]), Blocks.END_ROD.defaultBlockState());
		}

		// Central Finality Pedestal (the Totem of Unending statue is set on top by buildFinalityBridgeAndIsland)
		put(added, FINALITY_PEDESTAL, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());

		return added;
	}

	private static void put(Map<BlockPos, BlockState> map, BlockPos pos, BlockState state) {
		map.put(pos.immutable(), state);
	}

	private static void reapplyPlinthRune(ServerLevel level, Plinth p) {
		Runes.set(level, p.plinthPos(), p.runeFace(), p.runeId());
		BlockState statue = level.getBlockState(p.statuePos());
		boolean filled = statue.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(statue) == p.type();
		Runes.light(level, p.plinthPos(), p.runeFace(), true, filled ? HEART_ALTAR_BASE : null, filled);
	}

	/** Puts back the runes a restored sanctuary block carries: a plinth's rune, or a whole gate's pattern. */
	public static void reapplyRunes(ServerLevel level, BeginningState state, BlockPos pos) {
		Plinth plinth = plinthForBlock(pos);
		if (plinth != null) {
			reapplyPlinthRune(level, plinth);
			return;
		}
		for (CardinalGate gate : GATES) {
			if (BeginningPatterns.allFramePositions(gate.origin(), gate.axis()).contains(pos)) {
				syncGate(level, state, gate);
				return;
			}
		}
	}

	/** Finds the plinth whose statue spot is at {@code pos}, or null. */
	public static Plinth plinthForStatue(BlockPos pos) {
		for (Plinth p : PLINTHS) {
			if (p.statuePos().equals(pos)) {
				return p;
			}
		}
		return null;
	}

	/** Finds the plinth whose pedestal block is at {@code pos}, or null. */
	public static Plinth plinthForBlock(BlockPos pos) {
		for (Plinth p : PLINTHS) {
			if (p.plinthPos().equals(pos)) {
				return p;
			}
		}
		return null;
	}

	/** Finds the cardinal gate whose interior contains {@code pos}, or null. */
	public static CardinalGate gateForInterior(BlockPos pos) {
		for (CardinalGate gate : GATES) {
			if (BeginningPatterns.interiorPositions(gate.origin(), gate.axis()).contains(pos)) {
				return gate;
			}
		}
		return null;
	}

	/** Finds the cardinal gate for a dimension id, or null. */
	public static CardinalGate gateForDimension(Identifier dimensionId) {
		for (CardinalGate gate : GATES) {
			if (gate.dimensionId().equals(dimensionId)) {
				return gate;
			}
		}
		return null;
	}

	/** Syncs a single standing cardinal gate's runes and portal inside The Beginning to match {@code state}. */
	public static void syncGate(ServerLevel beginning, BeginningState state, CardinalGate gate) {
		long worldSeed = beginning.getServer().overworld().getSeed();
		boolean revealed = state.isRevealed(gate.dimensionId());
		boolean linked = state.isLinked(gate.dimensionId());

		List<BlockPos> frame = BeginningPatterns.framePositions(gate.origin(), gate.axis());
		Direction[] faces = BeginningPatterns.facesFor(gate.axis());
		BlockPos center = BeginningPatterns.center(gate.origin(), gate.axis());

		// Keystones stay plain
		List<Runes.Cell> keystoneFaces = new ArrayList<>();
		for (BlockPos kp : BeginningPatterns.keystonePositions(gate.origin(), gate.axis())) {
			for (Direction face : faces) {
				keystoneFaces.add(new Runes.Cell(kp, face));
			}
		}
		Runes.clearFaces(beginning, keystoneFaces);

		if (revealed) {
			int[] pattern = BeginningPatterns.pattern(worldSeed, gate.dimensionId());
			Map<Runes.Cell, BlockPos> toLight = new LinkedHashMap<>();
			for (int i = 0; i < frame.size(); i++) {
				BlockPos fpos = frame.get(i);
				for (Direction face : faces) {
					Runes.set(beginning, fpos, face, pattern[i]);
					toLight.put(new Runes.Cell(fpos, face), linked ? center : null);
				}
			}
			Runes.lightFaces(beginning, true, toLight, false);
		} else {
			List<Runes.Cell> toClear = new ArrayList<>();
			for (BlockPos fpos : frame) {
				for (Direction face : faces) {
					toClear.add(new Runes.Cell(fpos, face));
				}
			}
			Runes.clearFaces(beginning, toClear);
		}

		// Ignite or extinguish interior white portal
		BlockState portalState = linked
				? ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, gate.axis())
				: Blocks.AIR.defaultBlockState();
		for (BlockPos ipos : BeginningPatterns.interiorPositions(gate.origin(), gate.axis())) {
			if (!beginning.getBlockState(ipos).equals(portalState)) {
				beginning.setBlock(ipos, portalState, Block.UPDATE_ALL);
			}
		}
	}
}
