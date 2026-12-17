// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Half-open Slime Geode feature (specs/slimes.md): mud outer shell, honey middle layer, slime inner lining with Budding Slime. */
public record SlimeGeodeFeature(boolean surface) implements Feature {
	public static final MapCodec<SlimeGeodeFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.BOOL.fieldOf("surface").forGetter(SlimeGeodeFeature::surface)
	).apply(i, SlimeGeodeFeature::new));

	private static final Direction[] HORIZONTAL = { Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST };
	private static final Direction[] ALL_DIRS = Direction.values();

	@Override
	public MapCodec<SlimeGeodeFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		float chance = this.surface ? SlimeTuning.SWAMP_CHUNK_CHANCE : SlimeTuning.UNDERGROUND_CHUNK_CHANCE;
		if (random.nextFloat() >= chance) {
			return false;
		}
		int radius = SlimeTuning.GEODE_MIN_RADIUS + random.nextInt(SlimeTuning.GEODE_MAX_RADIUS - SlimeTuning.GEODE_MIN_RADIUS + 1);
		int x = (origin.getX() & ~15) + 8;
		int z = (origin.getZ() & ~15) + 8;
		BlockPos centre;
		if (this.surface) {
			int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
			int sea = level.getSeaLevel();
			// Keep the cavity floor above water so swamp Slimes do not spawn drowning.
			if (groundY < sea || !level.getFluidState(new BlockPos(x, groundY - 1, z)).isEmpty()) {
				return false;
			}
			centre = new BlockPos(x, Math.max(groundY + 2, sea + radius - 2), z);
		} else {
			int minY = Math.max(SlimeTuning.UNDERGROUND_MIN_Y, level.getMinY() + radius + 4);
			int maxY = Math.min(SlimeTuning.UNDERGROUND_MAX_Y, level.getMaxY() - radius - 4);
			if (maxY <= minY) {
				return false;
			}
			int y = minY + random.nextInt(maxY - minY + 1);
			centre = new BlockPos(x, y, z);
			if (!level.getBlockState(centre).isSolid() || !level.getFluidState(centre).isEmpty()) {
				return false;
			}
		}
		Direction openDir = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
		buildGeode(level, centre, radius, openDir, random);
		return true;
	}

	/** Builds a half-open Slime Geode at {@code centre} and registers it in {@link SlimeGeodes}; returns the registered geode. */
	public static SlimeGeodes.Geode buildGeode(WorldGenLevel level, BlockPos centre, int radius, Direction openDir, RandomSource random) {
		double innerR = radius - 2.6;
		double midR = radius - 1.4;
		double outerR = radius;
		int ox = openDir.getStepX();
		int oz = openDir.getStepZ();
		List<BlockPos> innerSlime = new ArrayList<>();

		for (BlockPos pos : BlockPos.betweenClosed(
				centre.offset(-radius, -radius, -radius),
				centre.offset(radius, radius, radius))) {
			int dx = pos.getX() - centre.getX();
			int dy = pos.getY() - centre.getY();
			int dz = pos.getZ() - centre.getZ();
			double dist = Math.sqrt((double) dx * dx + (double) dy * dy + (double) dz * dz);
			// Gentle deterministic surface wobble so the geode looks organic.
			double wobble = ((((pos.getX() * 73 + pos.getY() * 19 + pos.getZ() * 37) & 15) / 15.0) - 0.5) * 0.55;
			double d = dist + wobble;
			if (d > outerR) {
				continue;
			}
			BlockState existing = level.getBlockState(pos);
			if (existing.getDestroySpeed(level, pos) < 0.0F) {
				continue;
			}
			// Half-open front/upper mouth facing openDir.
			double forward = dx * ox + dz * oz;
			boolean inMouth = forward > radius * 0.22 && dy >= -(radius / 3);
			if (inMouth) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				continue;
			}
			if (d <= innerR) {
				// Shallow slime floor cushion at the bottom of the cavity.
				if (dy <= -innerR + 1.0 && dy >= -innerR - 0.5) {
					level.setBlock(pos, Blocks.SLIME_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
				} else {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			} else if (d <= midR) {
				level.setBlock(pos, Blocks.SLIME_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
				innerSlime.add(pos.immutable());
			} else if (d <= outerR - 0.9) {
				BlockState mid = random.nextFloat() < 0.65F
						? Blocks.HONEY_BLOCK.defaultBlockState()
						: Blocks.HONEYCOMB_BLOCK.defaultBlockState();
				level.setBlock(pos, mid, Block.UPDATE_CLIENTS);
			} else {
				float roll = random.nextFloat();
				BlockState outer = roll < 0.55F ? Blocks.MUD.defaultBlockState()
						: roll < 0.90F ? Blocks.PACKED_MUD.defaultBlockState()
						: Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState();
				level.setBlock(pos, outer, Block.UPDATE_CLIENTS);
			}
		}

		// Pick cavity-facing inner Slime Blocks and convert a share to Budding Slime.
		List<BlockPos> exposed = new ArrayList<>();
		for (BlockPos p : innerSlime) {
			if (hasAdjacentAir(level, p)) {
				exposed.add(p);
			}
		}
		net.minecraft.util.Util.shuffle(exposed, random);
		int targetBuds = Math.min(exposed.size(), Math.max(SlimeTuning.MIN_BUDS,
				Math.min(SlimeTuning.MAX_BUDS, Math.round(exposed.size() * SlimeTuning.BUD_SHARE))));
		List<BlockPos> buds = new ArrayList<>(targetBuds);
		for (int i = 0; i < targetBuds; i++) {
			BlockPos bud = exposed.get(i);
			level.setBlock(bud, ModBlocks.BUDDING_SLIME.defaultBlockState(), Block.UPDATE_CLIENTS);
			buds.add(bud);
		}
		ServerLevel serverLevel = level.getLevel();
		return SlimeGeodes.get(serverLevel).register(centre.immutable(), radius, buds);
	}

	private static boolean hasAdjacentAir(WorldGenLevel level, BlockPos pos) {
		for (Direction dir : ALL_DIRS) {
			if (level.getBlockState(pos.relative(dir)).isAir()) {
				return true;
			}
		}
		return false;
	}
}
