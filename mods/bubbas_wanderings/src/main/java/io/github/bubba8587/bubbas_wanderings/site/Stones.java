// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Biome-adaptive stone palettes for surface stone sites (standing stones, trilithons, twin boulders). */
public final class Stones {
	/** Full pillar/structure blocks, lintel slabs, and boulder blocks for a biome. */
	public record Palette(List<Block> pillars, List<Block> slabs, List<Block> boulders) {
	}

	public static final Palette TEMPERATE = new Palette(
			List.of(Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE),
			List.of(Blocks.STONE_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB),
			List.of(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE));

	public static final Palette DESERT = new Palette(
			List.of(Blocks.SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE),
			List.of(Blocks.SANDSTONE_SLAB, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.CUT_SANDSTONE_SLAB),
			List.of(Blocks.SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.CHISELED_SANDSTONE));

	public static final Palette BADLANDS = new Palette(
			List.of(Blocks.RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE,
					Blocks.CHISELED_RED_SANDSTONE),
			List.of(Blocks.RED_SANDSTONE_SLAB, Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.CUT_RED_SANDSTONE_SLAB),
			List.of(Blocks.RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.CHISELED_RED_SANDSTONE));

	public static final Palette SNOWY = new Palette(
			List.of(Blocks.CALCITE, Blocks.CALCITE, Blocks.POLISHED_CALCITE, Blocks.POLISHED_CALCITE_BRICKS, Blocks.CALCITE_PILLAR, Blocks.DIORITE),
			List.of(Blocks.CALCITE_SLAB, Blocks.POLISHED_CALCITE_SLAB, Blocks.POLISHED_CALCITE_BRICK_SLAB, Blocks.DIORITE_SLAB),
			List.of(Blocks.CALCITE, Blocks.CALCITE, Blocks.CALCITE, Blocks.POLISHED_CALCITE, Blocks.DIORITE));

	private Stones() {
	}

	/** Picks the stone palette for the biome and ground at {@code pos}. */
	public static Palette of(WorldGenLevel level, BlockPos pos) {
		Holder<Biome> biome = level.getBiome(pos);
		BlockState ground = level.getBlockState(pos.below());
		if (biome.is(BiomeTags.IS_BADLANDS) || ground.is(Blocks.RED_SAND) || ground.is(BlockTags.TERRACOTTA)) {
			return BADLANDS;
		}
		if (biome.is(Biomes.DESERT) || biome.is(Biomes.BEACH) || ground.is(Blocks.SAND)) {
			return DESERT;
		}
		if (biome.value().coldEnoughToSnow(pos, level.getSeaLevel())) {
			return SNOWY;
		}
		return TEMPERATE;
	}
}
