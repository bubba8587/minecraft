// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.rope;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.Vec3;

/** Natural Swinging Vine spans between two canopy leaf blocks of one chunk with a clear line between, in vine biomes. */
public final class SwingingVineFeature implements Feature {
	public static final SwingingVineFeature INSTANCE = new SwingingVineFeature();
	public static final MapCodec<SwingingVineFeature> CODEC = MapCodec.unit(INSTANCE);
	private static final int MIN_SPAN = 5;
	private static final int MAX_SPAN = 12;
	private static final int MAX_RISE = 4;
	private static final int MAX_LINE_CHECKS = 64;
	/** The deepest a curtain strip hangs, as a share of its depth (the renderer varies each strip -15% to +10%). */
	private static final double CURTAIN_VARIATION_MAX = 1.1;

	private SwingingVineFeature() {
	}

	@Override
	public MapCodec<? extends Feature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int chunkX = origin.getX() & ~15;
		int chunkZ = origin.getZ() & ~15;
		List<BlockPos> leaves = new ArrayList<>();
		for (int dx = 0; dx < 16; dx++) {
			for (int dz = 0; dz < 16; dz++) {
				int x = chunkX + dx;
				int z = chunkZ + dz;
				BlockPos leaf = findUndersideLeaf(level, x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
				if (leaf != null) {
					leaves.add(leaf);
				}
			}
		}
		Util.shuffle(leaves, random);
		int lines = 0;
		for (int i = 0; i < leaves.size() && lines < MAX_LINE_CHECKS; i++) {
			BlockPos a = leaves.get(i);
			for (int j = i + 1; j < leaves.size() && lines < MAX_LINE_CHECKS; j++) {
				BlockPos b = leaves.get(j);
				int dx = b.getX() - a.getX();
				int dz = b.getZ() - a.getZ();
				int distSqr = dx * dx + dz * dz;
				if (distSqr < MIN_SPAN * MIN_SPAN || distSqr > MAX_SPAN * MAX_SPAN || Math.abs(a.getY() - b.getY()) > MAX_RISE) {
					continue;
				}
				lines++;
				if (!hasClearSpan(level, a, b)) {
					continue;
				}
				RopeAnchorEntity entity = Ropes.ROPE_ANCHOR.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
				if (entity == null) {
					return false;
				}
				entity.configureSpan(a, b, true, rollBreakChance(random), true);
				level.addFreshEntity(entity);
				return true;
			}
		}
		return false;
	}

	/** Picks 0% (never breaks), 25%, 50%, or 100% snap chance for natural vines. */
	public static int rollBreakChance(RandomSource random) {
		int roll = random.nextInt(20);
		if (roll < 8) {
			return 0;
		}
		if (roll < 13) {
			return 25;
		}
		if (roll < 17) {
			return 50;
		}
		return 100;
	}

	private static BlockPos findUndersideLeaf(WorldGenLevel level, int x, int topY, int z) {
		int minY = Math.max(level.getMinY() + 4, topY - 14);
		for (int y = topY; y >= minY; y--) {
			BlockPos p = new BlockPos(x, y, z);
			if (level.getBlockState(p).is(BlockTags.LEAVES) && open(level, p.below()) && open(level, p.below(2)) && open(level, p.below(3))) {
				return p;
			}
		}
		return null;
	}

	/** Room for a vine to hang through: nothing solid, no water, no leaves (vanilla's hanging vines and grass are fine). */
	private static boolean open(WorldGenLevel level, BlockPos p) {
		BlockState state = level.getBlockState(p);
		return state.getCollisionShape(level, p).isEmpty() && state.getFluidState().isEmpty() && !state.is(BlockTags.LEAVES);
	}

	/** Room along the whole sagging vine, as it is drawn, and under it down to the bottom of its leaf curtain. */
	public static boolean hasClearSpan(WorldGenLevel level, BlockPos a, BlockPos b) {
		Vec3 start = new Vec3(a.getX() + 0.5, a.getY() + 0.08, a.getZ() + 0.5);
		Vec3 end = new Vec3(b.getX() + 0.5, b.getY() + 0.08, b.getZ() + 0.5);
		float sag = RopeAnchorEntity.spanSag(start.subtract(end).horizontalDistance());
		int steps = Math.max(8, (int) Math.ceil(start.distanceTo(end) * 2.0));
		for (int i = 1; i < steps; i++) {
			float t = (float) i / steps;
			Vec3 pt = start.lerp(end, t).add(0.0, -4.0 * t * (1.0 - t) * sag, 0.0);
			double depth = RopeAnchorEntity.vineCurtainDepth(t) * CURTAIN_VARIATION_MAX;
			for (double down = 0.0; ; down = Math.min(depth, down + 0.5)) {
				BlockPos at = BlockPos.containing(pt.x, pt.y - down, pt.z);
				if (!at.equals(a) && !at.equals(b) && !open(level, at)) {
					return false;
				}
				if (down >= depth) {
					break;
				}
			}
		}
		return true;
	}
}
