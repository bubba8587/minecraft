// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/**
 * Builds a half-crumbled 5x5 weathered gate frame keeping its half of the seeded Overworld pattern, carved on
 * its front face only so the runes read left to right from there, its plain keystones standing or fallen
 * (specs/totems-artifacts/the-beginning.md).
 */
public class WeatheredGatePiece extends StructurePiece {
	public static final ResourceKey<Structure> STRUCTURE = ResourceKey.create(Registries.STRUCTURE, BubbasTotemsArtifacts.id("weathered_gate"));
	/** Base reach past the frame: along it (each end) and toward each face. */
	static final int APRON_U = 4;
	static final int APRON_S = 5;
	/** Dais reach past the frame: along it (each end) and toward each face. */
	static final int DAIS_U = 1;
	static final int DAIS_S = 2;

	private final BlockPos origin;
	private final Direction front;
	private final long pieceSeed;
	private final int half;

	public WeatheredGatePiece(BlockPos origin, Direction front, long pieceSeed, int half) {
		super(TheBeginning.WEATHERED_GATE_PIECE, 0, box(origin, front));
		this.origin = origin.immutable();
		this.front = front;
		this.pieceSeed = pieceSeed;
		this.half = half;
	}

	public WeatheredGatePiece(CompoundTag tag) {
		super(TheBeginning.WEATHERED_GATE_PIECE, tag);
		this.origin = new BlockPos(tag.getIntOr("ox", 0), tag.getIntOr("oy", 64), tag.getIntOr("oz", 0));
		Direction legacy = "z".equals(tag.getStringOr("axis", "x")) ? Direction.WEST : Direction.SOUTH;
		Direction saved = Direction.byName(tag.getStringOr("front", legacy.getSerializedName()));
		this.front = saved != null && saved.getAxis().isHorizontal() ? saved : legacy;
		this.pieceSeed = tag.getLongOr("seed", 0L);
		this.half = tag.getIntOr("half", 0);
	}

	/** Bottom-left frame corner (u, v = 0) and the side the runes face. */
	public BlockPos origin() {
		return origin;
	}

	public Direction front() {
		return front;
	}

	/** The half of the pattern this gate keeps (0 or 1). */
	public int half() {
		return half;
	}

	public long pieceSeed() {
		return pieceSeed;
	}

