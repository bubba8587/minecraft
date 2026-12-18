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
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Builds and keeps the floating sanctuary (its blocks come from {@link BeginningIsles}): 3 cardinal 5x5 gates,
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
						Direction.EAST, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR, Blocks.END_STONE_BRICKS, new BlockPos(-d + 2, y + 1, 0))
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

	/** The sanctuary's canonical blocks (plaza, altar, plinths, bridges, gate islands, gate frames). */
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
		return BeginningIsles.sanctuary();
	}

	/** A fixed 0..1 value per block (the same in every world), for the dissolving pattern. */
	static double crumble(int x, int y, int z, int salt) {
		long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ salt * 2654435761L;
		h ^= h >>> 13;
		h *= 0x5bd1e995L;
		h ^= h >>> 15;
		return ((h >>> 8) & 0xFFFF) / 65536.0;
	}

	/** The box every layout so far has built in (old block clouds, gate islands, Finality island included). */
	private static final int MIGRATE_MIN_X = -48, MIGRATE_MAX_X = 48, MIGRATE_MIN_Y = 36, MIGRATE_MAX_Y = 84,
			MIGRATE_MIN_Z = -84, MIGRATE_MAX_Z = 48;

	/** Old worlds: moves old-plinth statues, clears what older layouts left, and puts the current layout in place. */
	public static void migrateLayout(ServerLevel level, BeginningState state) {
		Map<BlockPos, BlockState> layout = sanctuaryLayout();
		boolean finality = state.isFinalityUnlocked();
		int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
		Map<TotemType, BlockState> statues = new java.util.EnumMap<>(TotemType.class);
		for (Map.Entry<TotemType, BlockPos> e : OLD_STATUE_SPOTS.entrySet()) {
			BlockState s = level.getBlockState(e.getValue());
			if (s.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(s) == e.getKey()) {
				statues.put(e.getKey(), s);
				level.setBlock(e.getValue(), Blocks.AIR.defaultBlockState(), quiet);
			}
		}
		clearStrays(level, finality, quiet);
		apply(level, layout);
		if (finality) {
			apply(level, finalityLayout());
		}
		for (Plinth p : PLINTHS) {
			BlockState s = statues.get(p.type());
			if (s != null) {
				level.setBlock(p.statuePos(), s, Block.UPDATE_ALL);
			}
			reapplyPlinthRune(level, p);
		}
	}

	/** Clears every block in the sanctuary's box that isn't canonical, a statue, or a gate's interior. */
	private static void clearStrays(ServerLevel level, boolean finality, int flags) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int cx = MIGRATE_MIN_X >> 4; cx <= MIGRATE_MAX_X >> 4; cx++) {
			for (int cz = MIGRATE_MIN_Z >> 4; cz <= MIGRATE_MAX_Z >> 4; cz++) {
				net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunk(cx, cz);
				net.minecraft.world.level.chunk.LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					if (sections[i].hasOnlyAir()) {
						continue;
					}
					int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
					for (int ly = 0; ly < 16; ly++) {
						int y = baseY + ly;
						if (y < MIGRATE_MIN_Y || y > MIGRATE_MAX_Y) {
							continue;
						}
						for (int lx = 0; lx < 16; lx++) {
							int x = (cx << 4) + lx;
							if (x < MIGRATE_MIN_X || x > MIGRATE_MAX_X) {
								continue;
							}
							for (int lz = 0; lz < 16; lz++) {
								int z = (cz << 4) + lz;
								if (z < MIGRATE_MIN_Z || z > MIGRATE_MAX_Z) {
									continue;
								}
								BlockState s = sections[i].getBlockState(lx, ly, lz);
								pos.set(x, y, z);
								if (s.isAir() || s.is(ModBlocks.TOTEM_STATUE) || canonical(pos, finality) != null
										|| (s.is(ModBlocks.BEGINNING_PORTAL) && gateForInterior(pos) != null)) {
									continue;
								}
								level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
							}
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
		return BeginningIsles.finality();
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
