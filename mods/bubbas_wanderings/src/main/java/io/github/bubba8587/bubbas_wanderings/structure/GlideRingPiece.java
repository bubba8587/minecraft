// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;

/** A large circular 7x7 stone ring (grounded or floating) for glide-through arches and aerial ring courses. */
public class GlideRingPiece extends StructurePiece {
	/** A diagonal or flat ring's outer radius in its plane. */
	private static final double DIAGONAL_OUTER = 3.75;
	private static final List<List<Block>> FULL = List.of(
			List.of(Blocks.STONE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.ANDESITE),
			List.of(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE),
			List.of(Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.CHISELED_RED_SANDSTONE),
			List.of(Blocks.SNOW_BRICKS));
	private static final List<List<Block>> STAIRS = List.of(
			List.of(Blocks.STONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.ANDESITE_STAIRS),
			List.of(Blocks.SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_STAIRS),
			List.of(Blocks.RED_SANDSTONE_STAIRS, Blocks.SMOOTH_RED_SANDSTONE_STAIRS),
			List.of(Blocks.SNOW_BRICK_STAIRS));
	private static final List<List<Block>> SLABS = List.of(
			List.of(Blocks.STONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.ANDESITE_SLAB),
			List.of(Blocks.SANDSTONE_SLAB, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.CUT_SANDSTONE_SLAB),
			List.of(Blocks.RED_SANDSTONE_SLAB, Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.CUT_RED_SANDSTONE_SLAB),
			List.of(Blocks.SNOW_BRICK_SLAB));

	private final BlockPos center;
	private final BlockPos courseStart;
	/** The direction flown through it: an octant, 0 south, clockwise, or GlideCourse.VERTICAL (GlideCourse.dir). */
	private final int octant;
	private final int style;
	private final boolean floating;
	private final long seed;
	private final List<BlockPos> allRings;
	/** A grounded ring's placing: how far it slid forward to room behind it, and whether it still needed a ramp cut. */
	private int slid;
	private boolean ramp;

	public GlideRingPiece(BlockPos center, BlockPos courseStart, int octant, int style, boolean floating, long seed, List<BlockPos> allRings) {
		super(ModStructures.GLIDE_RING_PIECE, 0, new BoundingBox(center.getX() - 4, center.getY() - 8, center.getZ() - 4,
				center.getX() + 4, center.getY() + 9, center.getZ() + 4));
		this.center = center.immutable();
		this.courseStart = courseStart.immutable();
		this.octant = octant;
		this.style = style;
		this.floating = floating;
		this.seed = seed;
		this.allRings = allRings.stream().map(BlockPos::immutable).toList();
	}

	public GlideRingPiece(CompoundTag tag) {
		super(ModStructures.GLIDE_RING_PIECE, tag);
		this.center = BlockPos.of(tag.getLongOr("Center", 0L));
		this.courseStart = BlockPos.of(tag.getLongOr("CourseStart", 0L));
		this.octant = tag.getIntOr("Octant", 0);
		this.style = tag.getIntOr("Style", 0);
		this.floating = tag.getBooleanOr("Floating", false);
		this.seed = tag.getLongOr("Seed", 0L);
		this.slid = tag.getIntOr("Slid", 0);
		this.ramp = tag.getBooleanOr("Ramp", false);
		long[] raw = tag.getLongArray("Rings").orElse(new long[0]);
		List<BlockPos> rings = new ArrayList<>(raw.length);
		for (long v : raw) {
			rings.add(BlockPos.of(v));
		}
		this.allRings = List.copyOf(rings);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putLong("Center", center.asLong());
		tag.putLong("CourseStart", courseStart.asLong());
		tag.putInt("Octant", octant);
		tag.putInt("Style", style);
		tag.putBoolean("Floating", floating);
		tag.putLong("Seed", seed);
		tag.putInt("Slid", slid);
		tag.putBoolean("Ramp", ramp);
		long[] raw = new long[allRings.size()];
		for (int i = 0; i < allRings.size(); i++) {
			raw[i] = allRings.get(i).asLong();
		}
		tag.putLongArray("Rings", raw);
	}

