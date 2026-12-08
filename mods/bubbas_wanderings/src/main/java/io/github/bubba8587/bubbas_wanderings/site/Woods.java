// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The wood of the trees round about, by biome: one picker for every site built from wood (benches, well frames). */
public final class Woods {
	/** A wood's log, fence, stairs and slab. */
	public record Wood(Block log, Block fence, Block stairs, Block slab) {
	}

	/** Every wood, by index; saved structure pieces store the index, so only append. */
	public static final List<Wood> ALL = List.of(
			new Wood(Blocks.OAK_LOG, Blocks.OAK_FENCE, Blocks.OAK_STAIRS, Blocks.OAK_SLAB),
			new Wood(Blocks.SPRUCE_LOG, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB),
			new Wood(Blocks.BIRCH_LOG, Blocks.BIRCH_FENCE, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB),
			new Wood(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB),
			new Wood(Blocks.JUNGLE_LOG, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_STAIRS, Blocks.JUNGLE_SLAB),
			new Wood(Blocks.ACACIA_LOG, Blocks.ACACIA_FENCE, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB),
			new Wood(Blocks.CHERRY_LOG, Blocks.CHERRY_FENCE, Blocks.CHERRY_STAIRS, Blocks.CHERRY_SLAB),
			new Wood(Blocks.PALE_OAK_LOG, Blocks.PALE_OAK_FENCE, Blocks.PALE_OAK_STAIRS, Blocks.PALE_OAK_SLAB),
			new Wood(Blocks.MANGROVE_LOG, Blocks.MANGROVE_FENCE, Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_SLAB),
			new Wood(Blocks.POPLAR_LOG, Blocks.POPLAR_FENCE, Blocks.POPLAR_STAIRS, Blocks.POPLAR_SLAB));

	private Woods() {
	}

	/** The index in {@link #ALL} of the wood that grows in this biome; snowy ground means spruce. */
	public static int index(Holder<Biome> biome, boolean snowy) {
		if (biome.is(Biomes.PALE_GARDEN)) {
			return 7;
		}
		if (biome.is(BiomeTags.IS_TAIGA) || biome.is(Biomes.GROVE) || snowy) {
			return 1;
		}
		if (biome.is(Biomes.BIRCH_FOREST) || biome.is(Biomes.OLD_GROWTH_BIRCH_FOREST)) {
			return 2;
		}
		if (biome.is(Biomes.DARK_FOREST)) {
			return 3;
		}
		if (biome.is(BiomeTags.IS_JUNGLE)) {
			return 4;
		}
		if (biome.is(BiomeTags.IS_SAVANNA)) {
			return 5;
		}
		if (biome.is(Biomes.CHERRY_GROVE)) {
			return 6;
		}
		if (biome.is(Biomes.MANGROVE_SWAMP)) {
			return 8;
		}
		if (biome.is(Biomes.DAPPLED_FOREST)) {
			return 9;
		}
		return 0;
	}

	public static Wood of(Holder<Biome> biome, boolean snowy) {
		return ALL.get(index(biome, snowy));
	}
}