	/**
	 * The base's footprint, from the dais level (terrain adaptation's ground: vanilla's beard meets the box's bottom) to above
	 * the frame.
	 */
	private static BoundingBox box(BlockPos origin, Direction front) {
		BlockPos a = WeatheredGateShares.local(origin, front, -APRON_U, -APRON_S, -1);
		BlockPos b = WeatheredGateShares.local(origin, front, BeginningPatterns.WIDTH - 1 + APRON_U, APRON_S, BeginningPatterns.HEIGHT + 2);
		return BoundingBox.fromCorners(a, b);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("ox", origin.getX());
		tag.putInt("oy", origin.getY());
		tag.putInt("oz", origin.getZ());
		tag.putString("front", front.getSerializedName());
		tag.putLong("seed", pieceSeed);
		tag.putInt("half", half);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
			RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
		Direction.Axis axis = BeginningPatterns.axisFacing(front);
		RandomSource rng = RandomSource.create(pieceSeed);
		long worldSeed = level.getSeed();
		int[] pattern = BeginningPatterns.pattern(worldSeed, BeginningTuning.OVERWORLD_ID);
		boolean[] keepRune = WeatheredGateShares.kept(worldSeed, half, pieceSeed);
		boolean[] keepSlot = new boolean[BeginningPatterns.RUNES];
		int[] runeAt = new int[BeginningPatterns.RUNES];
		for (int i = 0; i < BeginningPatterns.RUNES; i++) {
			int s = BeginningPatterns.slotReadFrom(front, i);
			keepSlot[s] = keepRune[i];
			runeAt[s] = pattern[i];
		}

		base(level, chunkBox, rng);

		// Interior cleared; the kept rune stones carved on the front face, worn blank stones holding them up, the rest fallen
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
			if (chunkBox.isInside(ip)) {
				level.setBlock(ip, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		boolean[] standing = WeatheredGateShares.standing(keepSlot);
		List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
		for (int s = 0; s < BeginningPatterns.RUNES; s++) {
			BlockPos fp = frame.get(s);
			BlockState stone = switch (rng.nextInt(3)) {
				case 0 -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
				case 1 -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
				default -> Blocks.STONE_BRICKS.defaultBlockState();
			};
			BlockState worn = rng.nextBoolean() ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
			if (!chunkBox.isInside(fp)) {
				continue;
			}
			if (keepSlot[s]) {
				level.setBlock(fp, stone, Block.UPDATE_CLIENTS);
				Runes.set(level.getChunk(fp), fp, front, runeAt[s], true);
			} else {
				level.setBlock(fp, standing[s] ? worn : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}

		// Plain keystones: the bottom one standing or fallen, the top one only where a lintel stone beside it still stands
		int top = BeginningPatterns.HEIGHT - 1;
		boolean lintel = standing[WeatheredGateShares.slotAt(1, top)] || standing[WeatheredGateShares.slotAt(3, top)];
		List<BlockPos> keystones = BeginningPatterns.keystonePositions(origin, axis);
		int fallen = 0;
		for (int k = 0; k < keystones.size(); k++) {
			BlockPos kp = keystones.get(k);
			boolean stands = rng.nextBoolean() && (BeginningPatterns.KEYSTONES[k][1] < top || lintel);
			fallen += stands ? 0 : 1;
			if (chunkBox.isInside(kp)) {
				level.setBlock(kp, stands ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		fallenStones(level, chunkBox, rng, fallen);
		clearRuneZone(level, chunkBox);
	}

	/** Lays the base: a worn stepped dais, a paved apron crumbling into the ground, two broken posts at the front. */
	private void base(WorldGenLevel level, BoundingBox chunkBox, RandomSource rng) {
		int ground = -2;
		Direction along = BeginningPatterns.axisFacing(front) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
		// Apron: paving set into the ground, sure near the dais and thinning out toward the edge
		for (int u = -APRON_U; u < BeginningPatterns.WIDTH + APRON_U; u++) {
			for (int s = -APRON_S; s <= APRON_S; s++) {
				int du = Math.max(0, Math.max(-DAIS_U - u, u - (BeginningPatterns.WIDTH - 1 + DAIS_U)));
				int ds = Math.max(0, Math.abs(s) - DAIS_S);
				int reach = Math.max(du, ds);
				float roll = rng.nextFloat();
				BlockState paving = paving(rng);
				if (reach == 0) {
					continue;
				}
				float chance = du > 1 && ds > 1 ? 0.2F : reach == 1 ? 0.92F : reach == 2 ? 0.7F : 0.38F;
				BlockPos top = surface(level, WeatheredGateShares.local(origin, front, u, s, ground), 3);
				if (roll < chance && top != null && chunkBox.isInside(top)) {
					level.setBlock(top, paving, Block.UPDATE_CLIENTS);
				}
			}
		}
		// Dais: full stone under the frame, slabs and inward-facing stairs before each face (no snow can lie on them)
		for (int u = -DAIS_U; u < BeginningPatterns.WIDTH + DAIS_U; u++) {
			for (int s = -DAIS_S; s <= DAIS_S; s++) {
				BlockPos pos = WeatheredGateShares.local(origin, front, u, s, -1);
				boolean endU = u < 0 || u >= BeginningPatterns.WIDTH;
				boolean edgeS = Math.abs(s) == DAIS_S;
				float roll = rng.nextFloat();
				BlockState state;
				if (endU && edgeS) {
					state = roll < 0.35F ? Blocks.AIR.defaultBlockState() : rubble(rng);
				} else if (edgeS) {
					state = stairs(rng).setValue(StairBlock.FACING, s > 0 ? front.getOpposite() : front);
				} else if (endU) {
					state = roll < 0.2F ? rubble(rng) : stairs(rng).setValue(StairBlock.FACING, u < 0 ? along : along.getOpposite());
				} else if (s == 0) {
					state = stone(rng);
				} else {
					state = (rng.nextBoolean() ? Blocks.STONE_BRICK_SLAB : Blocks.MOSSY_STONE_BRICK_SLAB).defaultBlockState();
				}
				if (!chunkBox.isInside(pos)) {
					continue;
				}
				level.setBlock(pos, state, Block.UPDATE_CLIENTS);
				// Footing under the dais, down to solid ground
				for (int dy = 1; dy <= 6 && !state.isAir(); dy++) {
					BlockPos under = pos.below(dy);
					BlockState was = level.getBlockState(under);
					if (dy > 1 && !was.isAir() && was.getFluidState().isEmpty() && !was.canBeReplaced()) {
						break;
					}
					level.setBlock(under, dy == 1 ? stone(rng) : Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		// Two broken posts flanking the front
		for (int u : new int[] {-DAIS_U - 1, BeginningPatterns.WIDTH + DAIS_U}) {
			int height = rng.nextInt(4);
			BlockState wall = (rng.nextBoolean() ? Blocks.MOSSY_STONE_BRICK_WALL : Blocks.STONE_BRICK_WALL).defaultBlockState();
			BlockPos foot = surface(level, WeatheredGateShares.local(origin, front, u, DAIS_S + 1, ground), 3);
			for (int y = 1; foot != null && y <= height; y++) {
				BlockPos pos = foot.above(y);
				if (chunkBox.isInside(pos)) {
					level.setBlock(pos, wall, Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	/** Stones fallen from the frame, lying round the apron (fallen keystones among them). */
	private void fallenStones(WorldGenLevel level, BoundingBox chunkBox, RandomSource rng, int fallenKeystones) {
		int count = 3 + rng.nextInt(4);
		for (int n = 0; n < count + fallenKeystones; n++) {
			int u = -APRON_U + 1 + rng.nextInt(BeginningPatterns.WIDTH + 2 * APRON_U - 2);
			int s = (rng.nextBoolean() ? 1 : -1) * (DAIS_S + 1 + rng.nextInt(APRON_S - DAIS_S));
			BlockState stone = n >= count ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : rubble(rng);
			BlockPos top = surface(level, WeatheredGateShares.local(origin, front, u, s, -2), 3);
			if (top == null || !chunkBox.isInside(top.above())) {
				continue;
			}
			BlockState above = level.getBlockState(top.above());
			if (above.isAir() || above.canBeReplaced() && above.getFluidState().isEmpty()) {
				level.setBlock(top.above(), stone, Block.UPDATE_CLIENTS);
			}
		}
	}

	/** Empties the rune zone (RUNE_CLEARANCE blocks before and behind every face) to air. */
	public void clearRuneZone(WorldGenLevel level, BoundingBox limit) {
		for (BlockPos pos : WeatheredGateShares.runeZone(origin, front)) {
			if (limit.isInside(pos) && !level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** A newly generated chunk holding a gate clears its rune zone again, now that every neighbour's trees are in. */
	public static void onChunkLoad(ServerLevel level, LevelChunk chunk, boolean generated) {
		if (!generated || chunk.getAllStarts().isEmpty()) {
			return;
		}
		Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(STRUCTURE);
		StructureStart start = structure == null ? null : chunk.getStartForStructure(structure);
		if (start == null) {
			return;
		}
		// Written through the chunk itself: the level can't fetch a chunk while it is loading
		ChunkPos pos = chunk.getPos();
		for (StructurePiece piece : start.getPieces()) {
			if (piece instanceof WeatheredGatePiece gate) {
				for (BlockPos z : WeatheredGateShares.runeZone(gate.origin, gate.front)) {
					if (ChunkPos.containing(z).equals(pos) && !chunk.getBlockState(z).isAir()) {
						chunk.setBlockState(z, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						level.getChunkSource().getLightEngine().checkBlock(z);
					}
				}
			}
		}
	}

	/** The topmost solid ground block within {@code reach} of {@code near}, or null. */
	private static @Nullable BlockPos surface(WorldGenLevel level, BlockPos near, int reach) {
		for (int dy = reach; dy >= -reach; dy--) {
			BlockPos pos = near.above(dy);
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && !state.canBeReplaced() && state.getFluidState().isEmpty()
					&& !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
				return pos;
			}
		}
		return null;
	}

	private static BlockState stone(RandomSource rng) {
		return switch (rng.nextInt(3)) {
			case 0 -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
			case 1 -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
			default -> Blocks.STONE_BRICKS.defaultBlockState();
		};
	}

	private static BlockState rubble(RandomSource rng) {
		return switch (rng.nextInt(4)) {
			case 0 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
			case 1 -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
			case 2 -> Blocks.COBBLESTONE.defaultBlockState();
			default -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
		};
	}

	private static BlockState paving(RandomSource rng) {
		int roll = rng.nextInt(10);
		return roll < 3 ? Blocks.STONE_BRICKS.defaultBlockState()
				: roll < 5 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
				: roll < 7 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
				: roll < 8 ? Blocks.COBBLESTONE.defaultBlockState()
				: roll < 9 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
				: Blocks.GRAVEL.defaultBlockState();
	}

	private static BlockState stairs(RandomSource rng) {
		return switch (rng.nextInt(4)) {
			case 0 -> Blocks.MOSSY_STONE_BRICK_STAIRS.defaultBlockState();
			case 1 -> Blocks.MOSSY_COBBLESTONE_STAIRS.defaultBlockState();
			default -> Blocks.STONE_BRICK_STAIRS.defaultBlockState();
		};
	}
}