	/** Records how this grounded ring was placed (survey numbers): slid this far, and whether its runway still needed a ramp. */
	public GlideRingPiece placed(int slid, boolean ramp) {
		this.slid = slid;
		this.ramp = ramp;
		return this;
	}

	public int slid() {
		return slid;
	}

	public boolean ramp() {
		return ramp;
	}

	public BlockPos center() {
		return center;
	}

	public int facing() {
		return octant;
	}

	boolean floating() {
		return floating;
	}

	long seed() {
		return seed;
	}

	int style() {
		return style;
	}

	/** Builds the whole ring now, chunk by chunk as worldgen would (tests and test-world tools). */
	public void buildNow(net.minecraft.server.level.ServerLevel level) {
		io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.buildNow(level, this, center);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB,
			ChunkPos chunkPos, BlockPos referencePos) {
		build(level, chunkBB);
		GlideRingDressing.dress(this, level, chunkBB);
	}

	private void build(WorldGenLevel level, BoundingBox chunkBB) {
		int s = Math.min(Math.max(0, style), FULL.size() - 1);
		if (!floating && octant != GlideCourse.VERTICAL) {
			ramp(level, chunkBB);
		}
		if (octant == GlideCourse.VERTICAL) {
			flat(level, chunkBB, s);
			addSite(level, chunkBB, Direction.UP);
			return;
		}
		if (GlideCourse.isTilted(octant)) {
			tilted(level, chunkBB, s);
			addSite(level, chunkBB, Direction.from2DDataValue((octant - GlideCourse.TILTED) / 4));
			return;
		}
		Direction facing = Direction.from2DDataValue(octant / 2);
		if (octant % 2 == 1) {
			diagonal(level, chunkBB, s);
			addSite(level, chunkBB, facing);
			return;
		}
		Direction side = facing.getClockWise();
		// Build a 7x7 octagonal ring (radius 3) centered on center, clearing the 5x5 inner opening
		for (int u = -3; u <= 3; u++) {
			for (int v = -3; v <= 3; v++) {
				int au = Math.abs(u);
				int av = Math.abs(v);
				BlockPos p = center.relative(side, u).above(v);
				if (!chunkBB.isInside(p)) {
					continue;
				}
				if (au == 3 && av == 3) {
					continue;
				}
				if (au == 3 || av == 3) {
					if (av == 3 && au == 2) {
						level.setBlock(p, pick(SLABS.get(s), p, 2).defaultBlockState().setValue(SlabBlock.TYPE, v > 0 ? SlabType.BOTTOM : SlabType.TOP),
								io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
					} else if (!rim(level, chunkBB, p, s, v < 0)) {
						continue;
					}
					if (!floating && v == -3 && au <= 2) {
						fillDown(level, chunkBB, p.below(), s);
					}
				} else if (au == 2 && av == 2) {
					Direction in = u < 0 ? side : side.getOpposite();
					Half half = v > 0 ? Half.TOP : Half.BOTTOM;
					BlockState st = pick(STAIRS.get(s), p, 3).defaultBlockState().setValue(StairBlock.FACING, in).setValue(StairBlock.HALF, half);
					level.setBlock(p, st, io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
				} else {
					level.setBlock(p, Blocks.AIR.defaultBlockState(), io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
				}
			}
		}
		addSite(level, chunkBB, facing);
	}

	private void addSite(WorldGenLevel level, BoundingBox chunkBB, Direction facing) {
		if (chunkBB.isInside(center)) {
			Sites.add(level.getChunk(center), new Site(Site.Kind.GLIDE_ARCH, courseStart, center, facing, allRings));
		}
	}

	/** A ring lying flat, flown up or down through: one layer, its opening cleared a block above and below. */
	private void flat(WorldGenLevel level, BoundingBox chunkBB, int s) {
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 1, 4))) {
			if (!chunkBB.isInside(p)) {
				continue;
			}
			double r = Math.sqrt(Math.pow(p.getX() - center.getX(), 2) + Math.pow(p.getZ() - center.getZ(), 2));
			if (r < WanderingsTuning.GLIDE_RING_RADIUS) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
			} else if (p.getY() == center.getY() && r <= DIAGONAL_OUTER) {
				rim(level, chunkBB, p, s, true);
			}
		}
	}

	/** A ring facing a diagonal: a two-block-thick band on the 45 degree plane, its opening cleared. */
	/** A ring tilted 45 degrees up or down: a band on its plane 1.5 thick, its opening cleared through a wider slab. */
	private void tilted(WorldGenLevel level, BoundingBox chunkBB, int s) {
		Vec3 n = GlideCourse.dir(octant);
		Vec3 across = new Vec3(-n.z, 0.0, n.x).normalize();
		Vec3 up = n.cross(across);
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-4, -4, -4), center.offset(4, 4, 4))) {
			if (!chunkBB.isInside(p)) {
				continue;
			}
			Vec3 d = new Vec3(p.getX() - center.getX(), p.getY() - center.getY(), p.getZ() - center.getZ());
			double a = d.dot(n);
			double r = Math.hypot(d.dot(across), d.dot(up));
			if (r < WanderingsTuning.GLIDE_RING_RADIUS && a >= -1.5 && a <= 2.1) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
			} else if (r >= WanderingsTuning.GLIDE_RING_RADIUS && r <= DIAGONAL_OUTER && a >= -0.4 && a < 1.1) {
				rim(level, chunkBB, p.immutable(), s, d.dot(up) < 0);
			}
		}
	}

		private void diagonal(WorldGenLevel level, BoundingBox chunkBB, int s) {
		Vec3 n = GlideCourse.dir(octant);
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				long band = Math.round((dx * n.x + dz * n.z) * Math.sqrt(2));
				if (band < -1 || band > 2) {
					continue;
				}
				double w = dx * -n.z + dz * n.x;
				for (int dy = -4; dy <= 4; dy++) {
					BlockPos p = center.offset(dx, dy, dz);
					if (!chunkBB.isInside(p)) {
						continue;
					}
					double r = Math.sqrt(w * w + dy * dy);
					if (r < WanderingsTuning.GLIDE_RING_RADIUS) {
						level.setBlock(p, Blocks.AIR.defaultBlockState(), io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
					} else if ((band == 0 || band == 1) && r <= DIAGONAL_OUTER) {
						if (!rim(level, chunkBB, p, s, dy < 0)) {
							continue;
						}
						if (!floating && dy < 0 && Math.sqrt(w * w + (dy - 1) * (dy - 1)) > DIAGONAL_OUTER) {
							fillDown(level, chunkBB, p.below(), s);
						}
					}
				}
			}
		}
	}

	/** One weathered rim block: crumbled away, chipped to a stair or slab, or whole, with rubble hanging under a floating ring's lower half. */
	private boolean rim(WorldGenLevel level, BoundingBox chunkBB, BlockPos p, int s, boolean lower) {
		float roll = roll(p, 5);
		if (roll < WanderingsTuning.GLIDE_RING_CRUMBLE) {
			return false;
		}
		BlockState state;
		if (roll < WanderingsTuning.GLIDE_RING_CRUMBLE + WanderingsTuning.GLIDE_RING_CHIP) {
			float shape = roll(p, 6);
			state = shape < 0.5F
					? pick(STAIRS.get(s), p, 3).defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue((int) (shape * 8)))
							.setValue(StairBlock.HALF, lower ? Half.TOP : Half.BOTTOM)
					: pick(SLABS.get(s), p, 2).defaultBlockState().setValue(SlabBlock.TYPE, lower ? SlabType.TOP : SlabType.BOTTOM);
		} else {
			state = full(s, p, 1).defaultBlockState();
		}
		level.setBlock(p, state, io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
		if (floating && lower && state.isSolidRender() && roll(p, 7) < WanderingsTuning.GLIDE_RING_RUBBLE) {
			int hang = 1 + (int) (roll(p, 8) * WanderingsTuning.GLIDE_RING_RUBBLE_MAX);
			for (int i = 1; i <= hang; i++) {
				BlockPos q = p.below(i);
				if (!chunkBB.isInside(q) || !level.getBlockState(q).isAir()) {
					break;
				}
				BlockState rubble = i == hang ? pick(SLABS.get(s), q, 9).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)
						: full(s, q, 1).defaultBlockState();
				level.setBlock(q, rubble, io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
			}
		}
		return true;
	}

	private float roll(BlockPos p, int salt) {
		long h = RandomSupport.mixStafford13(seed ^ p.asLong() * 0x9E3779B97F4A7C15L ^ (long) salt * 0xBF58476D1CE4E5B9L);
		return (h >>> 40) / (float) (1L << 24);
	}

	/** Behind a grounded ring: the ground over GLIDE_LAUNCH_RUNWAY blocks, 5 wide, cut to rise at most 1 per block, so a player can take off through it. */
	private void ramp(WorldGenLevel level, BoundingBox chunkBB) {
		Vec3 f = GlideCourse.dir(octant);
		int foot = center.getY() - 3;
		for (int k = 1; k <= WanderingsTuning.GLIDE_LAUNCH_RUNWAY; k++) {
			for (int u = -2; u <= 2; u++) {
				int x = (int) Math.floor(center.getX() + 0.5 - f.x * k - f.z * u);
				int z = (int) Math.floor(center.getZ() + 0.5 - f.z * k + f.x * u);
				for (int y = foot + k + 1; y <= getBoundingBox().maxY(); y++) {
					BlockPos p = new BlockPos(x, y, z);
					if (chunkBB.isInside(p) && !level.getBlockState(p).isAir()) {
						level.setBlock(p, Blocks.AIR.defaultBlockState(), io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
					}
				}
			}
		}
	}

		private void fillDown(WorldGenLevel level, BoundingBox chunkBB, BlockPos start, int s) {
		for (int n = 0; n < 6; n++) {
			BlockPos p = start.below(n);
			if (!chunkBB.isInside(p)) {
				return;
			}
			BlockState here = level.getBlockState(p);
			if (here.isSolidRender() && here.getFluidState().isEmpty()) {
				return;
			}
			level.setBlock(p, full(s, p, 4).defaultBlockState(), io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds.PIECE_FLAGS);
		}
	}

	/** Badlands rings' terracotta bands, by height, as the mesa cliffs stripe. */
	private static final List<Block> BANDS = List.of(Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.ORANGE),
			Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.ORANGE), Blocks.TERRACOTTA,
			Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.YELLOW), Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.ORANGE),
			Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.BROWN), Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.RED),
			Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.WHITE),
			Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.LIGHT_GRAY), Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.ORANGE));

	/** A full block of the ring's stone; badlands rings are mostly terracotta banded by height. */
	private Block full(int s, BlockPos p, int salt) {
		if (s == SitePiece.RED_SANDSTONE && roll(p, 20 + salt) < WanderingsTuning.GLIDE_RING_TERRACOTTA) {
			return BANDS.get(Math.floorMod(p.getY(), BANDS.size()));
		}
		return pick(FULL.get(s), p, salt);
	}

	/** Whether a block is part of this ring (its stone, chips, terracotta, or moss grown on it). */
	boolean ringBlock(BlockState state) {
		int s = Math.min(Math.max(0, style), FULL.size() - 1);
		Block b = state.getBlock();
		return FULL.get(s).contains(b) || STAIRS.get(s).contains(b) || SLABS.get(s).contains(b) || BANDS.contains(b) || b == Blocks.MOSS_BLOCK;
	}

	private <T> T pick(List<T> list, BlockPos p, int salt) {
		long h = RandomSupport.mixStafford13(seed ^ p.asLong() * 0x9E3779B97F4A7C15L ^ (long) salt * 0xBF58476D1CE4E5B9L);
		float r = (h >>> 40) / (float) (1L << 24);
		return list.get(Math.min(list.size() - 1, (int) (r * list.size())));
	}
}
