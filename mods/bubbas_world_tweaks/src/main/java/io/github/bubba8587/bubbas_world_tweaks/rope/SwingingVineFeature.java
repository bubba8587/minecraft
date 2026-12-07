// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.rope;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.phys.Vec3;

/** Spawns natural Swinging Vine spans between canopy leaf blocks with clear LOS in vine biomes. */
public final class SwingingVineFeature implements Feature {
	public static final SwingingVineFeature INSTANCE = new SwingingVineFeature();
	public static final MapCodec<SwingingVineFeature> CODEC = MapCodec.unit(INSTANCE);
	private static final int MIN_SPAN = 5;
	private static final int MAX_SPAN = 12;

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
		for (int attempt = 0; attempt < 8; attempt++) {
			int ax = chunkX + random.nextInt(16);
			int az = chunkZ + random.nextInt(16);
			int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, ax, az);
			BlockPos leafA = findUndersideLeaf(level, ax, topY, az);
			if (leafA == null) {
				continue;
			}
			for (int targetTry = 0; targetTry < 6; targetTry++) {
				int dx = random.nextInt(MAX_SPAN * 2 + 1) - MAX_SPAN;
				int dz = random.nextInt(MAX_SPAN * 2 + 1) - MAX_SPAN;
				int distSqr = dx * dx + dz * dz;
				if (distSqr < MIN_SPAN * MIN_SPAN || distSqr > MAX_SPAN * MAX_SPAN) {
					continue;
				}
				int bx = ax + dx;
				int bz = az + dz;
				if ((bx >> 4) != (origin.getX() >> 4) || (bz >> 4) != (origin.getZ() >> 4)) {
					continue;
				}
				int bTopY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
				BlockPos leafB = findUndersideLeaf(level, bx, bTopY, bz);
				if (leafB == null || Math.abs(leafA.getY() - leafB.getY()) > 4) {
					continue;
				}
				if (!hasClearAirLine(level, leafA.below(), leafB.below())) {
					continue;
				}
				RopeAnchorEntity entity = Ropes.ROPE_ANCHOR.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
				if (entity != null) {
					entity.configureSpan(leafA, leafB, true, rollBreakChance(random), true);
					level.addFreshEntity(entity);
					return true;
				}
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
			if (level.getBlockState(p).is(BlockTags.LEAVES)
					&& level.getBlockState(p.below()).isAir()
					&& level.getBlockState(p.below(2)).isAir()
					&& level.getBlockState(p.below(3)).isAir()) {
				return p;
			}
		}
		return null;
	}

	private static boolean hasClearAirLine(WorldGenLevel level, BlockPos a, BlockPos b) {
		Vec3 start = Vec3.atCenterOf(a);
		Vec3 end = Vec3.atCenterOf(b);
		int steps = Math.max(4, (int) Math.ceil(start.distanceTo(end) * 2.0));
		for (int i = 0; i <= steps; i++) {
			Vec3 pt = start.lerp(end, (double) i / steps);
			BlockPos bp = BlockPos.containing(pt);
			if (!level.getBlockState(bp).isAir()) {
				return false;
			}
		}
		return true;
	}
}
