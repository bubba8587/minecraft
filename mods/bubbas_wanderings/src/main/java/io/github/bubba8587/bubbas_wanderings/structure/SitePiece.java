// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One part of a structure site built from its seed: a wishing well, flagpole, arch or pumpkin (specs/wanderings/README.md). */
public class SitePiece extends StructurePiece {
	/** Which part this piece builds. */
	public enum Part {
		WELL, FLAGPOLE, ARCH, SMALL_ARCH, PUMPKIN
	}

	/** Arch and pumpkin stone: stone, sandstone (deserts, beaches) or red sandstone (badlands). */
	public static final int STONE = 0;
	public static final int SANDSTONE = 1;
	public static final int RED_SANDSTONE = 2;
	/** Pumpkin style flag: out on an islet in water. */
	public static final int ISLET = 4;
	/** Well wood: oak, spruce, birch, dark oak. */
	public static final List<List<Block>> WELL_WOOD = List.of(
			List.of(Blocks.OAK_FENCE, Blocks.OAK_LOG),
			List.of(Blocks.SPRUCE_FENCE, Blocks.SPRUCE_LOG),
			List.of(Blocks.BIRCH_FENCE, Blocks.BIRCH_LOG),
			List.of(Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_LOG));

	/** Natural stone blocks and their slabs and stairs, by style. */
	private static final List<List<Block>> FULL = List.of(
			List.of(Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.ANDESITE),
			List.of(Blocks.SANDSTONE),
			List.of(Blocks.RED_SANDSTONE));
	private static final List<List<Block>> SLABS = List.of(
			List.of(Blocks.STONE_SLAB, Blocks.STONE_SLAB, Blocks.STONE_SLAB, Blocks.STONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB,
					Blocks.COBBLESTONE_SLAB, Blocks.ANDESITE_SLAB),
			List.of(Blocks.SANDSTONE_SLAB),
			List.of(Blocks.RED_SANDSTONE_SLAB));
	private static final List<List<Block>> STAIRS = List.of(
			List.of(Blocks.STONE_STAIRS, Blocks.STONE_STAIRS, Blocks.STONE_STAIRS, Blocks.STONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS,
					Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.ANDESITE_STAIRS),
			List.of(Blocks.SANDSTONE_STAIRS),
			List.of(Blocks.RED_SANDSTONE_STAIRS));
	/** Well rim and lining: mostly mossy cobblestone and cobblestone. */
	private static final List<Block> WELL_STONE = List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE,
			Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE);
	private static final List<Block> WELL_SLABS = List.of(Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.COBBLESTONE_SLAB);
	/** Flagpole: the pole's walls, and the stones round its foot. */
	private static final List<Block> POLE = List.of(Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL);
	private static final List<Block> FOOT = List.of(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE);
	/** The well's ring: a rounded 4 by 4 around its 2 by 2 shaft. */
	private static final Set<Long> WELL_RING = Set.of(cell(1, 0), cell(2, 0), cell(0, 1), cell(3, 1), cell(0, 2), cell(3, 2), cell(1, 3), cell(2, 3));
	private static final Set<Long> WELL_SHAFT = Set.of(cell(1, 1), cell(2, 1), cell(1, 2), cell(2, 2));

	private final Part part;
	/** Well: the footprint's low corner at rim height. Flagpole: the summit's first free block. Arch: the opening's bottom middle. Pumpkin: the pumpkin. */
	private final BlockPos origin;
	/** Arch: the pumpkin it frames. Pumpkin: the floor under it. Otherwise the origin. */
	private final BlockPos target;
	/** Arch: toward the pumpkin. Pumpkin: toward the arch. Well: the frame's beam. Flagpole: toward the lantern. */
	private final Direction facing;
	private final int style;
	private final long seed;

	public SitePiece(Part part, BlockPos origin, BlockPos target, Direction facing, int style, long seed) {
		super(ModStructures.SITE_PIECE, 0, box(part, origin, target));
		this.part = part;
		this.origin = origin.immutable();
		this.target = target.immutable();
		this.facing = facing;
		this.style = style;
		this.seed = seed;
	}

	public SitePiece(CompoundTag tag) {
		super(ModStructures.SITE_PIECE, tag);
		this.part = Part.values()[Math.floorMod(tag.getIntOr("Part", 0), Part.values().length)];
		this.origin = BlockPos.of(tag.getLongOr("Origin", 0L));
		this.target = BlockPos.of(tag.getLongOr("Target", 0L));
		this.facing = Direction.from2DDataValue(tag.getIntOr("Facing", 0));
		this.style = tag.getIntOr("Style", 0);
		this.seed = tag.getLongOr("Seed", 0L);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("Part", part.ordinal());
		tag.putLong("Origin", origin.asLong());
		tag.putLong("Target", target.asLong());
		tag.putInt("Facing", facing.get2DDataValue());
		tag.putInt("Style", style);
		tag.putLong("Seed", seed);
	}

	public Part part() {
		return part;
	}

	public BlockPos origin() {
		return origin;
	}

	public BlockPos target() {
		return target;
	}

	public Direction facing() {
		return facing;
	}

	private static BoundingBox box(Part part, BlockPos o, BlockPos t) {
		return switch (part) {
			case WELL -> new BoundingBox(o.getX(), o.getY() - WanderingsTuning.WELL_DEPTH - 2, o.getZ(), o.getX() + 3, o.getY() + 3, o.getZ() + 3);
			case FLAGPOLE -> new BoundingBox(o.getX() - 3, o.getY() - 4, o.getZ() - 3, o.getX() + 3, o.getY() + WanderingsTuning.FLAGPOLE_MAX_HEIGHT + 1,
					o.getZ() + 3);
			case ARCH, SMALL_ARCH -> new BoundingBox(o.getX() - 3, o.getY() - 8, o.getZ() - 3, o.getX() + 3, o.getY() + 5, o.getZ() + 3);
			case PUMPKIN -> new BoundingBox(o.getX() - 2, Math.min(t.getY(), o.getY() - 2) - 8, o.getZ() - 2, o.getX() + 2, o.getY(), o.getZ() + 2);
		};
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB,
			ChunkPos chunkPos, BlockPos referencePos) {
		Build b = new Build(level, chunkBB, seed);
		switch (part) {
			case WELL -> well(b);
			case FLAGPOLE -> flagpole(b);
			case ARCH -> arch(b, true);
			case SMALL_ARCH -> arch(b, false);
			case PUMPKIN -> pumpkin(b);
		}
	}

	/** Builds this piece now in a live level, chunk by chunk as worldgen would (tests). */
	public void buildNow(ServerLevel level) {
		BoundingBox box = getBoundingBox();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				ChunkPos chunk = new ChunkPos(cx, cz);
				BoundingBox chunkBox = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(),
						chunk.getMaxBlockZ());
				postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), chunkBox, chunk, origin);
			}
		}
	}

	// --- wishing well ---------------------------------------------------------------------------------

	/** The well's mouth corner (the site's block) for a footprint at {@code origin}. */
	public static BlockPos wellMouth(BlockPos origin) {
		return origin.offset(1, 0, 1);
	}

	/** The far corner of the well water's top layer (the site's second block). */
	public static BlockPos wellWaterTop(BlockPos origin) {
		return origin.offset(2, -WanderingsTuning.WELL_DEPTH + WanderingsTuning.WELL_WATER_DEPTH - 1, 2);
	}

	private void well(Build b) {
		int y0 = origin.getY();
		int bottom = y0 - WanderingsTuning.WELL_DEPTH;
		int waterTop = bottom + WanderingsTuning.WELL_WATER_DEPTH - 1;
		boolean frame = b.roll(origin, 1) < WanderingsTuning.WELL_FRAME_CHANCE;
		boolean alongX = facing.getAxis() == Direction.Axis.X;
		List<Block> wood = WELL_WOOD.get(Math.floorMod(style, WELL_WOOD.size()));
		for (int i = 0; i < 4; i++) {
			for (int k = 0; k < 4; k++) {
				BlockPos top = origin.offset(i, 0, k);
				if (!b.inside(top)) {
					continue;
				}
				long c = cell(i, k);
				if (WELL_SHAFT.contains(c)) {
					b.put(top.atY(bottom - 1), b.roll(top, 2) < 0.6F ? Blocks.GRAVEL.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
					for (int y = bottom; y <= waterTop; y++) {
						b.put(top.atY(y), Blocks.WATER.defaultBlockState());
					}
					for (int y = waterTop + 1; y <= y0 + 2; y++) {
						b.put(top.atY(y), Blocks.AIR.defaultBlockState());
					}
				} else if (WELL_RING.contains(c)) {
					for (int y = bottom - 1; y < y0; y++) {
						b.put(top.atY(y), b.pick(WELL_STONE, top.atY(y), 3).defaultBlockState());
					}
					b.put(top, b.pick(WELL_STONE, top, 4).defaultBlockState());
					boolean post = frame && (alongX ? k == 1 && (i == 0 || i == 3) : i == 1 && (k == 0 || k == 3));
					if (post) {
						b.put(top.above(), wood.get(0).defaultBlockState());
						b.put(top.above(2), wood.get(0).defaultBlockState());
					} else {
						float r = b.roll(top, 5);
						b.put(top.above(), r < 0.25F ? b.pick(WELL_SLABS, top, 6).defaultBlockState()
								: r < 0.35F ? b.pick(WELL_STONE, top, 6).defaultBlockState() : Blocks.AIR.defaultBlockState());
						b.put(top.above(2), Blocks.AIR.defaultBlockState());
					}
				} else {
					b.fillDown(top.below(), 4, p -> b.pick(WELL_STONE, p, 7).defaultBlockState());
					float r = b.roll(top, 8);
					if (r < 0.3F) {
						b.put(top, b.pick(WELL_SLABS, top, 9).defaultBlockState());
					} else if (r < 0.45F) {
						b.put(top, b.pick(WELL_STONE, top, 9).defaultBlockState());
					}
				}
				if (frame && (alongX ? k == 1 : i == 1)) {
					b.put(top.above(3), wood.get(1).defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z));
				}
			}
		}
		BlockPos mouth = wellMouth(origin);
		if (b.inside(mouth)) {
			b.record(new Site(Site.Kind.WISHING_WELL, mouth, wellWaterTop(origin)));
		}
	}

	// --- flagpole -------------------------------------------------------------------------------------

	/** The pole's height for this piece. */
	public int poleHeight() {
		return WanderingsTuning.FLAGPOLE_MIN_HEIGHT + Math.min(WanderingsTuning.FLAGPOLE_MAX_HEIGHT - WanderingsTuning.FLAGPOLE_MIN_HEIGHT,
				(int) (new Build(null, null, seed).roll(origin, 10) * (WanderingsTuning.FLAGPOLE_MAX_HEIGHT - WanderingsTuning.FLAGPOLE_MIN_HEIGHT + 1)));
	}

	private void flagpole(Build b) {
		int h = poleHeight();
		if (b.inside(origin)) {
			b.fillDown(origin.below(), 4, p -> Blocks.STONE.defaultBlockState());
			for (int j = 0; j < h; j++) {
				b.put(origin.above(j), b.pick(POLE, origin.above(j), 11).defaultBlockState());
			}
			b.put(origin.above(h), Blocks.AIR.defaultBlockState());
			b.record(new Site(Site.Kind.FLAGPOLE, origin.above(h)));
		}
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos foot = origin.relative(d);
			if (b.inside(foot) && d != facing && b.roll(foot, 12) < 0.55F) {
				BlockPos g = b.ground(foot);
				b.put(g, b.pick(FOOT, g, 13).defaultBlockState());
			}
		}
		BlockPos lantern = origin.relative(facing, 2);
		if (b.inside(lantern)) {
			BlockPos g = b.ground(lantern);
			b.fillDown(g.below(), 3, p -> Blocks.STONE.defaultBlockState());
			b.put(g, Blocks.LANTERN.defaultBlockState());
		}
		Direction aside = b.roll(origin, 14) < 0.5F ? facing.getClockWise() : facing.getCounterClockWise();
		BlockPos dead = origin.relative(aside, 2).relative(facing.getOpposite());
		if (b.inside(dead) && b.roll(origin, 15) < WanderingsTuning.FLAGPOLE_RESTING_DEAD_CHANCE && RestingDead.available()) {
			BlockPos g = b.ground(dead);
			b.fillDown(g.below(), 3, p -> Blocks.STONE.defaultBlockState());
			Map<EquipmentSlot, ItemStack> gear = new EnumMap<>(EquipmentSlot.class);
			if (b.roll(dead, 16) < 0.6F) {
				gear.put(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
			}
			if (b.roll(dead, 17) < 0.5F) {
				gear.put(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
			}
			RestingDead.place(b.level, g, aside, gear);
		}
	}

	// --- look-through ---------------------------------------------------------------------------------

	/** The arch's opening block whose middle the sightline passes (the site's block). */
	public static BlockPos opening(BlockPos archOrigin) {
		return archOrigin.above();
	}

	private void arch(Build b, boolean big) {
		Direction side = facing.getClockWise();
		int s = Math.min(style & 3, FULL.size() - 1);
		int leg = big ? 2 : 1;
		int top = big ? 3 : 2;
		for (int i = -leg - 1; i <= leg + 1; i++) {
			BlockPos col = origin.relative(side, i);
			if (!b.inside(col)) {
				continue;
			}
			int a = Math.abs(i);
			Direction in = i < 0 ? side : side.getOpposite();
			if (a == leg + 1) {
				b.fillDown(col.below(), 6, p -> full(b, s, p));
				b.put(col, stair(b, s, col, in, Half.BOTTOM));
				if (big && b.roll(col, 20) < 0.5F) {
					b.put(col.above(top), slab(b, s, col.above(top)));
				}
				continue;
			}
			b.fillDown(col.below(), 6, p -> full(b, s, p));
			for (int j = 0; j <= top; j++) {
				BlockPos p = col.above(j);
				boolean solid = a == leg || j == top;
				if (!solid && big && j == 2 && a == 1) {
					b.put(p, stair(b, s, p, in.getOpposite(), Half.TOP));
				} else {
					b.put(p, solid ? full(b, s, p) : Blocks.AIR.defaultBlockState());
				}
			}
			if (!big && a == leg) {
				b.put(col.above(top), stair(b, s, col.above(top), in.getOpposite(), Half.TOP));
			}
			float crown = b.roll(col, 21);
			if (a == 0) {
				b.put(col.above(top + 1), crown < 0.5F ? full(b, s, col.above(top + 1)) : slab(b, s, col.above(top + 1)));
			} else if (a < leg && crown < 0.6F) {
				b.put(col.above(top + 1), slab(b, s, col.above(top + 1)));
			}
			if (a == leg) {
				for (Direction d : List.of(facing, facing.getOpposite())) {
					BlockPos bulk = col.relative(d);
					if (b.inside(bulk) && b.roll(bulk, 22) < 0.45F) {
						b.fillDown(bulk.below(), 6, p -> full(b, s, p));
						b.put(bulk, full(b, s, bulk));
						if (b.roll(bulk, 23) < 0.4F) {
							b.put(bulk.above(), slab(b, s, bulk.above()));
						}
					}
				}
			}
		}
		BlockPos open = opening(origin);
		if (b.inside(open)) {
			b.record(new Site(Site.Kind.LOOK_THROUGH, open, target));
		}
	}

	private void pumpkin(Build b) {
		if ((style & ISLET) != 0) {
			isletRock(b);
		} else {
			leaningBoulder(b);
		}
		if (b.inside(origin)) {
			b.put(origin, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, facing));
		}
	}

	/** Land: a lopsided boulder, its bulk behind or beside the pumpkin, never above the pumpkin's floor. */
	private void leaningBoulder(Build b) {
		int s = Math.min(style & 3, FULL.size() - 1);
		Direction back = facing.getOpposite();
		float turn = b.roll(origin, 32);
		Direction lean = turn < 0.4F ? back : turn < 0.7F ? back.getClockWise() : back.getCounterClockWise();
		double cx = lean.getStepX() * 0.9;
		double cz = lean.getStepZ() * 0.9;
		int top = origin.getY() - 1;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				BlockPos col = origin.offset(dx, 0, dz);
				if (!b.inside(col)) {
					continue;
				}
				double d = Math.sqrt((dx - cx) * (dx - cx) + (dz - cz) * (dz - cz)) + b.roll(col, 30) * 0.5;
				int rockTop;
				if (dx == 0 && dz == 0 || d < 1.3) {
					rockTop = top;
				} else if (d < 2.1) {
					rockTop = top - 1;
				} else if (d < 2.7) {
					rockTop = top - 2;
				} else {
					continue;
				}
				int lowest = b.ground(col).getY() - 1;
				if (rockTop <= lowest && !(dx == 0 && dz == 0)) {
					continue;
				}
				for (int y = Math.min(lowest, rockTop); y <= rockTop; y++) {
					b.put(col.atY(y), full(b, s, col.atY(y)));
				}
				b.fillDown(col.atY(Math.min(lowest, rockTop) - 1), 4, p -> full(b, s, p));
			}
		}
	}

	/** Water: a low rock out of the water, stepping down to the floor, with gravel in its lower layers. */
	private void isletRock(Build b) {
		int s = Math.min(style & 3, FULL.size() - 1);
		int floor = target.getY();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos col = origin.offset(dx, 0, dz);
				if (!b.inside(col)) {
					continue;
				}
				boolean corner = dx != 0 && dz != 0;
				float r = b.roll(col, 30);
				int rockTop = dx == 0 && dz == 0 ? origin.getY() - 1
						: origin.getY() - 2 - (corner ? (r < 0.5F ? 1 : 2) : (r < 0.3F ? 1 : 0));
				for (int y = Math.min(floor, rockTop); y <= rockTop; y++) {
					BlockPos p = col.atY(y);
					b.put(p, y < rockTop - 1 && b.roll(p, 31) < 0.3F ? Blocks.GRAVEL.defaultBlockState() : full(b, s, p));
				}
			}
		}
	}

	private static BlockState full(Build b, int style, BlockPos p) {
		return b.pick(FULL.get(style), p, 40).defaultBlockState();
	}

	private static BlockState slab(Build b, int style, BlockPos p) {
		return b.pick(SLABS.get(style), p, 40).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
	}

	private static BlockState stair(Build b, int style, BlockPos p, Direction facing, Half half) {
		return b.pick(STAIRS.get(style), p, 40).defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
	}

	private static long cell(int i, int k) {
		return (long) i << 8 | k;
	}

	// --- placing, clipped to the chunk being generated -------------------------------------------------

	private static final class Build {
		final WorldGenLevel level;
		final BoundingBox chunk;
		final long seed;

		Build(WorldGenLevel level, BoundingBox chunk, long seed) {
			this.level = level;
			this.chunk = chunk;
			this.seed = seed;
		}

		boolean inside(BlockPos p) {
			return chunk.isInside(p);
		}

		void put(BlockPos p, BlockState state) {
			if (inside(p)) {
				level.setBlock(p, state, Block.UPDATE_CLIENTS);
			}
		}

		/** A fixed roll in [0, 1) for this block and purpose. */
		float roll(BlockPos p, int salt) {
			long h = RandomSupport.mixStafford13(seed ^ p.asLong() * 0x9E3779B97F4A7C15L ^ (long) salt * 0xBF58476D1CE4E5B9L);
			return (h >>> 40) / (float) (1L << 24);
		}

		<T> T pick(List<T> list, BlockPos p, int salt) {
			return list.get(Math.min(list.size() - 1, (int) (roll(p, salt) * list.size())));
		}

		/** The first free block over this column's ground (its own chunk only). */
		BlockPos ground(BlockPos col) {
			Heightmap.Types type = level instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
			return col.atY(level.getHeight(type, col.getX(), col.getZ()));
		}

		/** Fills down from {@code from} through anything not solid, at most {@code max} blocks. */
		void fillDown(BlockPos from, int max, java.util.function.Function<BlockPos, BlockState> state) {
			if (!inside(from)) {
				return;
			}
			for (int n = 0; n < max; n++) {
				BlockPos p = from.below(n);
				BlockState here = level.getBlockState(p);
				if (here.isSolidRender() && here.getFluidState().isEmpty()) {
					return;
				}
				put(p, state.apply(p));
			}
		}

		void record(Site site) {
			Sites.add(level.getChunk(site.pos()), site);
		}
	}
}
