// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A giant spider's lair (specs/spiders/lairs.md): vanilla's giant trees round a glade under a high web roof, built
 * whole from the chunk holding its centre.
 */
public class LairPiece extends StructurePiece {
	/** The lair's trees: vanilla's 2x2 giants for the biome. */
	public enum Wood {
		JUNGLE(TreeFeatures.MEGA_JUNGLE_TREE, TreeFeatures.JUNGLE_TREE),
		SPRUCE(TreeFeatures.MEGA_SPRUCE, TreeFeatures.SPRUCE),
		PINE(TreeFeatures.MEGA_PINE, TreeFeatures.PINE);

		final ResourceKey<Feature> feature;
		/** The ordinary tree scattered round the ring's outside. */
		final ResourceKey<Feature> small;

		Wood(ResourceKey<Feature> feature, ResourceKey<Feature> small) {
			this.feature = feature;
			this.small = small;
		}
	}

	/** One tree: the north-west column of its 2x2 trunk, its footing, and the least trunk height it may have. */
	public record Tree(int x, int y, int z, int height) {
		double cx() {
			return x + 1.0;
		}

		double cz() {
			return z + 1.0;
		}
	}

	private final long seed;
	private final BlockPos centre;
	private final Wood wood;
	private final List<Tree> trees;
	private final List<Tree> extras;
	/** The gap (after tree i) left open low down as the way in. */
	private final int entrance;

	public LairPiece(long seed, BlockPos centre, Wood wood, List<Tree> trees, List<Tree> extras, int entrance) {
		super(Spiders.LAIR_PIECE, 0, box(centre));
		this.seed = seed;
		this.centre = centre;
		this.wood = wood;
		this.trees = List.copyOf(trees);
		this.extras = List.copyOf(extras);
		this.entrance = entrance;
	}

	public LairPiece(CompoundTag tag) {
		super(Spiders.LAIR_PIECE, tag);
		this.seed = tag.getLongOr("Seed", 0L);
		this.centre = BlockPos.of(tag.getLongOr("Centre", 0L));
		this.wood = Wood.values()[Math.floorMod(tag.getIntOr("Wood", 0), Wood.values().length)];
		int[] t = tag.getIntArray("Trees").orElse(new int[0]);
		List<Tree> list = new ArrayList<>();
		for (int i = 0; i + 3 < t.length; i += 4) {
			list.add(new Tree(t[i], t[i + 1], t[i + 2], t[i + 3]));
		}
		this.trees = List.copyOf(list);
		int[] e = tag.getIntArray("Extras").orElse(new int[0]);
		List<Tree> more = new ArrayList<>();
		for (int i = 0; i + 2 < e.length; i += 3) {
			more.add(new Tree(e[i], e[i + 1], e[i + 2], 0));
		}
		this.extras = List.copyOf(more);
		this.entrance = tag.getIntOr("Entrance", 0);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putLong("Seed", seed);
		tag.putLong("Centre", centre.asLong());
		tag.putInt("Wood", wood.ordinal());
		int[] t = new int[trees.size() * 4];
		for (int i = 0; i < trees.size(); i++) {
			Tree tree = trees.get(i);
			t[i * 4] = tree.x;
			t[i * 4 + 1] = tree.y;
			t[i * 4 + 2] = tree.z;
			t[i * 4 + 3] = tree.height;
		}
		tag.putIntArray("Trees", t);
		int[] e = new int[extras.size() * 3];
		for (int i = 0; i < extras.size(); i++) {
			e[i * 3] = extras.get(i).x;
			e[i * 3 + 1] = extras.get(i).y;
			e[i * 3 + 2] = extras.get(i).z;
		}
		tag.putIntArray("Extras", e);
		tag.putInt("Entrance", entrance);
	}

