// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.shared.world.StructurePieces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/** Half-open Slime Geode feature (specs/slimes.md): mud outer shell, honey middle layer, slime inner lining with Budding Slime. */
public record SlimeGeodeFeature(boolean surface) implements Feature {
	public static final MapCodec<SlimeGeodeFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.BOOL.fieldOf("surface").forGetter(SlimeGeodeFeature::surface)
	).apply(i, SlimeGeodeFeature::new));

	private static final Direction[] HORIZONTAL = { Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST };
	private static final Direction[] ALL_DIRS = Direction.values();
	private static final int[] INITIAL_SIZES = { 1, 2, 4 };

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
			// Swamp placement: above the waterline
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
		if (StructurePieces.touch(level, footprint(centre, radius, this.surface))) {
			return false;
		}
		Direction openDir = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
		if (buildGeode(level, centre, radius, openDir, random) == null) {
			return false;
		}
		SlimeGeodeBlend.blend(level, centre, radius, openDir, this.surface, random);
		return true;
	}

	/** Everything a geode may change: its shell and, on the surface, its mound. */
	public static BoundingBox footprint(BlockPos centre, int radius, boolean surface) {
		int out = radius + (surface ? SlimeTuning.MOUND_REACH : 0);
		int down = radius + (surface ? SlimeTuning.MOUND_MAX_DROP : 0);
		return new BoundingBox(centre.getX() - out, centre.getY() - down, centre.getZ() - out,
				centre.getX() + out, centre.getY() + radius, centre.getZ() + out);
	}

	/** A built Slime Geode: its Budding Slime blocks and the slimes placed in it. */
	public record Built(List<BlockPos> buds, List<Slime> slimes) {
	}

	/** Builds a half-open Slime Geode at {@code centre}, or returns null where it would open onto water or lava. */
	public static @Nullable Built buildGeode(WorldGenLevel level, BlockPos centre, int radius, Direction openDir, RandomSource random) {
		double innerR = radius - SlimeTuning.CAVITY_INSET;
		double midR = radius - SlimeTuning.LINING_INSET;
		double outerR = radius;
		int ox = openDir.getStepX();
		int oz = openDir.getStepZ();
		Map<BlockPos, Layer> plan = new LinkedHashMap<>();

		// Layout pass
		for (BlockPos pos : BlockPos.betweenClosed(
				centre.offset(-radius, -radius, -radius),
				centre.offset(radius, radius, radius))) {
			int dx = pos.getX() - centre.getX();
			int dy = pos.getY() - centre.getY();
			int dz = pos.getZ() - centre.getZ();
			double d = shellDistance(pos, centre);
			if (d > outerR) {
				continue;
			}
			double forward = dx * ox + dz * oz;
			boolean inMouth = forward > radius * SlimeTuning.MOUTH_FORWARD_SHARE && dy >= -(radius / 3);
			Layer layer;
			if (inMouth) {
				layer = Layer.AIR;
			} else if (d <= innerR) {
				layer = dy <= -innerR + 1.0 && dy >= -innerR - 0.5 ? Layer.SLIME_FLOOR : Layer.AIR;
			} else if (d <= midR) {
				layer = Layer.LINING;
			} else if (d <= outerR - SlimeTuning.HONEY_INSET) {
				layer = Layer.HONEY;
			} else {
				layer = Layer.MUD;
			}
			plan.put(pos.immutable(), layer);
		}

		// Flood check: no opened block may hold or touch a fluid the shell doesn't seal
		for (Map.Entry<BlockPos, Layer> e : plan.entrySet()) {
			if (e.getValue() != Layer.AIR) {
				continue;
			}
			BlockPos pos = e.getKey();
			if (!level.getFluidState(pos).isEmpty()) {
				return null;
			}
			for (Direction dir : ALL_DIRS) {
				BlockPos side = pos.relative(dir);
				if (!plan.containsKey(side) && !level.getFluidState(side).isEmpty()) {
					return null;
				}
			}
		}

		// Placement pass
		List<BlockPos> lining = new ArrayList<>();
		for (Map.Entry<BlockPos, Layer> e : plan.entrySet()) {
			BlockPos pos = e.getKey();
			BlockState existing = level.getBlockState(pos);
			if (existing.getDestroySpeed(level, pos) < 0.0F || existing.is(BlockTags.FEATURES_CANNOT_REPLACE)) {
				continue;
			}
			BlockState state = switch (e.getValue()) {
				case AIR -> Blocks.AIR.defaultBlockState();
				case SLIME_FLOOR, LINING -> Blocks.SLIME_BLOCK.defaultBlockState();
				case HONEY -> random.nextFloat() < SlimeTuning.HONEY_SHARE
						? Blocks.HONEY_BLOCK.defaultBlockState()
						: Blocks.HONEYCOMB_BLOCK.defaultBlockState();
				case MUD -> mud(random);
			};
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			if (e.getValue() == Layer.LINING) {
				lining.add(pos);
			}
		}

		// Budding Slime on cavity-facing lining
		List<BlockPos> exposed = new ArrayList<>();
		for (BlockPos p : lining) {
			if (hasAdjacentAir(level, p)) {
				exposed.add(p);
			}
		}
		Util.shuffle(exposed, random);
		int targetBuds = Math.min(exposed.size(), Math.max(SlimeTuning.MIN_BUDS,
				Math.min(SlimeTuning.MAX_BUDS, Math.round(exposed.size() * SlimeTuning.BUD_SHARE))));
		List<BlockPos> buds = new ArrayList<>(targetBuds);
		for (int i = 0; i < targetBuds; i++) {
			BlockPos bud = exposed.get(i);
			level.setBlock(bud, ModBlocks.BUDDING_SLIME.defaultBlockState(), Block.UPDATE_CLIENTS);
			buds.add(bud);
		}
		return new Built(buds, placeInitialSlimes(level, centre, radius, random));
	}

	/** Places 2-3 persistent, randomly sized slimes in the cavity, inside the weighted cap. */
	private static List<Slime> placeInitialSlimes(WorldGenLevel level, BlockPos centre, int radius, RandomSource random) {
		List<Slime> placed = new ArrayList<>();
		int count = SlimeTuning.INITIAL_SLIME_MIN + random.nextInt(SlimeTuning.INITIAL_SLIME_MAX - SlimeTuning.INITIAL_SLIME_MIN + 1);
		int budget = SlimeTuning.MAX_WEIGHTED_SLIMES;
		int inner = Math.max(2, radius - 3);
		for (int i = 0; i < count && budget > 0; i++) {
			int size = INITIAL_SIZES[random.nextInt(INITIAL_SIZES.length)];
			while (SlimeGeodes.slimeWeight(size) > budget && size > 1) {
				size /= 2;
			}
			for (int attempt = 0; attempt < 12; attempt++) {
				BlockPos spot = centre.offset(random.nextInt(inner * 2 + 1) - inner,
						random.nextInt(inner) - inner / 2, random.nextInt(inner * 2 + 1) - inner);
				if (level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir()) {
					Slime slime = EntityTypes.SLIME.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
					if (slime != null) {
						slime.setSize(size, true);
						slime.setPersistenceRequired();
						slime.snapTo(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
						level.addFreshEntityWithPassengers(slime);
						placed.add(slime);
						budget -= SlimeGeodes.slimeWeight(size);
					}
					break;
				}
			}
		}
		return placed;
	}

	/** One block of the outer rind's mix. */
	static BlockState mud(RandomSource random) {
		float roll = random.nextFloat();
		return roll < SlimeTuning.MUD_SHARE ? Blocks.MUD.defaultBlockState()
				: roll < SlimeTuning.MUD_SHARE + SlimeTuning.PACKED_MUD_SHARE ? Blocks.PACKED_MUD.defaultBlockState()
				: Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState();
	}

	/** Whether {@code pos} is part of the geode: its shell, cavity or mouth. */
	static boolean inShell(BlockPos pos, BlockPos centre, int radius) {
		return shellDistance(pos, centre) <= radius && Math.abs(pos.getX() - centre.getX()) <= radius
				&& Math.abs(pos.getY() - centre.getY()) <= radius && Math.abs(pos.getZ() - centre.getZ()) <= radius;
	}

	/** Distance from the centre with the shell's wobble. */
	static double shellDistance(BlockPos pos, BlockPos centre) {
		double dist = Math.sqrt(pos.distSqr(centre));
		double wobble = ((((pos.getX() * 73 + pos.getY() * 19 + pos.getZ() * 37) & 15) / 15.0) - 0.5) * SlimeTuning.SHELL_WOBBLE;
		return dist + wobble;
	}

	private enum Layer {
		AIR,
		SLIME_FLOOR,
		LINING,
		HONEY,
		MUD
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
