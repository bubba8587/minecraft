// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.trees.TallerTrees;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;

/** Grows vanilla tree features high over a test and measures them (specs/world-tweaks/taller-trees.md). */
final class TreeSurvey {
	/** A tree feature, its name, and whether it is a 2x2 trunk. */
	record Kind(String name, ResourceKey<Feature> key, boolean mega) {
	}

	/** One grown tree: placed, log height above the origin, leaf spread from the trunk, leaves, leaves left to decay, leaves trimmed. */
	record Tree(boolean placed, int height, int spread, int leaves, int farLeaves, long trimmed) {
	}

	static final List<Kind> SAPLINGS = List.of(
			new Kind("Oak", TreeFeatures.OAK, false),
			new Kind("Fancy oak", TreeFeatures.FANCY_OAK, false),
			new Kind("Swamp oak", TreeFeatures.SWAMP_OAK, false),
			new Kind("Birch", TreeFeatures.BIRCH, false),
			new Kind("Tall birch", TreeFeatures.SUPER_BIRCH_BEES, false),
			new Kind("Spruce", TreeFeatures.SPRUCE, false),
			new Kind("Pine", TreeFeatures.PINE, false),
			new Kind("Mega spruce", TreeFeatures.MEGA_SPRUCE, true),
			new Kind("Mega pine", TreeFeatures.MEGA_PINE, true),
			new Kind("Jungle", TreeFeatures.JUNGLE_TREE_NO_VINE, false),
			new Kind("Mega jungle", TreeFeatures.MEGA_JUNGLE_TREE, true),
			new Kind("Acacia", TreeFeatures.ACACIA, false),
			new Kind("Dark oak", TreeFeatures.DARK_OAK, true),
			new Kind("Pale oak", TreeFeatures.PALE_OAK, true),
			new Kind("Cherry", TreeFeatures.CHERRY, false),
			new Kind("Mangrove", TreeFeatures.MANGROVE, false),
			new Kind("Tall mangrove", TreeFeatures.TALL_MANGROVE, false),
			new Kind("Azalea", TreeFeatures.AZALEA_TREE, false),
			new Kind("Red poplar", TreeFeatures.RED_POPLAR, false));
	static final Kind BUSH = new Kind("Jungle bush", TreeFeatures.JUNGLE_BUSH, false);

	/** Half-width and height of the box cleared around each tree. */
	static final int REACH = 14;
	static final int TOP = 56;
	static final int BOTTOM = 8;

	private TreeSurvey() {
	}

	/** Where the trees grow: high over the test, clear of every other test. */
	static BlockPos site(GameTestHelper helper, int index) {
		BlockPos base = helper.absolutePos(BlockPos.ZERO);
		return new BlockPos(base.getX() + index * 3, 150, base.getZ());
	}

	static TreeFeature tree(GameTestHelper helper, Kind kind) {
		return (TreeFeature) helper.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(kind.key()).value();
	}

	/** Grows the tree at {@code origin} from {@code seed}, measures it, then clears it. */
	static Tree grow(GameTestHelper helper, Kind kind, BlockPos origin, long seed, boolean vanilla) {
		ServerLevel level = helper.getLevel();
		clear(level, origin);
		boolean mangrove = kind.key() == TreeFeatures.MANGROVE || kind.key() == TreeFeatures.TALL_MANGROVE;
		int pad = mangrove ? 8 : kind.mega() ? 3 : 2;
		BlockState ground = (mangrove ? Blocks.MUD : Blocks.GRASS_BLOCK).defaultBlockState();
		for (int x = -pad; x <= pad + 1; x++) {
			for (int z = -pad; z <= pad + 1; z++) {
				for (int y = mangrove ? -3 : -1; y <= -1; y++) {
					level.setBlock(origin.offset(x, y, z), y == -3 ? Blocks.DIRT.defaultBlockState() : ground, Block.UPDATE_CLIENTS);
				}
			}
		}
		TallerTrees.vanillaForTests = vanilla;
		long trimmedBefore = TallerTrees.TRIMMED.get();
		boolean placed;
		try {
			placed = tree(helper, kind).place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), origin);
		} finally {
			TallerTrees.vanillaForTests = false;
		}
		Tree tree = measure(level, origin, kind.mega(), placed, TallerTrees.TRIMMED.get() - trimmedBefore);
		clear(level, origin);
		return tree;
	}

	private static Tree measure(ServerLevel level, BlockPos origin, boolean mega, boolean placed, long trimmed) {
		int height = 0;
		int spread = 0;
		int leaves = 0;
		int far = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = 0; y <= TOP; y++) {
			for (int x = -REACH; x <= REACH; x++) {
				for (int z = -REACH; z <= REACH; z++) {
					BlockState state = level.getBlockState(pos.setWithOffset(origin, x, y, z));
					if (state.is(BlockTags.LOGS)) {
						height = Math.max(height, y + 1);
					} else if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT)) {
						leaves++;
						int dx = mega && x > 0 ? x - 1 : Math.abs(x);
						int dz = mega && z > 0 ? z - 1 : Math.abs(z);
						spread = Math.max(spread, Math.max(dx, dz));
						if (state.getValue(LeavesBlock.DISTANCE) >= LeavesBlock.DECAY_DISTANCE) {
							far++;
						}
					}
				}
			}
		}
		return new Tree(placed, height, spread, leaves, far, trimmed);
	}

	private static void clear(ServerLevel level, BlockPos origin) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState();
		for (int y = -BOTTOM; y <= TOP; y++) {
			for (int x = -REACH; x <= REACH; x++) {
				for (int z = -REACH; z <= REACH; z++) {
					if (!level.getBlockState(pos.setWithOffset(origin, x, y, z)).isAir()) {
						level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					}
				}
			}
		}
	}

	/** Half-width of the crowding plot. */
	static final int PLOT = 12;

	/** Tries {@code attempts} trees at random spots of one plot, in order, as a dense forest does; returns how many grew. */
	static int crowd(GameTestHelper helper, Kind kind, int attempts, long seed, boolean vanilla) {
		ServerLevel level = helper.getLevel();
		BlockPos center = site(helper, 0);
		clearBox(level, center, PLOT + 10);
		for (int x = -PLOT; x <= PLOT + 1; x++) {
			for (int z = -PLOT; z <= PLOT + 1; z++) {
				level.setBlock(center.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		RandomSource spots = RandomSource.create(seed);
		TreeFeature tree = tree(helper, kind);
		int grew = 0;
		TallerTrees.vanillaForTests = vanilla;
		try {
			for (int i = 0; i < attempts; i++) {
				BlockPos origin = center.offset(spots.nextInt(2 * PLOT + 1) - PLOT, 0, spots.nextInt(2 * PLOT + 1) - PLOT);
				if (TreeFeature.validTreePos(level, origin) && level.getBlockState(origin.below()).is(Blocks.GRASS_BLOCK)
						&& tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed + i), origin)) {
					grew++;
				}
			}
		} finally {
			TallerTrees.vanillaForTests = false;
		}
		clearBox(level, center, PLOT + 10);
		return grew;
	}

	private static void clearBox(ServerLevel level, BlockPos center, int reach) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState();
		for (int y = -BOTTOM; y <= TOP; y++) {
			for (int x = -reach; x <= reach; x++) {
				for (int z = -reach; z <= reach; z++) {
					if (!level.getBlockState(pos.setWithOffset(center, x, y, z)).isAir()) {
						level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					}
				}
			}
		}
	}
}