	/** Everything the lair can reach: its trees' crowns, within the chunks round its centre's. */
	public static BoundingBox box(BlockPos centre) {
		int r = SpiderTuning.LAIR_REACH;
		return new BoundingBox(centre.getX() - r, centre.getY() - 6, centre.getZ() - r, centre.getX() + r,
				centre.getY() + SpiderTuning.LAIR_TREE_MIN_HEIGHT + 24, centre.getZ() + r);
	}

	public BlockPos centre() {
		return centre;
	}

	public long seed() {
		return seed;
	}

	public List<Tree> trees() {
		return trees;
	}

	public int entrance() {
		return entrance;
	}

	public Wood wood() {
		return wood;
	}

	/** The middle of the way in: between the entrance tree and the next, at the trunks' centres. */
	public BlockPos entranceGap() {
		Tree a = trees.get(entrance);
		Tree b = trees.get((entrance + 1) % trees.size());
		return new BlockPos((a.x() + b.x()) / 2 + 1, centre.getY() + 1, (a.z() + b.z()) / 2 + 1);
	}

	/** The web dome's top, over the glade floor. */
	public int roof() {
		return centre.getY() + SpiderTuning.LAIR_ROOF;
	}

	/** The ordinary trees scattered round the outside of the ring (their height is unused); {@code footing} gives each one's ground. */
	public static List<Tree> extras(long seed, BlockPos centre, java.util.function.IntBinaryOperator footing) {
		RandomSource random = RandomSource.create(seed ^ 0x7EE5L);
		int n = SpiderTuning.LAIR_EXTRA_TREES_MIN + random.nextInt(SpiderTuning.LAIR_EXTRA_TREES_MAX - SpiderTuning.LAIR_EXTRA_TREES_MIN + 1);
		List<Tree> out = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			double a = random.nextDouble() * Math.PI * 2.0;
			double r = SpiderTuning.LAIR_EXTRA_RING_MIN + random.nextDouble() * (SpiderTuning.LAIR_EXTRA_RING_MAX - SpiderTuning.LAIR_EXTRA_RING_MIN);
			int x = Mth.floor(centre.getX() + 0.5 + Math.cos(a) * r);
			int z = Mth.floor(centre.getZ() + 0.5 + Math.sin(a) * r);
			out.add(new Tree(x, footing.applyAsInt(x, z), z, 0));
		}
		return out;
	}

	/** The giant trees round {@code centre}: unevenly spaced, each nearer or farther; {@code footing} gives each one's ground. */
	public static List<Tree> plan(long seed, BlockPos centre, java.util.function.IntBinaryOperator footing) {
		RandomSource random = RandomSource.create(seed);
		int n = SpiderTuning.LAIR_TREES_MIN + random.nextInt(SpiderTuning.LAIR_TREES_MAX - SpiderTuning.LAIR_TREES_MIN + 1);
		double turn = random.nextDouble() * Math.PI * 2.0;
		List<Tree> trees = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			double a = turn + (i + (random.nextDouble() - 0.5) * SpiderTuning.LAIR_TREE_SPACING_JITTER) * Math.PI * 2.0 / n;
			double r = SpiderTuning.LAIR_TREE_RING + (random.nextDouble() * 2.0 - 1.0) * SpiderTuning.LAIR_TREE_JITTER;
			int x = Mth.floor(centre.getX() + Math.cos(a) * r) - 1;
			int z = Mth.floor(centre.getZ() + Math.sin(a) * r) - 1;
			int y = footing.applyAsInt(x, z);
			int least = centre.getY() + SpiderTuning.LAIR_TREE_MIN_HEIGHT - y + random.nextInt(4);
			trees.add(new Tree(x, y, z, least));
		}
		return trees;
	}

	// --- building -------------------------------------------------------------------------------------

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource chunkRandom, BoundingBox chunkBB,
			ChunkPos chunkPos, BlockPos referencePos) {
		if (!chunkBB.isInside(centre.getX(), chunkBB.minY(), centre.getZ())) {
			return;
		}
		ClippedBuild b = new ClippedBuild(level, getBoundingBox());
		int cx = centre.getX();
		int cz = centre.getZ();
		int glade = SpiderTuning.LAIR_GLADE;
		// The glade: trees, bamboo and plants out, a floor of podzol, coarse and rooted dirt.
		for (int x = cx - glade; x <= cx + glade; x++) {
			for (int z = cz - glade; z <= cz + glade; z++) {
				if (Mth.square(x - cx) + Mth.square(z - cz) > glade * glade) {
					continue;
				}
				b.clearCover(x, z);
				clearBamboo(b, x, z);
				int g = b.ground(x, z);
				if (g == Integer.MIN_VALUE) {
					continue;
				}
				double f = noise(x, 0, z, 1);
				b.put(x, g, z, f < 0.5 ? Blocks.PODZOL.defaultBlockState() : f < 0.8 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.ROOTED_DIRT.defaultBlockState());
			}
		}
		// The trees: vanilla's giants, each grown from a seed picked so it stands tall enough, and ordinary ones outside.
		var features = level.registryAccess().lookupOrThrow(Registries.FEATURE);
		Feature feature = features.getValueOrThrow(wood.feature);
		boolean[] grown = new boolean[trees.size()];
		for (int i = 0; i < trees.size(); i++) {
			grown[i] = grow(b, generator, feature, trees.get(i), i);
		}
		Feature small = features.getValueOrThrow(wood.small);
		for (int i = 0; i < extras.size(); i++) {
			Tree t = extras.get(i);
			small.place(b.level(), generator, RandomSource.create(seed * 17L + i * 7919L), new BlockPos(t.x, t.y + 1, t.z));
		}
		// The glade floor's leavings: webs, bones, skulls and mushrooms, none against a trunk.
		for (int x = cx - glade; x <= cx + glade; x++) {
			for (int z = cz - glade; z <= cz + glade; z++) {
				if (Mth.square(x - cx) + Mth.square(z - cz) > glade * glade || nearTrunk(x, z)) {
					continue;
				}
				int g = b.ground(x, z);
				if (g == Integer.MIN_VALUE) {
					continue;
				}
				double d = noise(x, 1, z, 2);
				double out = Math.sqrt(Mth.square(x - cx) + Mth.square(z - cz)) / glade;
				if (noise(x, 2, z, 12) < SpiderTuning.LAIR_FLOOR_WEBS * 2.0 * (1.0 - out)) {
					b.putIfAir(x, g + 1, z, Blocks.COBWEB.defaultBlockState());
				} else if (d < 0.02) {
					b.put(x, g, z, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, noise(x, 2, z, 3) < 0.5 ? Direction.Axis.X : Direction.Axis.Z));
				} else if (d < 0.025) {
					b.putIfAir(x, g + 1, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, (int) (noise(x, 3, z, 4) * 16)));
				} else if (d < 0.045) {
					b.putIfAir(x, g + 1, z, Blocks.BROWN_MUSHROOM.defaultBlockState());
				}
			}
		}
		// The webs, high in the trees: an upside-down dome, near solid at its top middle and thinning out and down,
		// a light scatter above it, and strands hanging from it, longest in the middle.
		int roof = roof();
		double reach = SpiderTuning.LAIR_TREE_RING + SpiderTuning.LAIR_TREE_JITTER + 2.0;
		double inner = SpiderTuning.LAIR_TREE_RING - 1.5;
		for (int x = cx - (int) reach; x <= cx + (int) reach; x++) {
			for (int z = cz - (int) reach; z <= cz + (int) reach; z++) {
				double d = Math.sqrt(Mth.square(x + 0.5 - cx) + Mth.square(z + 0.5 - cz));
				if (d > reach) {
					continue;
				}
				double fill = webFill(d / reach);
				int y = roof;
				if (noise(x, y + 1, z, 6) < fill * SpiderTuning.LAIR_WEB_ABOVE_FILL) {
					web(b, x, y + 1, z);
				}
				for (int k = 0; k <= SpiderTuning.LAIR_WEB_DEPTH; k++) {
					double e = Math.sqrt(Mth.square(d / reach) + Mth.square((double) k / SpiderTuning.LAIR_WEB_DEPTH));
					if (noise(x, y - k, z, 5 + k) < webFill(e)) {
						web(b, x, y - k, z);
					}
				}
				if (d < inner && noise(x, y - 1, z, 7) < SpiderTuning.LAIR_HANGING_WEBS * fill) {
					int run = 1 + (int) (noise(x, y - 2, z, 8) * SpiderTuning.LAIR_HANGING_RUN * (1.0 - d / inner));
					for (int k = 1; k <= run; k++) {
						web(b, x, y - k, z);
					}
				}
			}
		}
		// webs only on trees that stand
		for (int i = 0; i < trees.size(); i++) {
			int next = (i + 1) % trees.size();
			if (grown[i]) {
				trunkWebs(b, trees.get(i));
			}
			if (grown[i] && grown[next]) {
				curtain(b, trees.get(i), trees.get(next), i, i == entrance);
			}
		}
	}

	/** How full a web layer is at {@code f} of the way out (0 the middle, 1 the edge): near solid, falling away. */
	private static double webFill(double f) {
		if (f >= 1.0) {
			return 0.0;
		}
		return SpiderTuning.LAIR_WEB_EDGE_FILL + (SpiderTuning.LAIR_WEB_CORE_FILL - SpiderTuning.LAIR_WEB_EDGE_FILL) * Math.pow(1.0 - f, SpiderTuning.LAIR_WEB_FALLOFF);
	}

	/** Within 2 blocks of a giant's trunk. */
	private boolean nearTrunk(int x, int z) {
		for (Tree t : trees) {
			if (x >= t.x - 2 && x <= t.x + 3 && z >= t.z - 2 && z <= t.z + 3) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Grows one giant, forced: stood on the highest of its four ground columns, on a 2x2 of podzol with dirt packed
	 * under it, and if vanilla still refuses, the trunk's way cleared and grown again. Whether it stands.
	 */
	private boolean grow(ClippedBuild b, ChunkGenerator generator, Feature feature, Tree t, int index) {
		int ground = t.y;
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				ground = Math.max(ground, b.ground(t.x + dx, t.z + dz));
			}
		}
		for (int x = t.x - 1; x <= t.x + 2; x++) {
			for (int z = t.z - 1; z <= t.z + 2; z++) {
				b.clearCover(x, z);
			}
		}
		// a neighbour's hanging vines would stop vanilla growing it
		for (int x = t.x - 2; x <= t.x + 3; x++) {
			for (int z = t.z - 2; z <= t.z + 3; z++) {
				for (int y = ground + 1; y <= ground + 40; y++) {
					if (b.inside(x, y, z) && b.level().getBlockState(new BlockPos(x, y, z)).is(Blocks.VINE)) {
						b.put(x, y, z, Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
		// the 2x2 footing
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				b.put(t.x + dx, ground, t.z + dz, Blocks.PODZOL.defaultBlockState());
				for (int y = ground - 1; y >= ground - 6 && b.inside(t.x + dx, y, t.z + dz)
						&& b.level().getBlockState(new BlockPos(t.x + dx, y, t.z + dz)).canBeReplaced(); y--) {
					b.put(t.x + dx, y, t.z + dz, Blocks.DIRT.defaultBlockState());
				}
			}
		}
		long pick = seed * 31L + index * 1009L;
		int height = t.height;
		if (feature instanceof TreeFeature tree) {
			for (int k = 0; k < 64; k++) {
				int h = tree.trunkPlacer().getTreeHeight(RandomSource.create(seed * 31L + index * 1009L + k));
				if (h >= t.height) {
					pick = seed * 31L + index * 1009L + k;
					height = h;
					break;
				}
			}
		}
		BlockPos at = new BlockPos(t.x, ground + 1, t.z);
		if (feature.place(b.level(), generator, RandomSource.create(pick), at)) {
			return true;
		}
		// the trunk's way cleared of anything but wood and leaves
		for (int x = t.x - 2; x <= t.x + 3; x++) {
			for (int z = t.z - 2; z <= t.z + 3; z++) {
				for (int y = ground + 1; y <= ground + height + 2; y++) {
					if (b.inside(x, y, z)) {
						BlockState state = b.level().getBlockState(new BlockPos(x, y, z));
						if (!state.isAir() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
							b.put(x, y, z, Blocks.AIR.defaultBlockState());
						}
					}
				}
			}
		}
		if (feature.place(b.level(), generator, RandomSource.create(pick), at)) {
			return true;
		}
		io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.LOGGER.warn("A spider lair's tree at {} didn't grow", at);
		return false;
	}

	/** Cobwebs clinging round a trunk, more of them higher up. */
	private void trunkWebs(ClippedBuild b, Tree t) {
		for (int y = t.y + 2; y <= roof() + 2; y++) {
			double up = (y - t.y) / (double) Math.max(1, roof() - t.y);
			for (int dx = -1; dx <= 2; dx++) {
				for (int dz = -1; dz <= 2; dz++) {
					boolean ring = dx == -1 || dx == 2 || dz == -1 || dz == 2;
					if (ring && noise(t.x + dx, y, t.z + dz, 40) < SpiderTuning.LAIR_TRUNK_WEBS * (0.4 + up)) {
						web(b, t.x + dx, y, t.z + dz);
					}
				}
			}
		}
	}

	/** A web wall between two trees, thin low down and thick up toward the roof; at the way in, only the top half. */
	private void curtain(ClippedBuild b, Tree a, Tree c, int index, boolean way) {
		double ax = a.cx();
		double az = a.cz();
		double bx = c.cx();
		double bz = c.cz();
		double len = Math.sqrt(Mth.square(bx - ax) + Mth.square(bz - az));
		int top = roof();
		for (double s = 1.5; s <= len - 1.5; s += 0.5) {
			double u = s / len;
			int x = Mth.floor(ax + (bx - ax) * u);
			int z = Mth.floor(az + (bz - az) * u);
			int base = Mth.floor(Mth.lerp(u, a.y, c.y));
			int from = base + (way ? SpiderTuning.LAIR_WAY_IN_HEIGHT : 2);
			for (int y = from; y <= top; y++) {
				double up = (y - base) / (double) Math.max(1, top - base);
				if (noise(x, y, z, 80 + index) < SpiderTuning.LAIR_CURTAIN_FILL * (0.35 + up)) {
					web(b, x, y, z);
				}
			}
		}
	}

	/** A cobweb where nothing is: air, plants and vines give way, leaves and logs don't. */
	private static void web(ClippedBuild b, int x, int y, int z) {
		if (!b.inside(x, y, z)) {
			return;
		}
		BlockState was = b.level().getBlockState(new BlockPos(x, y, z));
		if (was.isAir() || was.is(BlockTags.REPLACEABLE) || was.is(Blocks.VINE)) {
			b.put(x, y, z, Blocks.COBWEB.defaultBlockState());
		}
	}

	/** Bamboo in the glade goes too (it isn't cover to the camp clearing). */
	private static void clearBamboo(ClippedBuild b, int x, int z) {
		int g = b.ground(x, z);
		if (g == Integer.MIN_VALUE) {
			return;
		}
		for (int y = g + 1; y < g + 40; y++) {
			BlockState s = b.level().getBlockState(new BlockPos(x, y, z));
			if (s.is(Blocks.BAMBOO) || s.is(Blocks.BAMBOO_SAPLING)) {
				b.put(x, y, z, Blocks.AIR.defaultBlockState());
			}
		}
	}

	/** A fixed 0-1 value for a cell, from the lair's seed. */
	private double noise(int x, int y, int z, int salt) {
		long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L) ^ (salt * 0x27D4EB2F165667C5L);
		h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		h ^= h >>> 31;
		return (h >>> 11) * 0x1.0p-53;
	}
}
