// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.shared.world.CommandBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Glide rings overgrown by where they stand: moss, plants, vines, snow or dry grass, never in the flight path (specs/wanderings/structures.md). */
public final class GlideRingDressing {
	private GlideRingDressing() {
	}

	/** What grows on a ring. */
	public enum Theme {
		LUSH, CHERRY, MEADOW, SEA, SNOW, DRY, MUSHROOM
	}

	/** How overgrown a ring is: 0 bare, 1 light, 2 heavy. */
	public static int intensity(long seed) {
		float r = roll(seed, BlockPos.ZERO, 100);
		return r < WanderingsTuning.GLIDE_DRESS_BARE ? 0 : r < WanderingsTuning.GLIDE_DRESS_BARE + WanderingsTuning.GLIDE_DRESS_LIGHT ? 1 : 2;
	}

	public static Theme theme(Holder<Biome> biome, int style) {
		if (style == SitePiece.SNOW || biome.is(ModStructures.SNOW_BRICK_BIOMES)) {
			return Theme.SNOW;
		}
		if (style == SitePiece.SANDSTONE || style == SitePiece.RED_SANDSTONE || biome.is(BiomeTags.IS_SAVANNA)) {
			return Theme.DRY;
		}
		if (biome.is(Biomes.MUSHROOM_FIELDS)) {
			return Theme.MUSHROOM;
		}
		if (biome.is(Biomes.CHERRY_GROVE)) {
			return Theme.CHERRY;
		}
		if (biome.is(Biomes.MEADOW)) {
			return Theme.MEADOW;
		}
		return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) ? Theme.SEA : Theme.LUSH;
	}

	static void dress(GlideRingPiece ring, WorldGenLevel level, BoundingBox chunkBB) {
		int heavy = intensity(ring.seed());
		if (heavy == 0) {
			return;
		}
		BlockPos c = ring.center();
		Theme theme = theme(level.getBiome(c), ring.style());
		Vec3 n = GlideCourse.dir(ring.facing());
		for (BlockPos p : BlockPos.betweenClosed(c.offset(-4, -4, -4), c.offset(4, 4, 4))) {
			if (!chunkBB.isInside(p) || !ring.ringBlock(level.getBlockState(p))) {
				continue;
			}
			BlockPos at = p.immutable();
			grow(ring, level, chunkBB, at, theme, heavy, n);
		}
	}

	private static void grow(GlideRingPiece ring, WorldGenLevel level, BoundingBox chunkBB, BlockPos p, Theme theme, int heavy, Vec3 n) {
		long seed = ring.seed();
		BlockState state = level.getBlockState(p);
		boolean green = theme == Theme.LUSH || theme == Theme.CHERRY || theme == Theme.MEADOW || theme == Theme.SEA;
		float lushness = theme == Theme.SEA ? 0.4F * heavy : heavy;
		if (green && state.isSolidRender() && roll(seed, p, 1) < 0.12F * lushness) {
			level.setBlock(p, Blocks.MOSS_BLOCK.defaultBlockState(), CommandBuilds.PIECE_FLAGS);
			state = Blocks.MOSS_BLOCK.defaultBlockState();
		}
		BlockPos top = p.above();
		if (free(ring, level, chunkBB, top, n) && state.isFaceSturdy(level, p, Direction.UP)) {
			BlockState plant = topPlant(theme, heavy, roll(seed, p, 2), roll(seed, p, 3));
			if (plant != null) {
				level.setBlock(top, plant, CommandBuilds.PIECE_FLAGS);
			}
		}
		if (green) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos side = p.relative(d);
				if (outward(ring, p, side) && free(ring, level, chunkBB, side, n) && state.isFaceSturdy(level, p, d)
						&& roll(seed, p, 10 + d.get2DDataValue()) < 0.1F * lushness) {
					BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(d.getOpposite()), true);
					int length = 1 + (int) (roll(seed, p, 20 + d.get2DDataValue()) * (2 + 2 * heavy));
					for (int k = 0; k < length && free(ring, level, chunkBB, side.below(k), n); k++) {
						level.setBlock(side.below(k), vine, CommandBuilds.PIECE_FLAGS);
					}
				}
			}
		}
		BlockPos under = p.below();
		if (ring.floating() && green && free(ring, level, chunkBB, under, n) && state.isFaceSturdy(level, p, Direction.DOWN)) {
			float r = roll(seed, p, 30);
			if (heavy == 2 && theme != Theme.SEA && r < 0.07F) {
				hang(ring, level, chunkBB, under, n, roll(seed, p, 31) < 0.5F, 1 + (int) (roll(seed, p, 32) * 3), roll(seed, p, 33));
			} else if (r < 0.06F * lushness + 0.07F) {
				level.setBlock(under, Blocks.GLOW_LICHEN.defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.UP), true), CommandBuilds.PIECE_FLAGS);
			}
		}
	}

	/** Something growing on a ring's top face, or null for bare. */
	private static BlockState topPlant(Theme theme, int heavy, float r, float pick) {
		return switch (theme) {
			case SNOW -> r < 0.45F * heavy ? Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + (int) (pick * (1 + heavy))) : null;
			case DRY -> r < 0.08F * heavy ? (pick < 0.3F ? Blocks.DEAD_BUSH : pick < 0.8F ? Blocks.SHORT_DRY_GRASS : Blocks.TALL_DRY_GRASS).defaultBlockState()
					: null;
			case MUSHROOM -> r < 0.12F * heavy ? (pick < 0.5F ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState() : null;
			case CHERRY -> r < 0.3F * heavy ? Blocks.PINK_PETALS.defaultBlockState()
					: r < 0.4F * heavy ? Blocks.MOSS_CARPET.defaultBlockState() : null;
			case MEADOW -> r < 0.15F * heavy ? Blocks.WILDFLOWERS.defaultBlockState()
					: r < 0.3F * heavy ? (pick < 0.5F ? Blocks.SHORT_GRASS : Blocks.MOSS_CARPET).defaultBlockState() : null;
			case SEA -> r < 0.1F * heavy ? Blocks.MOSS_CARPET.defaultBlockState() : null;
			case LUSH -> r < 0.3F * heavy ? Blocks.MOSS_CARPET.defaultBlockState()
					: r < 0.42F * heavy ? (pick < 0.6F ? Blocks.SHORT_GRASS : pick < 0.85F ? Blocks.FERN : Blocks.FIREFLY_BUSH).defaultBlockState() : null;
		};
	}

	/** Glow berry vines or pale hanging moss, {@code length} long, from under a floating ring. */
	private static void hang(GlideRingPiece ring, WorldGenLevel level, BoundingBox chunkBB, BlockPos from, Vec3 n, boolean moss, int length, float berries) {
		int k = 0;
		while (k < length && free(ring, level, chunkBB, from.below(k), n)) {
			k++;
		}
		for (int i = 0; i < k; i++) {
			boolean tip = i == k - 1;
			BlockState s = moss ? Blocks.PALE_HANGING_MOSS.defaultBlockState().setValue(HangingMossBlock.TIP, tip)
					: (tip ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState().setValue(CaveVines.BERRIES, berries < 0.5F);
			level.setBlock(from.below(i), s, CommandBuilds.PIECE_FLAGS);
		}
	}

	/** Air in reach of this chunk's build and clear of the ring's flight path (its opening, 2.5 in front and behind). */
	private static boolean free(GlideRingPiece ring, WorldGenLevel level, BoundingBox chunkBB, BlockPos q, Vec3 n) {
		if (!chunkBB.isInside(q) || !level.getBlockState(q).isAir()) {
			return false;
		}
		Vec3 d = Vec3.atCenterOf(q).subtract(Vec3.atCenterOf(ring.center()));
		double a = d.dot(n);
		double r = d.subtract(n.scale(a)).length();
		return !(r < WanderingsTuning.GLIDE_RING_RADIUS + 0.5 && Math.abs(a) <= 2.5);
	}

	/** Whether {@code side} lies farther from the ring's middle than {@code p} (an outer face). */
	private static boolean outward(GlideRingPiece ring, BlockPos p, BlockPos side) {
		return side.distSqr(ring.center()) > p.distSqr(ring.center());
	}

	private static float roll(long seed, BlockPos p, int salt) {
		long h = RandomSupport.mixStafford13(seed ^ p.asLong() * 0x9E3779B97F4A7C15L ^ (long) salt * 0xD1B54A32D192ED03L);
		return (h >>> 40) / (float) (1L << 24);
	}
}
